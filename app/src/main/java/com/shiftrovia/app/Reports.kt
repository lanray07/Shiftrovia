package com.shiftrovia.app

import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextDirectionHeuristics
import com.shiftrovia.core.Comparison
import com.shiftrovia.core.Estimate
import com.shiftrovia.core.Payslip
import java.io.OutputStream

fun csvCell(raw: String): String {
    val safe = if (raw.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$raw" else raw
    return "\"${safe.replace("\"", "\"\"")}\""
}
fun comparisonCsv(c: Comparison, headers: List<String>, label: (String) -> String): String =
    (listOf(headers) + c.rows.map { listOf(label(it.key), it.expected?.toPlainString() ?: "", it.actual?.toPlainString() ?: "", it.difference?.toPlainString() ?: "") })
        .joinToString("\r\n") { row -> row.joinToString(",") { csvCell(it) } }

fun writePdf(stream: OutputStream, text: String) {
    val document = PdfDocument()
    try {
        val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = android.graphics.Color.BLACK }
        val body = text.ifEmpty { " " }
        val layout = StaticLayout.Builder.obtain(body, 0, body.length, paint, 510)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR).setIncludePad(false).setLineSpacing(4f, 1f).build()
        var startLine = 0; var number = 1
        while (startLine < layout.lineCount) {
            val top = layout.getLineTop(startLine)
            var endLine = startLine
            while (endLine < layout.lineCount && layout.getLineBottom(endLine) - top <= 740) endLine++
            if (endLine == startLine) endLine++
            val height = layout.getLineBottom(endLine - 1) - top
            val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, number++).create())
            page.canvas.save()
            page.canvas.clipRect(42, 48, 552, 48 + height)
            page.canvas.translate(42f, 48f - top)
            layout.draw(page.canvas)
            page.canvas.restore()
            document.finishPage(page)
            startLine = endLine
        }
        document.writeTo(stream)
    } finally { document.close() }
}
