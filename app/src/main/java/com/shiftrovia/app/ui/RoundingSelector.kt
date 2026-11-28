package com.shiftrovia.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import com.shiftrovia.app.R
import java.math.RoundingMode

internal fun roundingLabel(mode:RoundingMode)=when(mode){RoundingMode.HALF_EVEN->R.string.round_half_even;RoundingMode.DOWN->R.string.round_down;else->R.string.round_half_up}
@Composable internal fun RoundingSelector(value:RoundingMode,change:(RoundingMode)->Unit){
    var open by remember{mutableStateOf(false)}
    Box{OutlinedButton({open=true}){Text(tr(R.string.payroll_rounding)+" · "+tr(roundingLabel(value)))};DropdownMenu(open,{open=false},modifier=Modifier.dismissOnEscape{open=false}){listOf(RoundingMode.HALF_UP,RoundingMode.HALF_EVEN,RoundingMode.DOWN).forEach{mode->DropdownMenuItem({Text(tr(roundingLabel(mode)))},{change(mode);open=false})}}}
}
