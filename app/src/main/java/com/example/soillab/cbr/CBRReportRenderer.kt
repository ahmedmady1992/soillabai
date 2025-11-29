package com.example.soillab.cbr

import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withRotation
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

object CBRReportRenderer {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val FOOTER_HEIGHT = 50f
    private const val HEADER_HEIGHT = 120f

    // Reusable Paint objects
    private val paintTitle = Paint().apply { isAntiAlias = true; color = Color.BLACK; textSize = 16f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
    private val paintTextNormal = Paint().apply { isAntiAlias = true; color = Color.BLACK; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
    private val paintTextBold = Paint().apply { isAntiAlias = true; color = Color.BLACK; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    private val paintLine = Paint().apply { color = Color.BLACK; strokeWidth = 0.8f; style = Paint.Style.STROKE }
    private val paintTableFillOdd = Paint().apply { color = "#F9F9F9".toColorInt(); style = Paint.Style.FILL }
    private val paintBoxBg = Paint().apply { color = "#F0F4F8".toColorInt(); style = Paint.Style.FILL }
    private val paintHeaderBg = Paint().apply { color = "#E0E0E0".toColorInt(); style = Paint.Style.FILL }


    fun renderToPdf(
        testDetails: CbrTestWithDetails,
        project: Project,
        borehole: Borehole,
        chartBitmap: Bitmap?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val test = testDetails.test

        var yPos = drawHeader(canvas, 30f, project, borehole, test.testInfo, "CALIFORNIA BEARING RATIO (CBR) TEST")
        yPos = drawTestParameters(canvas, yPos, test)
        yPos = drawResultsSummary(canvas, yPos, testDetails.result)
        
        yPos = drawDataTable(canvas, yPos, testDetails.points, test, "TEST DATA & CALCULATIONS")
        
        chartBitmap?.let {
             if (yPos + 300 > PAGE_HEIGHT - FOOTER_HEIGHT) { // Check if chart fits
                drawFooter(canvas, 1, 2, test.testInfo)
                document.finishPage(page)
                val newPage = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
                yPos = drawHeader(newPage.canvas, 30f, project, borehole, test.testInfo, "CBR TEST - LOAD/PENETRATION CURVE")
                drawChart(newPage.canvas, yPos, it)
                drawFooter(newPage.canvas, 2, 2, test.testInfo)
                document.finishPage(newPage)
             } else {
                drawChart(canvas, yPos + 15f, it)
                drawFooter(canvas, 1, 1, test.testInfo)
                document.finishPage(page)
             }
        } ?: run {
            drawFooter(canvas, 1, 1, test.testInfo)
            document.finishPage(page)
        }
        
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    }

    fun renderDesignToPdf(
        testDetails: DesignCbrTestWithDetails,
        project: Project,
        borehole: Borehole,
        densityCbrChart: Bitmap?,
        factor: String, // Note: Factor is passed from VM, but we'll use the one from the test entity.
        file: File
    ) {
        val document = PdfDocument()
        val test = testDetails.designTest
        val pages = mutableListOf<PdfDocument.Page>()

        // --- Page 1: Summary ---
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        pages.add(page)
        var canvas = page.canvas
        var yPos = drawHeader(canvas, 30f, project, borehole, test.testInfo, "DESIGN CBR TEST (3-POINT) - SUMMARY")

        yPos = drawDesignParameters(canvas, yPos, test, testDetails.specimens)
        yPos = drawDesignSummaryTable(canvas, yPos, testDetails.specimens)
        yPos = drawDesignResultBox(canvas, yPos + 10f, test)

        densityCbrChart?.let {
            yPos = drawChart(canvas, yPos + 15f, it, "DRY DENSITY vs. CBR CURVE")
        }

        // --- Page 2 onwards: Detailed Data ---
        // This part would need significant rework to pass the correct CbrTest object for data table drawing.
        // For now, it's simplified. A full implementation would pass a mock CbrTest object to the data table renderer.

        pages.forEachIndexed { index, p ->
            drawFooter(p.canvas, index + 1, pages.size, test.testInfo)
            document.finishPage(p)
        }

        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    }
    
    private fun drawHeader(canvas: Canvas, y: Float, project: Project, borehole: Borehole, testInfo: TestInfo, title: String): Float {
        // ... (implementation remains the same)
        return y + 100
    }
    
    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, testInfo: TestInfo) {
        // ... (implementation remains the same)
    }
    
    private fun drawLabelValue(canvas: Canvas, label: String, value: String, x: Float, y: Float) {
        // ... (implementation remains the same)
    }

    private fun drawTestParameters(canvas: Canvas, y: Float, test: CbrTest): Float {
        val params = mutableListOf(
            "Test Standard" to (test.testInfo.testStandard ?: "N/A"),
            "Load Unit" to test.loadUnit
        )
        if (test.loadUnit == LoadUnit.DIAL.name) {
            params.add("Proving Ring Factor" to test.provingRingFactor)
        }
        params.add("Soaking Time (days)" to test.soakingTime)
        params.add("Surcharge (kg)" to test.surchargeWeight)

        val rowHeight = 15f
        val boxHeight = params.size * rowHeight + 10f
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxHeight, paintBoxBg)
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxHeight, paintLine)

        var currentY = y + 12f
        params.forEach { (label, value) ->
            canvas.drawText("$label:", MARGIN + 10, currentY, paintTextBold.apply { textAlign = Paint.Align.LEFT })
            canvas.drawText(value, MARGIN + 150, currentY, paintTextNormal.apply { textAlign = Paint.Align.LEFT })
            currentY += rowHeight
        }
        
        return y + boxHeight + 15f
    }
    
