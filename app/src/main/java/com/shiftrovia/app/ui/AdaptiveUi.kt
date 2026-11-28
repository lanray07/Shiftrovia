package com.shiftrovia.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiftrovia.app.R
import com.shiftrovia.core.ComparisonRow

/** Custom targets need the same visible keyboard cue as Material buttons. */
fun Modifier.keyboardFocusOutline():Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    onFocusChanged { focused=it.isFocused }
        .border(2.dp,if(focused)MaterialTheme.colorScheme.primary else Color.Transparent,RoundedCornerShape(8.dp))
}

/** Compose's custom clickable targets handle Enter/D-pad; also support hardware Space. */
fun Modifier.spaceActivate(action:()->Unit):Modifier = onPreviewKeyEvent {
    if(it.key==Key.Spacebar) { if(it.type==KeyEventType.KeyUp)action();true } else false
}

fun Modifier.dismissOnEscape(dismiss:()->Unit):Modifier = onPreviewKeyEvent {
    if(it.key==Key.Escape) { if(it.type==KeyEventType.KeyUp)dismiss();true } else false
}

/** Reflow controls and money rather than reducing the user's requested text size. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun ActionGroup(content:@Composable ()->Unit) {
    FlowRow(Modifier.fillMaxWidth().focusGroup(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){content()}
}

@Composable fun NavigationMenu(tabs:List<Int>,selected:Int,select:(Int)->Unit) {
    var open by remember { mutableStateOf(false) }
    Surface(tonalElevation=3.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=16.dp,vertical=4.dp)) {
            OutlinedButton({open=true},Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("navigation:menu")) {
                Text(tr(tabs[selected]),Modifier.weight(1f))
                Icon(AppIcons.ChevronRight,null,Modifier.rotate(90f))
            }
            DropdownMenu(open,{open=false},modifier=Modifier.dismissOnEscape{open=false}) {
                tabs.forEachIndexed { i,label -> DropdownMenuItem(
                    text={Text(tr(label))},onClick={select(i);open=false},
                    modifier=Modifier.testTag("nav:$i").semantics { this.selected=i==selected }
                ) }
            }
        }
    }
}

@Composable fun ComparisonValues(rows:List<ComparisonRow>,currency:String,labels:Map<String,Int>) {
    val language=locale()
    val scale=LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked=maxWidth<600.dp || scale>1.3f
        Column(Modifier.fillMaxWidth().testTag(if(stacked)"comparison:stacked" else "comparison:columns")) {
            if(!stacked) Row(Modifier.fillMaxWidth()) {
                listOf(R.string.item,R.string.expected,R.string.payslip,R.string.difference).forEach {
                    Text(tr(it),Modifier.weight(1f).semantics { heading() },fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
                }
            }
            rows.forEach { row ->
                val label=tr(labels.getValue(row.key))
                val values=listOf(row.expected,row.actual,row.difference).map { if(row.monetary)formatMoney(it,currency,language)else formatNumber(it,language) }
                if(stacked) Column(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(label,fontWeight=FontWeight.Bold,modifier=Modifier.semantics { heading() })
                    listOf(R.string.expected,R.string.payslip,R.string.difference).forEachIndexed { index,id ->
                        PairLine(tr(id),values[index],"comparison:${row.key}:$index")
                    }
                } else {
                    val spoken=listOf(label)+listOf(R.string.expected,R.string.payslip,R.string.difference).mapIndexed { index,id -> tr(id)+", "+if(values[index]=="—")tr(R.string.unknown_value)else values[index] }
                    Row(Modifier.fillMaxWidth().testTag("comparison:row:${row.key}").semantics(mergeDescendants=true) { contentDescription=spoken.joinToString("; ") },horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(label,Modifier.weight(1f))
                    values.forEachIndexed { index,value -> Text(value,Modifier.weight(1f).testTag("comparison:${row.key}:$index"),style=MaterialTheme.typography.bodyMedium) }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable fun InputError() {
    val message=tr(R.string.invalid_input)
    Text(message,color=MaterialTheme.colorScheme.error,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite; error(message) })
}
