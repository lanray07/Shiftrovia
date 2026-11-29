package com.shiftrovia.core

import org.junit.Test
import org.junit.Assert.*
import java.time.*

class PremiumAccessTest {
    private val free=PremiumAccess(true,false)
    private val start=ZonedDateTime.parse("2026-11-01T09:00:00Z")
    private val shift=Shift("s","e",start,start.plusHours(8),"GBP",decimal("15"))
    @Test fun commercialFreeHasOneEmployerAndBasicShiftEditing() {
        assertTrue(free.canAddEmployer(0));assertFalse(free.canAddEmployer(1));assertFalse(free.canAddEmployer(4))
        assertTrue(free.canSaveShift(null,shift.copy(manualOvertimeMinutes=60,overtimeMultiplier=decimal("1.5"))))
        PremiumFeature.entries.forEach { assertFalse(free.allows(it)) }
    }
    @Test fun existingAllowanceAndOvertimeRecordsCanBeCorrectedOrRemovedAfterExpiry() {
        val old=shift.copy(allowances=listOf(Allowance("a",AllowanceKind.FIXED_SHIFT,decimal("5"))),rules=listOf(OvertimeRule("r",Threshold.DAILY,480,decimal("1.5"))))
        assertTrue(free.canSaveShift(old,old.copy(end=start.plusHours(9))))
        assertTrue(free.canSaveShift(old,shift))
        assertFalse(free.canSaveShift(null,old))
        assertFalse(free.canSaveShift(old,old.copy(allowances=old.allowances+Allowance("new",AllowanceKind.PER_HOUR,decimal("2")))))
    }
    @Test fun activePremiumAndNonCommercialBuildsAllowAllCapabilities() {
        for(access in listOf(PremiumAccess(true,true),PremiumAccess(false,false))) {
            PremiumFeature.entries.forEach { assertTrue(access.allows(it)) };assertTrue(access.canAddEmployer(50))
        }
    }
    @Test fun basicPatternsRemainFreeButMixedRotationsAreAdvanced() {
        val work=PatternDay(LocalTime.of(8,0),480);val rest=PatternDay(null)
        assertTrue(free.basicCycle(listOf(work,work,rest,rest)))
        assertTrue(free.basicCycle(listOf(work)))
        assertFalse(free.basicCycle(listOf(work,rest,work)))
        assertFalse(free.basicCycle(listOf(work,work.copy(start=LocalTime.of(20,0)),rest)))
        assertFalse(free.basicCycle(listOf(rest)))
    }
}
