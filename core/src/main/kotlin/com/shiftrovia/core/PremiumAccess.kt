package com.shiftrovia.core

/** Commercial capabilities never restrict reading, correcting or deleting saved records. */
enum class PremiumFeature {
    MULTIPLE_EMPLOYERS, ADVANCED_ROTATIONS, OVERTIME_RULES, CUSTOM_ALLOWANCES,
    ANALYTICS, DETAILED_COMPARISON, PAYSLIP_DOCUMENTS, ASSISTANT,
    ADVANCED_LEAVE, PDF_TIMESHEETS, CSV_EXPORT, ENCRYPTED_BACKUP
}

data class PremiumAccess(val commercial: Boolean, val active: Boolean) {
    fun allows(feature: PremiumFeature): Boolean = !commercial || active
    fun canAddEmployer(existingCount: Int) = existingCount == 0 || allows(PremiumFeature.MULTIPLE_EMPLOYERS)
    fun canSaveShift(previous: Shift?, next: Shift): Boolean =
        (allows(PremiumFeature.OVERTIME_RULES) || next.rules.all { rule -> previous?.rules.orEmpty().any { it.id==rule.id } }) &&
        (allows(PremiumFeature.CUSTOM_ALLOWANCES) || next.allowances.all { allowance -> previous?.allowances.orEmpty().any { it.id==allowance.id } })

    /** A basic cycle repeats one start time and duration, followed by optional rest days. */
    fun basicCycle(days: List<PatternDay>): Boolean {
        val work=days.filter { it.start!=null }
        if(work.isEmpty() || work.distinct().size!=1) return false
        val firstRest=days.indexOfFirst { it.start==null }
        return days.first().start!=null && (firstRest<0 || days.drop(firstRest).all { it.start==null })
    }
}
