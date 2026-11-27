package com.shiftrovia.app
import com.shiftrovia.app.billing.ReceiptToken
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.security.*
import java.util.Base64
class ReceiptTokenTest {
 private val keys=KeyPairGenerator.getInstance("RSA").apply{initialize(2048)}.generateKeyPair()
 private val pem="-----BEGIN PUBLIC KEY-----\n"+Base64.getEncoder().encodeToString(keys.public.encoded)+"\n-----END PUBLIC KEY-----"
 private fun token(active:Boolean=true,expiry:Long=2000,sandbox:Boolean=false):Pair<String,String>{val value=JSONObject().put("version",1).put("appId","com.shiftrovia.app").put("sku","premium").put("userHash",ReceiptToken.digest("u")).put("receiptHash",ReceiptToken.digest("r")).put("active",active).put("issuedAt",1000).put("expiresAt",expiry).put("sandbox",sandbox);val payload=Base64.getUrlEncoder().withoutPadding().encodeToString(value.toString().toByteArray());val signature=Signature.getInstance("SHA256withRSA").apply{initSign(keys.private);update(payload.toByteArray())}.sign();return payload to Base64.getUrlEncoder().withoutPadding().encodeToString(signature)}
 @Test fun verifiedActiveReceipt(){val(p,s)=token();assertTrue(ReceiptToken.verify(p,s,pem,"premium","u","r",1500)!!.active)}
 @Test fun cancellationCannotRemainActive(){val(p,s)=token(false);assertFalse(ReceiptToken.verify(p,s,pem,"premium","u","r",1500)!!.active)}
 @Test fun expiredProofIsNotGranted(){val(p,s)=token();assertNull(ReceiptToken.verify(p,s,pem,"premium","u","r",3000))}
 @Test fun wrongSkuIsRejected(){val(p,s)=token();assertNull(ReceiptToken.verify(p,s,pem,"other","u","r",1500))}
 @Test fun wrongUserIsRejected(){val(p,s)=token();assertNull(ReceiptToken.verify(p,s,pem,"premium","other","r",1500))}
 @Test fun alteredPayloadFailsSignature(){val(p,s)=token();assertNull(ReceiptToken.verify(p+"x",s,pem,"premium","u","r",1500))}
 @Test fun sandboxIsNotProductionEntitlement(){val(p,s)=token(sandbox=true);assertNull(ReceiptToken.verify(p,s,pem,"premium","u","r",1500))}
}
