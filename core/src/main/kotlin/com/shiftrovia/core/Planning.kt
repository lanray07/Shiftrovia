package com.shiftrovia.core

import java.time.*
import java.math.BigDecimal
import java.util.UUID

data class PatternDay(val start: LocalTime?, val durationMinutes: Long = 0) {
    init { require(if (start == null) durationMinutes == 0L else durationMinutes in 1..2880) }
}
data class RotatingPattern(val id: String, val employerId: String, val anchor: LocalDate, val cycle: List<PatternDay>, val zone: ZoneId) {
    init { require(cycle.isNotEmpty() && cycle.size <= 366) }
    /** Does not overwrite any existing occurrence, including manually corrected occurrences. */
    fun generate(from: LocalDate, through: LocalDate, currency: String, rate: BigDecimal?, existingIds: Set<String>): List<Shift> {
        require(through >= from && java.time.temporal.ChronoUnit.DAYS.between(from, through) < 366)
        return generateSequence(from) { it.plusDays(1) }.takeWhile { it <= through }.mapNotNull { date ->
            val index = Math.floorMod(java.time.temporal.ChronoUnit.DAYS.between(anchor, date), cycle.size.toLong()).toInt()
            val day = cycle[index]; val time = day.start ?: return@mapNotNull null
            val id = UUID.nameUUIDFromBytes("$id/$date".toByteArray(Charsets.UTF_8)).toString()
            if (id in existingIds) return@mapNotNull null
            val wall = date.atTime(time)
            // Ambiguous/nonexistent rota times require explicit user correction; do not silently shift them.
            require(zone.rules.getValidOffsets(wall).size == 1) { "Pattern crosses an ambiguous or nonexistent start time" }
            val endWall = wall.plusMinutes(day.durationMinutes)
            require(zone.rules.getValidOffsets(endWall).size == 1) { "Pattern crosses an ambiguous or nonexistent end time" }
            Shift(id, employerId, wall.atZone(zone), endWall.atZone(zone), currency, rate, ShiftStatus.SCHEDULED)
        }.toList()
    }
}
data class LeaveRecord(val id: String, val employerId: String, val date: LocalDate, val minutes: Long, val approved: Boolean) {
    init { require(minutes > 0) }
}
data class LeaveBalance(val entitlementMinutes: Long, val approvedMinutes: Long, val requestedMinutes: Long) {
    val remainingMinutes get() = entitlementMinutes - approvedMinutes
}
fun leaveBalance(employerId: String, from: LocalDate, through: LocalDate, entitlementMinutes: Long, records: List<LeaveRecord>): LeaveBalance {
    require(through >= from && entitlementMinutes >= 0)
    val selected = records.filter { it.employerId == employerId && it.date >= from && it.date <= through }
    return LeaveBalance(entitlementMinutes, selected.filter { it.approved }.sumOf { it.minutes }, selected.filterNot { it.approved }.sumOf { it.minutes })
}
