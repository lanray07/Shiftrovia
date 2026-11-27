package com.shiftrovia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.shiftrovia.app.ui.Shiftrovia
import com.shiftrovia.app.ui.DeviceLockGate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val model = ViewModelProvider(this)[AppModel::class.java]
        setContent { DeviceLockGate(model) { Shiftrovia(model) } }
    }
}
