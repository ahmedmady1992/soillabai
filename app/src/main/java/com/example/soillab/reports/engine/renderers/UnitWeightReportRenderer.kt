package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.data.TestInfo
import com.example.soillab.data.UnitWeightCore
import com.example.soillab.project.Project
import com.example.soillab.reports.ReportRenderer
import com.example.soillab.reports.engine.Table
import java.util.*

class UnitWeightReportRenderer {
    fun render(canvas: Canvas, startY: Float, contentWidth: Float, report: UnitWeightCore) {
        val marginLeft = 40f
        var yPos = startY
        val tablePaint = createTextPaint()
        val tableHeaderPaint = createTextPaint().apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }


        // --- TEST DATA SECTION ---
        drawSectionHeader(canvas, "Test Data", yPos, contentWidth)
        yPos += 30f

        val table = Table(
            startX = marginLeft,
            startY = yPos,
            width = contentWidth,
            numCols = 2,
            rowHeight = 28f
        )
        table.setHeader(
            canvas, tableHeaderPaint,
            "Description", "Value"
        )
        table.addRow(
            canvas, tablePaint,
            "Mass of Measure (kg)", report.data.weightMold
        )
        table.addRow(
            canvas, tablePaint,
            "Mass of Measure + Aggregate (kg)", report.data.weightMoldAndSample
        )
        table.addRow(
            canvas, tablePaint,
            "Volume of Measure (m³)", report.data.volumeMold
        )
        table.draw(canvas, Paint().apply { color = android.graphics.Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
        yPos = table.getCurrentY() + 40f

        // --- RESULTS SECTION ---
        report.result?.let { res ->
            drawSectionHeader(canvas, "Calculated Results", yPos, contentWidth)
            yPos += 30f

            val resultTable = Table(
                startX = marginLeft,
                startY = yPos,
                width = contentWidth,
                numCols = 3,
                rowHeight = 35f
            )
            resultTable.setColumnWidths(floatArrayOf(0.5f, 0.25f, 0.25f))
            resultTable.setHeader(
                canvas, tableHeaderPaint,
                "Parameter", "Value", "Unit"
            )

            resultTable.addRow(
                canvas, tablePaint,
                "Unit Weight (γ)",
                String.format(Locale.US, "%.1f", res.unitWeight),
                "kg/m³"
            )
            resultTable.addRow(
                canvas, tablePaint,
                "Voids in Aggregate",
                String.format(Locale.US, "%.1f", res.voidContent),
                "%"
            )
            resultTable.draw(canvas, Paint().apply { color = android.graphics.Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
        }
    }
    
    private fun createTextPaint(): Paint {
        return Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 9f
            isAntiAlias = true
        }
    }

    private fun drawSectionHeader(canvas: Canvas, title: String, y: Float, contentWidth: Float) {
        val marginLeft = 40f
        val paint = createTextPaint().apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, marginLeft, y, paint)
        val linePaint = Paint().apply { color = android.graphics.Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE }
        canvas.drawLine(marginLeft, y + 5, marginLeft + contentWidth, y + 5, linePaint)
    }

    companion object : ReportRenderer() {
        fun createPdf(context: Context, report: UnitWeightReport, project: Project?) {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            drawHeader(canvas, "Unit Weight of Aggregate Test")

            var yPos = 120f
            drawProjectInfo(canvas, project, yPos, context)
            yPos += 80

            drawTestInfoSection(canvas, report.testInfo, yPos)
            yPos += 100

            renderReportContent(canvas, yPos, (PAGE_WIDTH - 80).toFloat(), report)

            document.finishPage(page)
            saveAndOpenFile(context, document, "UnitWeight_Report_${report.testInfo.sampleNo}.pdf")
        }

        private fun drawTestInfoSection(canvas: Canvas, testInfo: TestInfo, startY: Float) {
            var yPos = startY
            val textPaint = createTextPaint()
            val labelX = 45f
            val valueX = 180f
            val col2LabelX = 310f
            val col2ValueX = 450f

            drawSectionHeader(canvas, "Sample Information", yPos)
            yPos += 25f

            drawTextPair(canvas, "Borehole No.", testInfo.boreholeNo, labelX, valueX, yPos, textPaint)
            drawTextPair(canvas, "Sample No.", testInfo.sampleNo, col2LabelX, col2ValueX, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, "Sample Description", testInfo.sampleDescription, labelX, valueX, yPos, textPaint)
            drawTextPair(canvas, "Depth", testInfo.depth, col2LabelX, col2ValueX, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, "Test Date", testInfo.testDate, labelX, valueX, yPos, textPaint)
        }


        private fun renderReportContent(canvas: Canvas, startY: Float, contentWidth: Float, report: UnitWeightReport) {
            val marginLeft = 40f
            var yPos = startY
            val tablePaint = createTextPaint()
            val tableHeaderPaint = createTextPaint().apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }


            // --- TEST DATA SECTION ---
            drawSectionHeader(canvas, "Test Data", yPos)
            yPos += 30f

            val table = Table(
                startX = marginLeft,
                startY = yPos,
                width = contentWidth,
                numCols = 2,
                rowHeight = 28f
            )
            table.setHeader(
                canvas, tableHeaderPaint,
                "Description", "Value"
            )
            table.addRow(
                canvas, tablePaint,
                "Mass of Measure (kg)", report.data.measureMass
            )
            table.addRow(
                canvas, tablePaint,
                "Mass of Measure + Aggregate (kg)", report.data.measurePlusAggMass
            )
            table.addRow(
                canvas, tablePaint,
                "Volume of Measure (m³)", report.data.measureVolume
            )
            table.addRow(
                canvas, tablePaint,
                "Bulk Dry Specific Gravity (Gs)", if (report.data.bulkDrySpecificGravity.isNotBlank()) report.data.bulkDrySpecificGravity else "N/A"
            )
            table.draw(canvas, Paint().apply { color = android.graphics.Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
            yPos = table.getCurrentY() + 40f

            // --- RESULTS SECTION ---
            drawSectionHeader(canvas, "Calculated Results", yPos)
            yPos += 30f

            val resultTable = Table(
                startX = marginLeft,
                startY = yPos,
                width = contentWidth,
                numCols = 3,
                rowHeight = 35f
            )
            resultTable.setColumnWidths(floatArrayOf(0.5f, 0.25f, 0.25f))
            resultTable.setHeader(
                canvas, tableHeaderPaint,
                "Parameter", "Value", "Unit"
            )

            report.result?.let { res ->
                resultTable.addRow(
                    canvas, tablePaint,
                    "Unit Weight (γ)",
                    res.unitWeight?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A",
                    "kg/m³"
                )
                if (res.voidsPercent != null) {
                    resultTable.addRow(
                        canvas, tablePaint,
                        "Voids in Aggregate",
                        String.format(Locale.US, "%.1f", res.voidsPercent),
                        "%"
                    )
                }
            }
            resultTable.draw(canvas, Paint().apply { color = android.graphics.Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
        }
    }
}