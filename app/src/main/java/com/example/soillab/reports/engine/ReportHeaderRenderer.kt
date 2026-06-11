package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.R
import com.example.soillab.data.TestInfo

class ReportHeaderRenderer {

    val headerHeight = 160f

    private val paintTextTitle = Paint().apply {
        color = Color.BLACK
        textSize = 16f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val paintTextLabel = Paint().apply {
        color = Color.DKGRAY
        textSize = 9f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    private val paintTextValue = Paint().apply {
        color = Color.BLACK
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 1f
    }

    fun drawHeader(context: Context, canvas: Canvas, startY: Float, width: Float, testInfo: TestInfo, reportTitle: String) {
        val margin = 40f
        // Draw title
        canvas.drawText(reportTitle, margin + width / 2, startY + 20f, paintTextTitle)

        // Draw a line under the title
        canvas.drawLine(margin, startY + 35f, margin + width, startY + 35f, paintLine)

        // Draw project info table
        val tableTop = startY + 45f
        val tableRect = RectF(margin, tableTop, margin + width, tableTop + 100f)
        canvas.drawRect(tableRect, paintLine.apply { style = Paint.Style.STROKE })

        val col1X = margin + 10f
        val col2X = margin + width / 3
        val col3X = margin + 2 * width / 3

        val row1Y = tableTop + 20f
        val row2Y = tableTop + 45f
        val row3Y = tableTop + 70f
        
        // Column 1
        canvas.drawText("${context.getString(R.string.rep_header_project_name)}:", col1X, row1Y, paintTextLabel)
        canvas.drawText(testInfo.projectName, col1X, row1Y + 12f, paintTextValue)
        canvas.drawText("${context.getString(R.string.rep_header_client)}:", col1X, row2Y, paintTextLabel)
        canvas.drawText(testInfo.clientName, col1X, row2Y + 12f, paintTextValue)
        canvas.drawText("${context.getString(R.string.rep_header_location)}:", col1X, row3Y, paintTextLabel)
        canvas.drawText(testInfo.location, col1X, row3Y + 12f, paintTextValue)
        
        // Column 2
        canvas.drawText("${context.getString(R.string.rep_header_borehole_no)}:", col2X, row1Y, paintTextLabel)
        canvas.drawText(testInfo.boreholeNo, col2X, row1Y + 12f, paintTextValue)
        canvas.drawText("${context.getString(R.string.rep_header_sample_no)}:", col2X, row2Y, paintTextLabel)
        canvas.drawText(testInfo.sampleNo, col2X, row2Y + 12f, paintTextValue)
        canvas.drawText("${context.getString(R.string.rep_header_depth)}:", col2X, row3Y, paintTextLabel)
        canvas.drawText(testInfo.depth, col2X, row3Y + 12f, paintTextValue)

        // Column 3
        canvas.drawText("${context.getString(R.string.rep_header_test_date)}:", col3X, row1Y, paintTextLabel)
        canvas.drawText(testInfo.testDate, col3X, row1Y + 12f, paintTextValue)
        canvas.drawText("${context.getString(R.string.rep_header_tested_by)}:", col3X, row2Y, paintTextLabel)
        canvas.drawText(testInfo.testedBy, col3X, row2Y + 12f, paintTextValue)
        canvas.drawText("${context.getString(R.string.rep_header_checked_by)}:", col3X, row3Y, paintTextLabel)
        canvas.drawText(testInfo.checkedBy, col3X, row3Y + 12f, paintTextValue)
    }
}
