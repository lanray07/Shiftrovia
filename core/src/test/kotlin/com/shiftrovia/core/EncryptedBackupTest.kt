package com.shiftrovia.core

import org.junit.Assert.*
import org.junit.Test
class EncryptedBackupTest {
 private val password="a-strong-test-password".toCharArray()
 @Test fun portableRoundTrip(){val data="private payroll snapshot".toByteArray();assertArrayEquals(data,EncryptedBackup.decrypt(EncryptedBackup.encrypt(data,password),password))}
 @Test fun wrongPasswordDoesNotReturnPlaintext(){val encrypted=EncryptedBackup.encrypt("record".toByteArray(),password);assertTrue(runCatching{EncryptedBackup.decrypt(encrypted,"different-password".toCharArray())}.isFailure)}
 @Test fun tamperingIsAuthenticated(){val encrypted=EncryptedBackup.encrypt("record".toByteArray(),password);encrypted[encrypted.lastIndex]=(encrypted.last().toInt() xor 1).toByte();assertTrue(runCatching{EncryptedBackup.decrypt(encrypted,password)}.isFailure)}
 @Test fun repeatedBackupsUseDifferentSaltAndIv(){assertFalse(EncryptedBackup.encrypt("record".toByteArray(),password).contentEquals(EncryptedBackup.encrypt("record".toByteArray(),password)))}
 @Test(expected=IllegalArgumentException::class) fun shortPasswordRejected(){EncryptedBackup.encrypt("record".toByteArray(),"short".toCharArray())}
 @Test(expected=IllegalArgumentException::class) fun invalidEnvelopeRejected(){EncryptedBackup.decrypt(ByteArray(100),password)}
}
