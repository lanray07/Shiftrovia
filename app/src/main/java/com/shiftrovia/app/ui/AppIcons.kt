package com.shiftrovia.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Small original vector set avoids shipping an entire icon catalogue. */
object AppIcons {
    private fun icon(name: String, data: String): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString(data).toNodes(), fill = SolidColor(Color.Black))
    }.build()
    val SpaceDashboard = icon("Dashboard", "M3,3h8v8H3zM13,3h8v5h-8zM13,10h8v11h-8zM3,13h8v8H3z")
    val CalendarMonth = icon("Calendar", "M3,4h3V2h2v2h8V2h2v2h3v18H3zM5,9v11h14V9zM7,12h3v3H7zM13,12h3v3h-3z")
    val Insights = icon("Earnings", "M3,20V11h4v9zM10,20V7h4v13zM17,20V3h4v17z")
    val ReceiptLong = icon("Payslip", "M5,2l2,2 2,-2 3,2 3,-2 2,2 2,-2v20l-2,-2 -2,2 -3,-2 -3,2 -2,-2 -2,2zM8,7v2h8V7zM8,12v2h8v-2zM8,17v2h5v-2z")
    val Tune = icon("Settings", "M3,5h18v2H3zM3,11h18v2H3zM3,17h18v2H3zM7,3h3v6H7zM14,9h3v6h-3zM7,15h3v6H7z")
    val ChevronLeft = icon("Previous", "M15,4l-8,8 8,8 2,-2 -6,-6 6,-6z")
    val ChevronRight = icon("Next", "M9,4l8,8 -8,8 -2,-2 6,-6 -6,-6z")
    val Circle = icon("Shift", "M12,2a10,10 0,1 0,0 20a10,10 0,1 0,0 -20z")
    val Close = icon("Close", "M5,3l7,7 7,-7 2,2 -7,7 7,7 -2,2 -7,-7 -7,7 -2,-2 7,-7 -7,-7z")
    val ArrowBack = icon("Back", "M12,3l2,2 -6,6h13v2H8l6,6 -2,2 -9,-9z")
    val Language = icon("Language", "M12,2a10,10 0,1 0,0 20a10,10 0,1 0,0 -20zM11,4v7H5a8,8 0,0 1,6 -7zM13,4a8,8 0,0 1,6 7h-6zM5,13h6v7a8,8 0,0 1,-6 -7zM13,13h6a8,8 0,0 1,-6 7z")
    val MicNone = icon("Voice", "M9,3h6v11H9zM6,10h2v5h8v-5h2v7h-5v3h4v2H7v-2h4v-3H6z")
}
