package com.shiftrovia.app.data

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Files remain private; each document has a fresh AES-GCM IV and a device-bound Keystore key. */
class DocumentVault(private val context: Context) {
    private val directory get() = File(context.filesDir, "documents").apply { mkdirs() }
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("shiftrovia_documents", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("shiftrovia_documents", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
    fun import(uri: Uri): AttachmentEntity {
        val mime = context.contentResolver.getType(uri)
        require(mime in setOf("application/pdf", "image/jpeg", "image/png")) { "Unsupported document" }
        val data = context.contentResolver.openInputStream(uri)!!.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) { val count = input.read(buffer); if (count < 0) break; require(output.size() + count <= 15 * 1024 * 1024) { "Document size" }; output.write(buffer, 0, count) }
            output.toByteArray()
        }
        return seal(data, mime!!)
    }
    internal fun seal(data: ByteArray, mime: String): AttachmentEntity {
        require(mime in setOf("application/pdf", "image/jpeg", "image/png"))
        require(data.isNotEmpty() && data.size <= 15 * 1024 * 1024) { "Document size" }
        val valid = when (mime) {
            "application/pdf" -> data.take(5).toByteArray().contentEquals("%PDF-".toByteArray())
            "image/jpeg" -> data.size > 3 && data[0] == 0xFF.toByte() && data[1] == 0xD8.toByte() && data[2] == 0xFF.toByte()
            else -> data.take(8).toByteArray().contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 13, 10, 26, 10))
        }
        require(valid) { "Invalid document format" }
        val id = UUID.randomUUID().toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val temporary = File(directory, "$id.tmp")
        try {
            temporary.outputStream().use { it.write(cipher.iv); it.write(cipher.doFinal(data)) }
            check(temporary.renameTo(File(directory, "$id.enc"))) { "Cannot save document" }
        } finally { temporary.delete() }
        return AttachmentEntity(id, mime, data.size.toLong())
    }
    fun bytes(id: String): ByteArray {
        require(runCatching { UUID.fromString(id) }.isSuccess)
        val data = File(directory, "$id.enc").readBytes()
        require(data.size > 28)
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data.copyOfRange(0, 12))) }.doFinal(data.copyOfRange(12, data.size))
    }
    fun remove(id: String) { require(runCatching { UUID.fromString(id) }.isSuccess); File(directory, "$id.enc").delete() }
    fun erase() { directory.listFiles()?.forEach { it.delete() }; KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry("shiftrovia_documents") } }
}
