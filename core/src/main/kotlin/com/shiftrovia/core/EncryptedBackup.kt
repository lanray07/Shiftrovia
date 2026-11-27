package com.shiftrovia.core

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable password encryption; independent of the device-bound document vault. */
object EncryptedBackup {
    private val magic="SHFTBK02".toByteArray(Charsets.US_ASCII)
    const val MAX_BYTES=32*1024*1024
    private fun key(password:CharArray,salt:ByteArray):SecretKeySpec {
        require(password.size>=12)
        val spec=PBEKeySpec(password,salt,310000,256)
        try {return SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES")}finally{spec.clearPassword()}
    }
    fun encrypt(plain:ByteArray,password:CharArray):ByteArray {
        require(plain.isNotEmpty()&&plain.size<=MAX_BYTES-52)
        val random=SecureRandom();val salt=ByteArray(16).also(random::nextBytes);val iv=ByteArray(12).also(random::nextBytes)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key(password,salt),GCMParameterSpec(128,iv));updateAAD(magic)}
        return magic+salt+iv+cipher.doFinal(plain)
    }
    fun decrypt(encrypted:ByteArray,password:CharArray):ByteArray {
        require(encrypted.size in 53..MAX_BYTES && encrypted.copyOfRange(0,8).contentEquals(magic))
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,key(password,encrypted.copyOfRange(8,24)),GCMParameterSpec(128,encrypted.copyOfRange(24,36)));updateAAD(magic)}
        return cipher.doFinal(encrypted.copyOfRange(36,encrypted.size))
    }
}
