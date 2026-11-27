package com.shiftrovia.app.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.shiftrovia.app.AppModel
import com.shiftrovia.app.R
import java.util.Locale

@Composable fun DeviceLockGate(model:AppModel,content:@Composable ()->Unit) {
    val context=LocalContext.current;val activity=context as ComponentActivity
    val preferences=remember{context.getSharedPreferences("device_options",Context.MODE_PRIVATE)}
    val tag by model.settings.collectAsState()
    val strings=remember(tag){if(tag.isEmpty())context else context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply{setLocale(Locale.forLanguageTag(tag))})}
    var locked by remember{mutableStateOf(preferences.getBoolean("lock",false))}
    var unavailable by remember{mutableStateOf(false)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){if(it.resultCode==Activity.RESULT_OK)locked=false}
    DisposableEffect(activity) {
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP && preferences.getBoolean("lock",false))locked=true}
        val listener=SharedPreferences.OnSharedPreferenceChangeListener{prefs,key->if(key=="lock"&&!prefs.getBoolean("lock",false))locked=false}
        activity.lifecycle.addObserver(observer);preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose{activity.lifecycle.removeObserver(observer);preferences.unregisterOnSharedPreferenceChangeListener(listener)}
    }
    Box(Modifier.fillMaxSize()) {
        // Keep launchers alive while credentials are shown, but hide data visually and from accessibility.
        Box(if(locked)Modifier.fillMaxSize().alpha(0f).clearAndSetSemantics{} else Modifier.fillMaxSize()){content()}
        if(locked)ShiftroviaTheme {
            Surface(onClick={},modifier=Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(32.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                    Text(strings.getString(R.string.locked),style=MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(24.dp))
                    Button({val intent=context.getSystemService(KeyguardManager::class.java).createConfirmDeviceCredentialIntent(strings.getString(R.string.app_lock),null);if(intent==null)unavailable=true else launcher.launch(intent)}){Text(strings.getString(R.string.unlock))}
                    if(unavailable)Text(strings.getString(R.string.lock_unavailable))
                }
            }
        }
    }
}
