package com.shiftrovia.app

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.*

@RunWith(AndroidJUnit4::class)
class PersistenceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun shift() = Shift("source", "a", ZonedDateTime.parse("2026-11-02T09:00Z[Europe/London]"), ZonedDateTime.parse("2026-11-02T17:00Z[Europe/London]"), "GBP", decimal("15"))
    @Test fun completeCalculationRoundTripsWithoutDecimalLoss() {
        val s = shift().copy(allowances = listOf(Allowance("night", AllowanceKind.PERCENT_BASE, decimal("25"))))
        assertEquals(s, Codec.readShift(Codec.shift(s)))
        val e = EarningsEngine.calculate(PayPeriod("a", LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"), ZoneId.of("Europe/London"), "GBP"), listOf(s))
        assertEquals(e, Codec.readEstimate(Codec.estimate(e)))
        val p = Payslip("p", "a", e.period.start, e.period.endInclusive, "GBP", null, gross = decimal("140.00"))
        assertEquals(p, Codec.readPayslip(Codec.payslip(p)))
        val comparison = ComparisonEngine.compare(e, p)
        assertEquals(comparison, Codec.readComparison(Codec.comparison(comparison)))
    }
    @Test fun recordsSurviveDatabaseCloseAndReopen() = runBlocking {
        val name = "persistence-test.db"
        context.deleteDatabase(name)
        var db = Room.databaseBuilder(context, ShiftroviaDatabase::class.java, name).build()
        db.records().saveEmployer(EmployerEntity("a", "Test employer", "GBP", "15"))
        db.records().saveShift(ShiftEntity("source", "a", Codec.shift(shift())))
        db.records().saveTimer(TimerEntity(employerId = "a", start = Instant.now().toString(), breakStart = null, breaksJson = "[]"))
        db.close()
        db = Room.databaseBuilder(context, ShiftroviaDatabase::class.java, name).build()
        assertEquals(1, db.records().employers().first().size)
        assertEquals(shift(), Codec.readShift(db.records().shifts().first().single().payload))
        assertNotNull(db.records().timer().first())
        db.records().eraseRecords()
        assertTrue(db.records().shifts().first().isEmpty())
        assertNull(db.records().timer().first())
        db.close(); context.deleteDatabase(name); Unit
    }
    @Test fun comparisonRevisionIsNotOverwrittenByWorkCorrection() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ShiftroviaDatabase::class.java).build()
        val dao = db.records()
        dao.saveEmployer(EmployerEntity("a", "Test", "GBP", "15"))
        val s = shift(); dao.saveShift(ShiftEntity(s.id, "a", Codec.shift(s)))
        val period = PayPeriod("a", LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"), s.start.zone, "GBP")
        val expected = EarningsEngine.calculate(period, listOf(s))
        val slip = Payslip("p", "a", period.start, period.endInclusive, "GBP", null, gross = decimal("110"))
        dao.insertRevision(PayslipRevision("r1", "p", 1, "a", Instant.now().toString(), Codec.payslip(slip), Codec.estimate(expected), "[]", Codec.comparison(ComparisonEngine.compare(expected, slip))))
        dao.saveShift(ShiftEntity(s.id, "a", Codec.shift(s.copy(hourlyRate = decimal("20")))))
        val old = Codec.readEstimate(dao.revisions().first().single().estimateJson)
        assertEquals(0, decimal("120").compareTo(old.gross)); assertEquals(1, dao.latestRevision("p"))
        db.close()
    }
    @Test fun csvNeutralizesFormulaPrefixesAndEscapesQuotes() {
        assertEquals("\"'=1+1\"", csvCell("=1+1")); assertEquals("\"a\"\"b\"", csvCell("a\"b"))
    }
    @Test fun documentVaultDecryptsAndRejectsTampering() {
        val vault = DocumentVault(context)
        val bytes = "%PDF-1.4\nFictional test document".toByteArray()
        val stored = vault.seal(bytes, "application/pdf")
        try {
            assertArrayEquals(bytes, vault.bytes(stored.id))
            val file = java.io.File(context.filesDir, "documents/${stored.id}.enc")
            val ciphertext = file.readBytes()
            assertFalse(ciphertext.toString(Charsets.UTF_8).contains("Fictional test document"))
            ciphertext[ciphertext.lastIndex] = (ciphertext.last().toInt() xor 1).toByte()
            file.writeBytes(ciphertext)
            assertTrue(runCatching { vault.bytes(stored.id) }.isFailure)
        } finally { vault.remove(stored.id) }
    }
    @Test fun documentVaultRejectsMislabeledContent() {
        assertTrue(runCatching { DocumentVault(context).seal("<html>unsafe</html>".toByteArray(), "application/pdf") }.isFailure)
    }
    @Test fun generatedMultilingualPdfOpensAndPaginatesInAndroid(){
        val file=java.io.File.createTempFile("report-qa-",".pdf",context.cacheDir)
        try{
            file.outputStream().use{writePdf(it,(1..120).joinToString("\n"){"SHIFTROVIA $it · £2,508.00 · 給与 · الراتب · वेतन"})}
            android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY).use{descriptor->
                android.graphics.pdf.PdfRenderer(descriptor).use{pdf->
                    assertTrue(pdf.pageCount>1)
                    pdf.openPage(0).use{page->
                        assertEquals(595,page.width);assertEquals(842,page.height)
                        val image=android.graphics.Bitmap.createBitmap(page.width,page.height,android.graphics.Bitmap.Config.ARGB_8888)
                        image.eraseColor(android.graphics.Color.WHITE);page.render(image,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pixels=IntArray(image.width*image.height);image.getPixels(pixels,0,image.width,0,0,image.width,image.height)
                        assertTrue(pixels.count{it!=android.graphics.Color.WHITE}>100);image.recycle()
                    }
                }
            }
        }finally{file.delete()}
    }
}
