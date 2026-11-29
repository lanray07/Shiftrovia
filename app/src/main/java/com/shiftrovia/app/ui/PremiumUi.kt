package com.shiftrovia.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.shiftrovia.app.AppModel
import com.shiftrovia.app.R

@Composable fun PremiumPanel(model:AppModel){
    val state by model.billing.state.collectAsState()
    LaunchedEffect(model){model.billing.load()}
    Panel{
        Text(tr(R.string.premium),style=MaterialTheme.typography.titleLarge)
        com.shiftrovia.core.PremiumFeature.entries.forEach{feature->Text("• "+tr(featureLabel(feature)))}
        if(!state.configured)Text(tr(R.string.purchase_unavailable))
        else{
            state.title?.let{Text(it)}
            state.price?.let{Text(it,style=MaterialTheme.typography.headlineMedium)}
            if(state.active)Text(tr(R.string.premium_active))
            Button(onClick={model.billing.purchase()},enabled=!state.busy&&state.price!=null&&!state.active){Text(tr(R.string.buy_premium))}
            OutlinedButton(onClick={model.billing.restore()},enabled=!state.busy){Text(tr(R.string.restore_purchases))}
            if(state.busy)CircularProgressIndicator()
            if(state.error)Text(tr(R.string.purchase_error),color=MaterialTheme.colorScheme.error)
        }
        Text(tr(R.string.version))
    }
}
