package com.shiftrovia.app

import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Reads installed store/receiver metadata only. No registration, account lookup or purchase. */
@RunWith(AndroidJUnit4::class)
class StoreServiceBoundaryTest {
    @Test fun installedStoreOwnsNotificationPermissionButTargetAppDoesNot() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val permission = "com.amazon.inapp.purchasing.Permission.NOTIFY"
        val info = pm.getPermissionInfo(permission, 0)
        val store = pm.getPackageInfo("com.amazon.venezia", 0)
        val receiver = pm.getReceiverInfo(ComponentName(context.packageName, "com.amazon.device.iap.ResponseReceiver"), 0)
        val storeGranted = pm.checkPermission(permission, store.packageName) == PackageManager.PERMISSION_GRANTED
        val appGranted = pm.checkPermission(permission, context.packageName) == PackageManager.PERMISSION_GRANTED
        assertEquals(PermissionInfo.PROTECTION_SIGNATURE, info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE)
        assertTrue(storeGranted)
        assertFalse(appGranted)
        assertEquals(permission, receiver.permission)
        assertTrue(receiver.exported)
        val result = JSONObject().put("storePackage", store.packageName).put("storeVersion", store.versionName)
            .put("permissionOwner", info.packageName).put("signatureProtection", true)
            .put("storePermissionGranted", storeGranted).put("appPermissionGranted", appGranted)
            .put("receiverExported", receiver.exported).put("receiverPermission", receiver.permission)
            .put("accountLookupOrPurchaseAttempted", false)
        val directory = File(context.getExternalFilesDir(null), "provider-network").apply { check(mkdirs() || isDirectory) }
        File(directory, "store-boundary.json").writeText(result.toString(2))
    }
}
