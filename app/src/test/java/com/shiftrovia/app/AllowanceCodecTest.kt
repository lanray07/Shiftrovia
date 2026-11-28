package com.shiftrovia.app
import com.shiftrovia.app.data.Codec
import com.shiftrovia.core.*
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import java.time.*
class AllowanceCodecTest {
    private val start=ZonedDateTime.parse("2026-11-02T22:00Z[UTC]")
    private val shift=Shift("s","e",start,start.plusHours(8),"USD",decimal("20"),allowances=listOf(Allowance("a",AllowanceKind.PER_HOUR,decimal("3.75"),LocalTime.of(22,0),LocalTime.of(6,0),setOf(DayOfWeek.MONDAY),false,"Night extra"),Allowance("b",AllowanceKind.PER_HOUR,decimal("1.25"),label="Other")))
    @Test fun independentEntriesAndLabelsRoundTripExactly(){assertEquals(shift,Codec.readShift(Codec.shift(shift)))}
    @Test fun olderSnapshotsWithoutLabelsRemainReadable(){val j=JSONObject(Codec.shift(shift));val a=j.getJSONArray("allowances");for(i in 0 until a.length())a.getJSONObject(i).remove("label");val old=Codec.readShift(j.toString());assertTrue(old.allowances.all{it.label.isEmpty()});assertEquals(shift.allowances.map{it.copy(label="")},old.allowances)}
}
