package com.shiftrovia.app.ui

import androidx.compose.runtime.*
import androidx.compose.material3.*
import com.shiftrovia.app.AppModel
import com.shiftrovia.app.R
import com.shiftrovia.core.*

internal val LocalPremiumModel=staticCompositionLocalOf<AppModel?> { null }
internal val LocalPremiumAccess=staticCompositionLocalOf { PremiumAccess(false,false) }

/** Reuses translated feature names and the store's own localized price. */
@Composable internal fun PremiumFeatureNotice(feature:PremiumFeature) {
    val model=LocalPremiumModel.current ?: return
    Text(tr(featureLabel(feature)),style=MaterialTheme.typography.titleMedium)
    TextButton({model.premiumRequest.value=feature}){Text(tr(R.string.premium))}
}
internal fun featureLabel(feature:PremiumFeature)=when(feature){
    PremiumFeature.MULTIPLE_EMPLOYERS->R.string.add_employer
    PremiumFeature.ADVANCED_ROTATIONS->R.string.edit_cycle
    PremiumFeature.OVERTIME_RULES->R.string.add_overtime_band
    PremiumFeature.CUSTOM_ALLOWANCES->R.string.allowance_editor
    PremiumFeature.ANALYTICS->R.string.calculation_trail
    PremiumFeature.DETAILED_COMPARISON->R.string.calculation_trail
    PremiumFeature.PAYSLIP_DOCUMENTS->R.string.attach_document
    PremiumFeature.ASSISTANT->R.string.local_assistant
    PremiumFeature.ADVANCED_LEAVE->R.string.leave_entitlement
    PremiumFeature.PDF_TIMESHEETS->R.string.export_pdf
    PremiumFeature.CSV_EXPORT->R.string.export_csv
    PremiumFeature.ENCRYPTED_BACKUP->R.string.encrypted_backup
}
@Composable internal fun PremiumRequestDialog(model:AppModel){
    val requested by model.premiumRequest.collectAsState()
    requested?.let{feature->FormDialog(R.string.premium,{model.premiumRequest.value=null}){
        Text(tr(featureLabel(feature)))
        PremiumPanel(model)
    }}
}
