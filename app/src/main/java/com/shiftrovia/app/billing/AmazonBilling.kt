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
    private val pending=ConcurrentHashMap.newKeySet<String>()
    private val cancelledReceipts=ConcurrentHashMap.newKeySet<String>()
    private var registered=false
    private var restoreFound=false
    private var userDataFailed=false
    private var productDataFailed=false
    private var proofGeneration=0L
    private var currentUser:String?=null
    fun clearLocalProof(){proofGeneration++;preferences.edit().clear().apply();state.value=state.value.copy(active=false)}
    private fun clearCancelledProof(receipt:String){if(preferences.getString("receipt",null)==receipt)clearLocalProof()}
    private fun register():Boolean {
        if(!configured)return false
        return runCatching{if(!registered){PurchasingService.registerListener(context.applicationContext,this);registered=true};true}.getOrElse{state.value=state.value.copy(error=true,busy=false);false}
    }
    fun load(){if(register()){state.value=state.value.copy(busy=true,error=false);PurchasingService.getProductData(setOf(sku));PurchasingService.getUserData()}}
    fun purchase(){if(!configured||state.value.price==null||!register())return;state.value=state.value.copy(busy=true,error=false);PurchasingService.purchase(sku)}
    fun restore(){if(!register())return;restoreFound=false;state.value=state.value.copy(busy=true,error=false);PurchasingService.getPurchaseUpdates(true)}
    override fun onUserDataResponse(response:UserDataResponse){
        userDataFailed=response.requestStatus!=UserDataResponse.RequestStatus.SUCCESSFUL
        if(userDataFailed){proofGeneration++;state.value=state.value.copy(active=false,busy=false,error=true);return}
        val user=response.userData.userId
        if(currentUser!=null&&currentUser!=user)clearLocalProof()
        currentUser=user
        val receipt=preferences.getString("receipt",null)
        val payload=preferences.getString("payload",null);val signature=preferences.getString("signature",null)
        val verified=if(receipt!=null&&payload!=null&&signature!=null)ReceiptToken.verify(payload,signature,publicPem,sku,user,receipt,allowSandbox=BuildConfig.RECEIPT_SANDBOX)else null
        state.value=state.value.copy(active=verified?.active==true,error=productDataFailed)
    }
    override fun onProductDataResponse(response:ProductDataResponse){
        val product=(if(response.requestStatus==ProductDataResponse.RequestStatus.SUCCESSFUL)response.productData[sku]else null)?.takeIf{it.productType==ProductType.ENTITLED}
        productDataFailed=product==null
        state.value=state.value.copy(price=product?.price,title=product?.title,busy=pending.isNotEmpty(),error=productDataFailed||userDataFailed)
    }
    override fun onPurchaseResponse(response:PurchaseResponse){
        when(response.requestStatus){
            PurchaseResponse.RequestStatus.SUCCESSFUL->verify(response.userData.userId,response.receipt,true)
            PurchaseResponse.RequestStatus.ALREADY_PURCHASED->restore()
            else->state.value=state.value.copy(busy=false,error=true)
        }
    }
    override fun onPurchaseUpdatesResponse(response:PurchaseUpdatesResponse){
        if(response.requestStatus!=PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL){state.value=state.value.copy(busy=false,error=true);return}
        val receipts=response.receipts.filter{it.sku==sku}
        if(receipts.isNotEmpty())restoreFound=true
        receipts.forEach{verify(response.userData.userId,it,false)}
        if(response.hasMore())PurchasingService.getPurchaseUpdates(false)
        else if(!restoreFound){clearLocalProof();state.value=state.value.copy(busy=false)}
    }
    private fun verify(user:String,receipt:Receipt,fulfill:Boolean){
        if(receipt.sku!=sku||receipt.productType!=ProductType.ENTITLED){state.value=state.value.copy(busy=false,error=true);return}
        if(receipt.isCanceled){cancelledReceipts.add(receipt.receiptId);clearCancelledProof(receipt.receiptId)}
        if(!pending.add(receipt.receiptId))return
        val generation=proofGeneration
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
                if(receipt.receiptId in cancelledReceipts){clearCancelledProof(receipt.receiptId);state.value=state.value.copy(error=false);return@launch}
                preferences.edit().putString("receipt",receipt.receiptId).putString("payload",payload).putString("signature",signature).apply()
                state.value=state.value.copy(active=entitlement.active,busy=pending.size>1,error=false)
                val fulfilled=preferences.getStringSet("fulfilled",emptySet())!!.toMutableSet()
                if(fulfill&&entitlement.active&&fulfilled.add(entitlement.receiptHash)){PurchasingService.notifyFulfillment(receipt.receiptId,FulfillmentResult.FULFILLED);preferences.edit().putStringSet("fulfilled",fulfilled).apply()}
            }catch(_:Exception){if(generation==proofGeneration)state.value=state.value.copy(error=true)}finally{pending.remove(receipt.receiptId);if(pending.isEmpty()||generation==proofGeneration)state.value=state.value.copy(busy=pending.isNotEmpty())}
        }
    }
}
