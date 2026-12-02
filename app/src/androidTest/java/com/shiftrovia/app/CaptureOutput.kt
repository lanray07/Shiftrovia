package com.shiftrovia.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.provider.MediaStore

/** QA-only MediaStore output survives the test runner uninstalling the target APK. */
fun saveQaCapture(context:Context,locale:String,name:String,bitmap:Bitmap){
    val run=androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("captureRunId").orEmpty()
    require(run.isEmpty() || run.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.-]{0,79}")))
    val relative=if(run.isEmpty())"Shiftrovia-QA/$locale" else "Shiftrovia-QA/$run/$locale"
    if(android.os.Build.VERSION.SDK_INT<29) {
        val directory=java.io.File(context.getExternalFilesDir(null),relative).apply{check(mkdirs()||isDirectory)}
        java.io.File(directory,"$name.png").outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}
        return
    }
    val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"$name.png");put(MediaStore.Images.Media.MIME_TYPE,"image/png");put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/$relative");put(MediaStore.Images.Media.IS_PENDING,1)}
    val uri=context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values) ?: error("Cannot create QA capture")
    try{context.contentResolver.openOutputStream(uri)!!.use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))};values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);context.contentResolver.update(uri,values,null,null)}catch(error:Exception){context.contentResolver.delete(uri,null,null);throw error}
}
