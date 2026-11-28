package com.shiftrovia.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiftrovia.app.R
import com.shiftrovia.core.ComparisonRow

/** Reflow controls and money rather than reducing the user's requested text size. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun ActionGroup(content:@Composable ()->Unit) {
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){content()}
}

@Composable fun NavigationMenu(tabs:List<Int>,selected:Int,select:(Int)->Unit) {
    var open by remember { mutableStateOf(false) }
    Surface(tonalElevation=3.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=16.dp,vertical=4.dp)) {
            OutlinedButton({open=true},Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("navigation:menu")) {
                Text(tr(tabs[selected]),Modifier.weight(1f))
                Icon(AppIcons.ChevronRight,null,Modifier.rotate(90f))
            }
            DropdownMenu(open,{open=false}) {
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
                } else Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true){},horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(label,Modifier.weight(1f))
                    values.forEachIndexed { index,value -> Text(value,Modifier.weight(1f).testTag("comparison:${row.key}:$index"),style=MaterialTheme.typography.bodyMedium) }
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
