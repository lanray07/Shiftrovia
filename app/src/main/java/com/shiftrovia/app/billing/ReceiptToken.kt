package com.shiftrovia.app.billing

import org.json.JSONObject
import java.security.*
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

data class VerifiedEntitlement(val active:Boolean,val expiresAt:Long,val receiptHash:String)
object ReceiptToken {
    fun digest(value:String):String{val hex="0123456789abcdef";return buildString{MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).forEach{byte->val n=byte.toInt() and 255;append(hex[n ushr 4]);append(hex[n and 15])}}}
    fun verify(payload:String,signature:String,publicPem:String,sku:String,userId:String,receiptId:String,now:Long=System.currentTimeMillis(),allowSandbox:Boolean=false):VerifiedEntitlement?=runCatching{
        require(payload.length<=8192&&signature.length<=2048)
        val bytes=Base64.getDecoder().decode(publicPem.replace("-----BEGIN PUBLIC KEY-----","").replace("-----END PUBLIC KEY-----","").replace(Regex("\\s"),""))
        val key=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(bytes))
        require((key as java.security.interfaces.RSAPublicKey).modulus.bitLength()>=2048)
        val verifier=Signature.getInstance("SHA256withRSA").apply{initVerify(key);update(payload.toByteArray(Charsets.UTF_8))}
        require(verifier.verify(Base64.getUrlDecoder().decode(signature)))
        val claims=JSONObject(String(Base64.getUrlDecoder().decode(payload),Charsets.UTF_8))
        require(claims.getInt("version")==1&&claims.getString("appId")=="com.shiftrovia.app"&&claims.getString("sku")==sku)
        require(claims.getString("userHash")==digest(userId)&&claims.getString("receiptHash")==digest(receiptId))
        val issued=claims.getLong("issuedAt");val expiry=claims.getLong("expiresAt")
        require(issued<=now+300000&&expiry>now&&expiry-issued in 1..7L*86400000)
        require(allowSandbox||!claims.getBoolean("sandbox"))
        VerifiedEntitlement(claims.getBoolean("active"),expiry,claims.getString("receiptHash"))
    }.getOrNull()
}
