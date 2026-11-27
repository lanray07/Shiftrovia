package com.shiftrovia.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.shiftrovia.app.R
import com.shiftrovia.core.*

/** Editable on-device text. Copy is a separate explicit action; nothing is sent. */
@Composable fun EnquiryAction(slip:Payslip,estimate:Estimate){
    val context=LocalContext.current;val locale=locale();var open by remember(slip){mutableStateOf(false)}
    var text by remember(slip,estimate){mutableStateOf(context.getString(R.string.enquiry_template).format(locale,slip.periodStart.toString(),slip.periodEnd.toString(),formatMoney(estimate.displayGross,slip.currency,locale),formatMoney(slip.gross,slip.currency,locale)))}
    Action(R.string.copy_enquiry){open=true}
    if(open)FormDialog(R.string.payroll_enquiry,{open=false}){
        Field(R.string.payroll_enquiry,text,{text=it.take(4000)});Text(tr(R.string.review_guidance))
        Button(onClick={(context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(context.getString(R.string.payroll_enquiry),text));open=false},modifier=Modifier.testTag("enquiry:copy")){Text(tr(R.string.copy_enquiry))}
    }
}
