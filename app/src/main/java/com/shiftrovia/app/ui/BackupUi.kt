package com.shiftrovia.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.shiftrovia.app.AppModel
import com.shiftrovia.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable fun BackupControls(model:AppModel){
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var password by remember{mutableStateOf("")};var repeat by remember{mutableStateOf("")}
    var error by remember{mutableStateOf(false)};var success by remember{mutableStateOf(false)};var busy by remember{mutableStateOf(false)};var confirm by remember{mutableStateOf(false)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->if(uri!=null){busy=true;scope.launch{val key=password.toCharArray();runCatching{val data=model.backup(key);withContext(Dispatchers.IO){context.contentResolver.openOutputStream(uri)!!.use{it.write(data)}}}.onSuccess{success=true;password="";repeat=""}.onFailure{error=true};key.fill('\u0000');busy=false}}}
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){busy=true;scope.launch{val key=password.toCharArray();runCatching{model.restoreBackup(uri,key)}.onSuccess{success=true;password="";repeat=""}.onFailure{error=true};key.fill('\u0000');busy=false}}}
    Panel{
        Text(tr(R.string.encrypted_backup),style=MaterialTheme.typography.titleLarge)
        Text(tr(R.string.backup_notice))
        OutlinedTextField(password,{password=it;error=false;success=false},label={Text(tr(R.string.backup_password))},visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),singleLine=true,modifier=Modifier.fillMaxWidth())
        OutlinedTextField(repeat,{repeat=it;error=false},label={Text(tr(R.string.backup_password_repeat))},visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),singleLine=true,modifier=Modifier.fillMaxWidth())
        Button(onClick={model.withPremium(com.shiftrovia.core.PremiumFeature.ENCRYPTED_BACKUP){export.launch("Shiftrovia-encrypted-backup.shiftrovia")}},enabled=!busy&&password.length>=12&&password==repeat){Text(tr(R.string.backup_export))}
        OutlinedButton(onClick={confirm=true},enabled=!busy&&password.length>=12){Text(tr(R.string.backup_restore))}
        if(busy)CircularProgressIndicator()
        if(success)Text(tr(R.string.backup_success))
        if(error)Text(tr(R.string.backup_error),color=MaterialTheme.colorScheme.error)
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(tr(R.string.restore_confirm))},text={Text(tr(R.string.restore_note))},confirmButton={TextButton({confirm=false;restore.launch(arrayOf("application/octet-stream","application/*"))}){Text(tr(R.string.backup_restore))}},dismissButton={TextButton({confirm=false}){Text(tr(R.string.cancel))}})
}