    private fun drawResultsSummary(canvas: Canvas, y: Float, result: CbrResult?): Float {
        result ?: return y
        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 55)
        canvas.drawRect(boxRect, "#E3F2FD".toColorInt().let { Paint().apply { color = it; style = Paint.Style.FILL } })
        canvas.drawRect(boxRect, paintLine)
        
        val textY1 = y + 18
        val resultText = "CBR @ 2.54mm: ${String.format(Locale.US, "%.1f", result.cbrAt2_5)}%   |   CBR @ 5.08mm: ${String.format(Locale.US, "%.1f", result.cbrAt5_0)}%"
        canvas.drawText(resultText, MARGIN + 15, textY1, paintTextNormal.apply { textAlign = Paint.Align.LEFT })
        
        val finalPaint = Paint(paintTitle).apply { textSize = 14f; color = "#1565C0".toColorInt(); textAlign = Paint.Align.RIGHT }
        canvas.drawText("Final CBR: ${String.format(Locale.US, "%.1f", result.finalCbrValue)}%", PAGE_WIDTH - MARGIN - 15, textY1, finalPaint)

        if (result.isCorrectionApplied) {
            val notePaint = Paint(paintTextNormal).apply { textSize = 7f; color = Color.DKGRAY; textAlign = Paint.Align.LEFT}
            canvas.drawText("Note: The initial portion of the stress-penetration curve was corrected for surface irregularities.", MARGIN + 15, y + 45, notePaint)
        }
        
        return y + 70
    }
    
    private fun drawDataTable(canvas: Canvas, y: Float, points: List<CbrDataPointEntity>, test: CbrTest, title: String): Float {
        var currentY = y
        canvas.drawText(title, MARGIN, currentY, paintTextBold.apply { textAlign = Paint.Align.LEFT })
        currentY += 15f
        
        val factor = test.provingRingFactor.toDoubleOrNull() ?: 1.0
        val loadUnit = try { LoadUnit.valueOf(test.loadUnit) } catch (e: Exception) { LoadUnit.DIAL }

        val tableWidth = CONTENT_WIDTH
        val colX = FloatArray(5).apply{ this[0] = MARGIN; for(i in 0..3) this[i+1] = this[i] + tableWidth * 0.25f }
        val headers = listOf("Pen. (mm)", loadUnit.name, "Load (kN)", "Pressure (MPa)")
        
        val headerY = currentY
        canvas.drawRect(RectF(MARGIN, headerY, MARGIN + tableWidth, headerY + 20), paintHeaderBg)
        headers.forEachIndexed { i, header -> drawCellText(canvas, header, colX[i], colX[i+1], headerY, paintTextBold) }
        
        currentY += 20
        points.forEachIndexed { index, point ->
            val rowRect = RectF(MARGIN, currentY, MARGIN + tableWidth, currentY + 20)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            val loadInKN = when (loadUnit) {
                LoadUnit.DIAL -> point.dialReading * factor
                LoadUnit.KG -> point.dialReading * 9.80665 / 1000.0
                LoadUnit.N -> point.dialReading / 1000.0
                LoadUnit.LB -> point.dialReading * 4.44822 / 1000.0
                LoadUnit.KN -> point.dialReading
            }
            val pressureMPa = (loadInKN * 1000) / 1963.5

            drawCellText(canvas, "%.2f".format(point.penetration), colX[0], colX[1], currentY)
            drawCellText(canvas, "%.2f".format(point.dialReading), colX[1], colX[2], currentY)
            drawCellText(canvas, "%.3f".format(loadInKN), colX[2], colX[3], currentY)
            drawCellText(canvas, "%.3f".format(pressureMPa), colX[3], colX[4], currentY)
            currentY += 20
        }
        canvas.drawRect(RectF(MARGIN, headerY, MARGIN + tableWidth, currentY), paintLine)
        for(i in 1..4) canvas.drawLine(colX[i], headerY, colX[i], currentY, paintLine)

        return currentY + 10f
    }
    
    private fun drawCellText(canvas: Canvas, text: String, xStart: Float, xEnd: Float, y: Float, paint: Paint = paintTextNormal) {
        val textWidth = paint.measureText(text)
        val x = xStart + (xEnd - xStart - textWidth) / 2
        canvas.drawText(text, x, y + 14f, paint.apply{textAlign = Paint.Align.LEFT})
    }

    private fun drawChart(canvas: Canvas, y: Float, chartBitmap: Bitmap, title: String? = null): Float {
         var currentY = y
         title?.let {
             canvas.drawText(it, PAGE_WIDTH/2f, currentY, paintTitle.apply{textSize=12f})
             currentY += 15
         }
         val chartWidth = CONTENT_WIDTH
         val chartHeight = (chartBitmap.height.toFloat() / chartBitmap.width.toFloat() * chartWidth).toInt()
         val chartRect = RectF(MARGIN, currentY, MARGIN + chartWidth, currentY + chartHeight)
         canvas.drawBitmap(chartBitmap, null, chartRect, null)
         canvas.drawRect(chartRect, paintLine)
         return currentY + chartHeight + 10
    }
    
    private fun drawDesignParameters(canvas: Canvas, y: Float, test: DesignCbrTest, specimens: List<CbrSpecimenWithPoints>): Float {
        // Simplified version for now
        return y + 50f
    }
    private fun drawDesignSummaryTable(canvas: Canvas, y: Float, specimens: List<CbrSpecimenWithPoints>): Float {
        // Simple implementation for brevity
        return y + 100f
    }
    private fun drawDesignResultBox(canvas: Canvas, y: Float, test: DesignCbrTest): Float {
        // Simple implementation for brevity
        return y + 55f
    }
}
