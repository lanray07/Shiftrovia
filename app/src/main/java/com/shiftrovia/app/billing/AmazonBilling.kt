package com.shiftrovia.app.billing

import android.content.Context
import com.amazon.device.iap.*
import com.amazon.device.iap.model.*
import com.shiftrovia.app.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.net.URI
import java.net.HttpURLConnection
import java.util.concurrent.ConcurrentHashMap

data class StoreState(val configured:Boolean=false,val price:String?=null,val title:String?=null,val active:Boolean=false,val busy:Boolean=false,val error:Boolean=false)
/** SDK callbacks are never sufficient to grant Premium; a pinned server signature is required. */
class AmazonBilling(private val context:Context,private val scope:CoroutineScope):PurchasingListener {
    private val preferences=context.getSharedPreferences("verified_entitlements",Context.MODE_PRIVATE)
    private val sku=BuildConfig.AMAZON_SKU
    private val endpoint=BuildConfig.RECEIPT_VERIFIER_URL
    private val publicPem=runCatching{context.assets.open("receipt-verifier-public.pem").bufferedReader().use{it.readText()}}.getOrDefault("")
    private val configured=sku.isNotBlank()&&runCatching{URI(endpoint).scheme=="https"&&URI(endpoint).host!=null}.getOrDefault(false)&&publicPem.isNotBlank()&&runCatching{context.assets.open("AppstoreAuthenticationKey.pem").close()}.isSuccess
    val state=MutableStateFlow(StoreState(configured=configured))
    private data class VerificationWork(val receipt:String,val generation:Long)
    private val pending=ConcurrentHashMap.newKeySet<VerificationWork>()
    private val cancelledReceipts=ConcurrentHashMap.newKeySet<String>()
    private var registered=false
    private var restoreFound=false
    private var userDataFailed=false
    private var productDataFailed=false
    private var proofGeneration=0L
    private var currentUser:String?=null
    private var userRequest:String?=null
    private var productRequest:String?=null
    private var userTimeout:Job?=null
    private var productTimeout:Job?=null
    private var initialMetadataRetryAvailable=true
    private var purchaseRequest:String?=null
    private var purchaseGeneration=0L
    private var updatesRequest:String?=null
    private var updatesTimeout:Job?=null
    private var restoreOpen=false
    private var restoreRetryAvailable=false
    private var restoreUser:String?=null
    private var operationError=false
    private var sequence=0L
    private var userSequence=0L
    private var purchaseSequence=0L
    private var updatesSequence=0L
    private var identitySequence=0L
    private fun refreshState(){state.value=state.value.copy(busy=userRequest!=null||productRequest!=null||purchaseRequest!=null||restoreOpen||pending.any{it.generation==proofGeneration},error=userDataFailed||productDataFailed||operationError)}
    private fun storeUser(user:String,authority:Long):Boolean{
        if(currentUser!=null&&currentUser!=user&&authority<identitySequence)return false
        if(currentUser!=null&&currentUser!=user){
            clearLocalProof()
            if(purchaseSequence<authority)purchaseRequest=null
            if(updatesSequence<authority){updatesRequest=null;restoreOpen=false}
        }
        if(authority>=userSequence){
            // A newer authoritative store response supersedes an older failed/missing user lookup.
            userRequest=null;userTimeout?.cancel();userTimeout=null;userDataFailed=false
        }
        currentUser=user;identitySequence=maxOf(identitySequence,authority);finishInitialMetadata();return true
    }
    fun clearLocalProof(){proofGeneration++;preferences.edit().clear().apply();state.value=state.value.copy(active=false)}
    private fun clearCancelledProof(receipt:String){if(preferences.getString("receipt",null)==receipt)clearLocalProof()}
    private fun register():Boolean {
        if(!configured)return false
        return runCatching{if(!registered){PurchasingService.registerListener(context.applicationContext,this);registered=true};true}.getOrElse{state.value=state.value.copy(error=true,busy=false);false}
    }
    private fun finishInitialMetadata(){if(userRequest==null&&productRequest==null)initialMetadataRetryAvailable=false}
    private fun retryInitialMetadata():Boolean{
        if(!initialMetadataRetryAvailable||userDataFailed||productDataFailed||operationError||restoreOpen||purchaseRequest!=null)return false
        // The first load gets one complete retry; explicit reloads and SDK failures do not renew it.
        initialMetadataRetryAvailable=false
        load()
        return true
    }
    // Metadata success cannot repair an incomplete purchase/restore operation.
    fun load(){
        if(!register())return
        productTimeout?.cancel()
        val product=PurchasingService.getProductData(setOf(sku)).toString()
        productRequest=product
        productTimeout=scope.launch{
            delay(30_000)
            if(productRequest==product){
                if(retryInitialMetadata())return@launch
                initialMetadataRetryAvailable=false
                productRequest=null;productTimeout=null;productDataFailed=true
                state.value=state.value.copy(price=null,title=null);refreshState()
            }
        }
        userTimeout?.cancel()
        userSequence=++sequence
        val authority=userSequence
        val user=PurchasingService.getUserData().toString()
        userRequest=user
        userTimeout=scope.launch{
            delay(30_000)
            if(userRequest==user){
                if(retryInitialMetadata())return@launch
                initialMetadataRetryAvailable=false
                userRequest=null;userTimeout=null
                if(authority>=identitySequence){userDataFailed=true;proofGeneration++;state.value=state.value.copy(active=false)}
                refreshState()
            }
        }
        refreshState()
    }
    fun purchase(){if(!configured||state.value.price==null||!register())return;initialMetadataRetryAvailable=false;proofGeneration++;restoreOpen=false;restoreRetryAvailable=false;updatesRequest=null;updatesTimeout?.cancel();updatesTimeout=null;operationError=false;purchaseGeneration=proofGeneration;purchaseSequence=++sequence;purchaseRequest=PurchasingService.purchase(sku).toString();refreshState()}
    fun restore(){if(!register())return;initialMetadataRetryAvailable=false;if(userDataFailed||productDataFailed)load();proofGeneration++;updatesSequence=++sequence;restoreFound=false;restoreUser=null;restoreOpen=true;restoreRetryAvailable=true;operationError=false;requestUpdates(true);refreshState()}
    private fun requestUpdates(reset:Boolean){
        updatesTimeout?.cancel()
        val request=PurchasingService.getPurchaseUpdates(reset).toString()
        updatesRequest=request
        updatesTimeout=scope.launch{
            delay(30_000)
            if(updatesRequest==request){
                updatesRequest=null;updatesTimeout=null;proofGeneration++
                if(restoreOpen&&restoreRetryAvailable&&!operationError&&!userDataFailed&&!productDataFailed){
                    // One lost callback restarts the complete history, never an uncertain cursor.
                    // The budget belongs to this explicit restore, not to each individual page.
                    restoreRetryAvailable=false;restoreFound=false;restoreUser=null;updatesSequence=++sequence
                    requestUpdates(true)
                }else{
                    restoreRetryAvailable=false;restoreOpen=false;operationError=true
                }
                refreshState()
            }
        }
    }
    override fun onUserDataResponse(response:UserDataResponse){
        if(response.requestId.toString()!=userRequest)return
        userRequest=null
        userTimeout?.cancel();userTimeout=null
        if(userSequence<identitySequence){finishInitialMetadata();refreshState();return}
        userDataFailed=response.requestStatus!=UserDataResponse.RequestStatus.SUCCESSFUL
        if(userDataFailed){initialMetadataRetryAvailable=false;proofGeneration++;state.value=state.value.copy(active=false);refreshState();return}
        val user=response.userData.userId
        if(!storeUser(user,userSequence)){refreshState();return}
        val receipt=preferences.getString("receipt",null)
        val payload=preferences.getString("payload",null);val signature=preferences.getString("signature",null)
        val verified=if(receipt!=null&&payload!=null&&signature!=null)ReceiptToken.verify(payload,signature,publicPem,sku,user,receipt,allowSandbox=BuildConfig.RECEIPT_SANDBOX)else null
        state.value=state.value.copy(active=verified?.active==true);refreshState()
    }
    override fun onProductDataResponse(response:ProductDataResponse){
        if(response.requestId.toString()!=productRequest)return
        productRequest=null
        productTimeout?.cancel();productTimeout=null
        val product=(if(response.requestStatus==ProductDataResponse.RequestStatus.SUCCESSFUL)response.productData[sku]else null)?.takeIf{it.productType==ProductType.ENTITLED}
        productDataFailed=product==null
        if(productDataFailed)initialMetadataRetryAvailable=false
        finishInitialMetadata()
        state.value=state.value.copy(price=product?.price,title=product?.title);refreshState()
    }
    override fun onPurchaseResponse(response:PurchaseResponse){
        if(response.requestId.toString()!=purchaseRequest)return
        purchaseRequest=null
        if(purchaseGeneration!=proofGeneration){refreshState();return}
        when(response.requestStatus){
            PurchaseResponse.RequestStatus.SUCCESSFUL->{if(storeUser(response.userData.userId,purchaseSequence))verify(response.userData.userId,response.receipt,true)else refreshState()}
            PurchaseResponse.RequestStatus.ALREADY_PURCHASED->restore()
            else->{operationError=true;refreshState()}
        }
    }
    override fun onPurchaseUpdatesResponse(response:PurchaseUpdatesResponse){
        if(response.requestId.toString()!=updatesRequest)return
        updatesRequest=null
        updatesTimeout?.cancel();updatesTimeout=null
        if(response.requestStatus!=PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL){proofGeneration++;restoreOpen=false;restoreRetryAvailable=false;operationError=true;refreshState();return}
        val user=response.userData.userId
        if(restoreUser!=null&&restoreUser!=user){clearLocalProof();restoreOpen=false;operationError=true;refreshState();return}
        restoreUser=user
        if(!storeUser(user,updatesSequence)){restoreOpen=false;refreshState();return}
        val receipts=response.receipts.filter{it.sku==sku}
        if(receipts.isNotEmpty())restoreFound=true
        receipts.filter{it.isCanceled}.forEach{cancelledReceipts.add(it.receiptId);clearCancelledProof(it.receiptId)}
        receipts.forEach{verify(user,it,false)}
        if(response.hasMore())requestUpdates(false)
        else {restoreOpen=false;restoreRetryAvailable=false;if(!restoreFound)clearLocalProof()}
        refreshState()
    }
    private fun verify(user:String,receipt:Receipt,fulfill:Boolean){
        if(receipt.sku!=sku||receipt.productType!=ProductType.ENTITLED){operationError=true;refreshState();return}
        if(receipt.isCanceled){cancelledReceipts.add(receipt.receiptId);clearCancelledProof(receipt.receiptId)}
        val generation=proofGeneration
        val work=VerificationWork(receipt.receiptId,generation)
        if(!pending.add(work))return
        refreshState()
        scope.launch{
            try{
                val result=withContext(Dispatchers.IO){
                    val connection=URI(endpoint).toURL().openConnection() as HttpURLConnection
                    try{connection.requestMethod="POST";connection.instanceFollowRedirects=false;connection.connectTimeout=8000;connection.readTimeout=if(BuildConfig.RECEIPT_SANDBOX)120000 else 8000;connection.doOutput=true;connection.setRequestProperty("Content-Type","application/json");connection.outputStream.use{it.write(JSONObject().put("userId",user).put("receiptId",receipt.receiptId).toString().toByteArray(Charsets.UTF_8))};require(connection.responseCode==200);val input=connection.inputStream.bufferedReader().use{reader->val out=StringBuilder();val buffer=CharArray(2048);while(true){val count=reader.read(buffer);if(count<0)break;require(out.length+count<=16384);out.append(buffer,0,count)};out.toString()};JSONObject(input)}finally{connection.disconnect()}
                }
                val payload=result.getString("payload");val signature=result.getString("signature")
                val entitlement=ReceiptToken.verify(payload,signature,publicPem,sku,user,receipt.receiptId,allowSandbox=BuildConfig.RECEIPT_SANDBOX)?:error("Receipt not verified")
                // An empty store response, explicit deletion, or changed user invalidates older work.
                if(generation!=proofGeneration)return@launch
                // SDK cancellation wins over an older active RVS claim, including a verification already in flight.
                if(receipt.receiptId in cancelledReceipts){clearCancelledProof(receipt.receiptId);return@launch}
                preferences.edit().putString("receipt",receipt.receiptId).putString("payload",payload).putString("signature",signature).apply()
                state.value=state.value.copy(active=entitlement.active)
                val fulfilled=preferences.getStringSet("fulfilled",emptySet())!!.toMutableSet()
                if(fulfill&&entitlement.active&&fulfilled.add(entitlement.receiptHash)){PurchasingService.notifyFulfillment(receipt.receiptId,FulfillmentResult.FULFILLED);preferences.edit().putStringSet("fulfilled",fulfilled).apply()}
            }catch(_:Exception){if(generation==proofGeneration)operationError=true}finally{pending.remove(work);refreshState()}
        }
    }
}
