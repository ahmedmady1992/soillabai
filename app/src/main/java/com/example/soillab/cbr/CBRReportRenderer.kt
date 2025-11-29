package com.example.soillab.cbr

import android.content.Context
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
import kotlin.math.min

object CBRReportRenderer {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN

    // --- Paints ---
    private val paintTitle = Paint().apply {
        color = Color.BLACK
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintTextNormal = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    private val paintTextBold = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 0.8f
        style = Paint.Style.STROKE
    }

    private val paintTableFillOdd = Paint().apply {
        color = "#F9F9F9".toColorInt()
        style = Paint.Style.FILL
    }

    private val paintBoxBg = Paint().apply {
        color = "#F0F4F8".toColorInt()
        style = Paint.Style.FILL
    }

    private val paintHeaderBg = Paint().apply {
        color = "#E0E0E0".toColorInt()
        style = Paint.Style.FILL
    }

    private val paintGrid = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 0.5f
        style = Paint.Style.STROKE
    }

    private val curveColors = listOf(Color.RED, Color.BLUE, Color.parseColor("#388E3C"))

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

        var yPos = 30f
        yPos = drawHeader(canvas, yPos, project, borehole, test.testInfo, "CALIFORNIA BEARING RATIO (CBR) TEST")
        yPos = drawTestParameters(canvas, yPos, test)
        yPos = drawResultsSummary(canvas, yPos, testDetails.result)
        yPos = drawDataTable(canvas, yPos, testDetails.points, test.provingRingFactor)
        
        chartBitmap?.let {
            yPos = drawChart(canvas, yPos, it)
        }
        
        drawApprovalSection(canvas, PAGE_HEIGHT - 110f, test.isApproved, test.approvedBy, test.approvalDate, test.testInfo)

        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    }

    fun renderDesignToPdf(
        testDetails: DesignCbrTestWithDetails,
        project: Project,
        borehole: Borehole,
        densityCbrChart: Bitmap?,
        factor: String,
        file: File
    ) {
        val document = PdfDocument()
        val test = testDetails.designTest

        // --- PAGE 1: Overall Results & Combined Curves ---
        val pageInfo1 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page1 = document.startPage(pageInfo1)
        val canvas1 = page1.canvas
        var yPos = 30f

        yPos = drawHeader(canvas1, yPos, project, borehole, test.testInfo, "DESIGN CBR TEST (3-POINT)")
        
        // Design Parameters
        val boxRectParams = RectF(MARGIN, yPos, PAGE_WIDTH - MARGIN, yPos + 40)
        canvas1.drawRect(boxRectParams, paintBoxBg)
        canvas1.drawRect(boxRectParams, paintLine)
        
        canvas1.drawText("Proctor MDD:", MARGIN + 10, yPos + 18, paintTextBold.apply { textAlign = Paint.Align.LEFT })
        canvas1.drawText("${test.proctorMDD} g/cm³", MARGIN + 85, yPos + 18, paintTextNormal)
        canvas1.drawText("Target Compaction:", MARGIN + 180, yPos + 18, paintTextBold)
        canvas1.drawText("${test.targetCompactionPercent}%", MARGIN + 280, yPos + 18, paintTextNormal)
        canvas1.drawText("Target Density:", MARGIN + 10, yPos + 33, paintTextBold)
        canvas1.drawText("${String.format(Locale.US, "%.2f", test.targetDryDensity ?: 0.0)} g/cm³", MARGIN + 85, yPos + 33, paintTextNormal)
        
        yPos += 55f
        yPos = drawDesignSummaryTable(canvas1, yPos, testDetails.specimens)

        // Result Box
        yPos += 15f
        val boxRectResult = RectF(MARGIN, yPos, PAGE_WIDTH - MARGIN, yPos + 50)
        canvas1.drawRect(boxRectResult, "#E3F2FD".toColorInt().let { Paint().apply { color = it; style = Paint.Style.FILL } })
        canvas1.drawRect(boxRectResult, paintLine)
        
        val resultPaint = Paint(paintTitle).apply { textSize = 14f; color = "#1565C0".toColorInt(); textAlign = Paint.Align.CENTER }
        val resultText = "DESIGN CBR VALUE: ${String.format(Locale.US, "%.1f", test.designCbrValue ?: 0.0)}%"
        canvas1.drawText(resultText, (PAGE_WIDTH / 2).toFloat(), yPos + 32, resultPaint)
        
        yPos += 80f
        // Combined Load-Penetration Chart
        yPos = drawMultiCurveCbrChart(canvas1, yPos, testDetails.specimens, factor)

        drawApprovalSection(canvas1, PAGE_HEIGHT - 110f, test.isApproved, test.approvedBy, test.approvalDate, test.testInfo)
        document.finishPage(page1)

        // --- PAGE 2: Detailed Data Tables & Density vs CBR Curve ---
        val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page2 = document.startPage(pageInfo2)
        val canvas2 = page2.canvas
        yPos = 30f
        
        canvas2.drawText("DESIGN CBR - DETAILED TEST DATA", PAGE_WIDTH / 2f, yPos + 15, paintTitle)
        canvas2.drawText("Sample No: ${test.testInfo.sampleNo}", PAGE_WIDTH / 2f, yPos + 30, paintTextNormal.apply { textAlign = Paint.Align.CENTER })
        yPos += 55f
        
        testDetails.specimens.forEachIndexed { index, specimen ->
            if (yPos > PAGE_HEIGHT - 200) { /* handle overflow if necessary */ }
            canvas2.drawText("${specimen.specimen.blowCount} BLOWS SPECIMEN DATA", MARGIN, yPos, paintTextBold.apply { textAlign = Paint.Align.LEFT })
            yPos += 10f
            yPos = drawDataTable(canvas2, yPos, specimen.points, factor, false)
            yPos += 20f
        }

        // Professional Density vs CBR Chart
        yPos += 10f
        yPos = drawDensityVsCbrChart(canvas2, yPos, testDetails)

        document.finishPage(page2)

        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    }

    private fun drawHeader(canvas: Canvas, y: Float, project: Project, borehole: Borehole, testInfo: TestInfo, title: String): Float {
        var currentY = y
        val centerX = PAGE_WIDTH / 2f
        val mainTitlePaint = Paint(paintTitle).apply { textSize = 18f; textAlign = Paint.Align.CENTER }
        canvas.drawText("SOIL MASTER LABORATORY", centerX, currentY + 15, mainTitlePaint)
        canvas.drawText(title, centerX, currentY + 35, paintTitle.apply { textAlign = Paint.Align.CENTER })
        currentY += 50
        val rowHeight = 18f
        val tableTop = currentY
        val col2X = MARGIN + CONTENT_WIDTH * 0.5f
        for (i in 0..4) canvas.drawLine(MARGIN, tableTop + i * rowHeight, PAGE_WIDTH - MARGIN, tableTop + i * rowHeight, paintLine)
        canvas.drawLine(MARGIN, tableTop, MARGIN, tableTop + 4 * rowHeight, paintLine)
        canvas.drawLine(col2X, tableTop, col2X, tableTop + 4 * rowHeight, paintLine)
        canvas.drawLine(PAGE_WIDTH - MARGIN, tableTop, PAGE_WIDTH - MARGIN, tableTop + 4 * rowHeight, paintLine)
        var rowY = tableTop
        val padding = 5f
        drawLabelValue(canvas, "PROJECT NAME", testInfo.projectName.ifEmpty { project.projectName }, MARGIN + padding, rowY)
        drawLabelValue(canvas, "SAMPLE NO", testInfo.sampleNo, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CLIENT", testInfo.clientName.ifEmpty { project.clientName ?: "" }, MARGIN + padding, rowY)
        drawLabelValue(canvas, "LOCATION / BH NO", "${testInfo.location.ifEmpty { project.location ?: "" }} / ${testInfo.boreholeNo.ifEmpty { borehole.boreholeName }}", col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "SAMPLE DEPTH", testInfo.depth, MARGIN + padding, rowY)
        drawLabelValue(canvas, "TEST DATE", testInfo.testDate, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "DESCRIPTION", testInfo.sampleDescription, MARGIN + padding, rowY)
        drawLabelValue(canvas, "REPORT DATE", SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()), col2X + padding, rowY)
        return tableTop + 4 * rowHeight + 20f
    }

    private fun drawLabelValue(canvas: Canvas, label: String, value: String?, x: Float, y: Float) {
        val labelPaint = Paint(paintTextNormal).apply { textSize = 7f; color = Color.DKGRAY; textAlign = Paint.Align.LEFT }
        canvas.drawText(label, x, y + 8f, labelPaint)
        canvas.drawText(value ?: "-", x, y + 16f, paintTextBold.apply { textAlign = Paint.Align.LEFT })
    }

    private fun drawTestParameters(canvas: Canvas, y: Float, test: CbrTest): Float {
        var currentY = y
        canvas.drawText("TEST PARAMETERS", MARGIN, currentY, paintTextBold.apply { textAlign = Paint.Align.LEFT })
        canvas.drawLine(MARGIN, currentY + 3, PAGE_WIDTH - MARGIN, currentY + 3, paintLine)
        currentY += 18f
        val col1X = MARGIN; val col2X = MARGIN + CONTENT_WIDTH / 3; val col3X = MARGIN + 2 * CONTENT_WIDTH / 3
        canvas.drawText("Moisture Content:", col1X, currentY, paintTextBold)
        canvas.drawText("${test.moistureContent} %", col1X + 85, currentY, paintTextNormal)
        canvas.drawText("Dry Density:", col2X, currentY, paintTextBold)
        canvas.drawText("${test.dryDensity} g/cm³", col2X + 85, currentY, paintTextNormal)
        canvas.drawText("Proving Ring Factor:", col3X, currentY, paintTextBold)
        canvas.drawText("${test.provingRingFactor} kN/div", col3X + 90, currentY, paintTextNormal)
        currentY += 15f
        canvas.drawText("Surcharge Weight:", col1X, currentY, paintTextBold)
        canvas.drawText("${test.surchargeWeight} kg", col1X + 85, currentY, paintTextNormal)
        canvas.drawText("Soaking Time:", col2X, currentY, paintTextBold)
        canvas.drawText("${test.soakingTime} days", col2X + 85, currentY, paintTextNormal)
        return currentY + 20f
    }

    private fun drawResultsSummary(canvas: Canvas, y: Float, result: CbrResult?): Float {
        result ?: return y
        var currentY = y
        val boxRect = RectF(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + 60)
        canvas.drawRect(boxRect, paintBoxBg); canvas.drawRect(boxRect, paintLine)
        currentY += 20; val col1X = MARGIN + 20
        canvas.drawText("CBR @ 2.54 mm (%):", col1X, currentY, paintTextBold.apply { textAlign = Paint.Align.LEFT })
        canvas.drawText(String.format(Locale.US, "%.1f", result.cbrAt2_5), col1X + 110, currentY, paintTextNormal)
        canvas.drawText("CBR @ 5.08 mm (%):", col1X, currentY + 20, paintTextBold)
        canvas.drawText(String.format(Locale.US, "%.1f", result.cbrAt5_0), col1X + 110, currentY + 20, paintTextNormal)
        val finalCbrPaint = Paint(paintTitle).apply { textAlign = Paint.Align.CENTER; textSize=15f; color = "#0D47A1".toColorInt() }
        canvas.drawText("FINAL CBR VALUE: ${String.format(Locale.US, "%.1f", result.finalCbrValue)} %", CONTENT_WIDTH / 2 + MARGIN + 100, currentY + 12, finalCbrPaint)
        return currentY + 55
    }
    
    private fun drawDataTable(canvas: Canvas, y: Float, points: List<CbrDataPointEntity>, factorStr: String, drawTitle: Boolean = true): Float {
        var currentY = y; val factor = factorStr.toDoubleOrNull() ?: 1.0
        if (drawTitle) { canvas.drawText("TEST DATA & CALCULATIONS", MARGIN, currentY, paintTextBold.apply { textAlign = Paint.Align.LEFT }); currentY += 12f }
        val colX = FloatArray(5); colX[0] = MARGIN; for (i in 0..3) colX[i + 1] = colX[i] + (CONTENT_WIDTH * 0.25f)
        val headers = listOf("Penetration (mm)", "Dial Reading", "Load (kN)", "Pressure (MPa)")
        canvas.drawRect(RectF(MARGIN, currentY, MARGIN + CONTENT_WIDTH, currentY + 20), paintHeaderBg); canvas.drawRect(RectF(MARGIN, currentY, MARGIN + CONTENT_WIDTH, currentY + 20), paintLine)
        paintTextBold.textAlign = Paint.Align.CENTER
        for (i in headers.indices) { canvas.drawText(headers[i], colX[i] + (colX[i+1]-colX[i])/2, currentY + 14f, paintTextBold); if(i>0) canvas.drawLine(colX[i], currentY, colX[i], currentY+20, paintLine) }
        currentY += 20; paintTextNormal.textAlign = Paint.Align.CENTER
        points.forEachIndexed { index, point ->
            val rowRect = RectF(MARGIN, currentY, MARGIN + CONTENT_WIDTH, currentY + 20)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            val load = point.dialReading * factor; val pressureMPa = (load * 1000) / 1935.48
            drawCellText(canvas, String.format(Locale.US, "%.2f", point.penetration), colX[0], colX[1], currentY)
            drawCellText(canvas, String.format(Locale.US, "%.2f", point.dialReading), colX[1], colX[2], currentY)
            drawCellText(canvas, String.format(Locale.US, "%.2f", load), colX[2], colX[3], currentY)
            drawCellText(canvas, String.format(Locale.US, "%.2f", pressureMPa), colX[3], colX[4], currentY)
            canvas.drawRect(rowRect, paintLine); for(i in 1 until 4) canvas.drawLine(colX[i], currentY, colX[i], currentY+20, paintLine)
            currentY += 20
        }
        return currentY
    }

    private fun drawDesignSummaryTable(canvas: Canvas, y: Float, specimens: List<CbrSpecimenWithPoints>): Float {
        var currentY = y; canvas.drawText("SPECIMEN RESULTS SUMMARY", MARGIN, currentY, paintTextBold.apply { textAlign = Paint.Align.LEFT }); currentY += 12f
        val colX = FloatArray(5); colX[0] = MARGIN; val widths = floatArrayOf(0.2f, 0.3f, 0.3f, 0.2f); for (i in 0..3) colX[i+1] = colX[i] + (CONTENT_WIDTH * widths[i])
        val headers = listOf("Blows", "Dry Density (g/cm³)", "Moisture (%)", "CBR (%)")
        canvas.drawRect(RectF(MARGIN, currentY, MARGIN + CONTENT_WIDTH, currentY + 20), paintHeaderBg); canvas.drawRect(RectF(MARGIN, currentY, MARGIN + CONTENT_WIDTH, currentY + 20), paintLine)
        paintTextBold.textAlign = Paint.Align.CENTER
        for (i in headers.indices) { canvas.drawText(headers[i], colX[i] + (colX[i+1]-colX[i])/2, currentY + 14f, paintTextBold); if(i>0) canvas.drawLine(colX[i], currentY, colX[i], currentY+20, paintLine) }
        currentY += 20; paintTextNormal.textAlign = Paint.Align.CENTER
        specimens.forEachIndexed { index, spec ->
            val rowRect = RectF(MARGIN, currentY, MARGIN + CONTENT_WIDTH, currentY + 20)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            drawCellText(canvas, spec.specimen.blowCount.toString(), colX[0], colX[1], currentY)
            drawCellText(canvas, String.format(Locale.US, "%.2f", spec.specimen.achievedDryDensity), colX[1], colX[2], currentY)
            drawCellText(canvas, String.format(Locale.US, "%.1f", spec.specimen.moistureContent), colX[2], colX[3], currentY)
            drawCellText(canvas, String.format(Locale.US, "%.1f", spec.specimen.result.finalCbrValue), colX[3], colX[4], currentY)
            canvas.drawRect(rowRect, paintLine); for(i in 1 until 4) canvas.drawLine(colX[i], currentY, colX[i], currentY+20, paintLine); currentY += 20
        }
        return currentY
    }

    private fun drawCellText(canvas: Canvas, text: String, xStart: Float, xEnd: Float, yStart: Float) {
        canvas.drawText(text, xStart + (xEnd - xStart) / 2, yStart + 14f, paintTextNormal)
    }

    private fun drawChart(canvas: Canvas, y: Float, chartBitmap: Bitmap, width: Int = (CONTENT_WIDTH - 40).toInt(), height: Int? = null): Float {
         val chartWidth = width; val chartHeight = height ?: (chartBitmap.height.toFloat() / chartBitmap.width.toFloat() * chartWidth).toInt()
         val chartRect = RectF(MARGIN + (CONTENT_WIDTH - chartWidth)/2, y, MARGIN + (CONTENT_WIDTH - chartWidth)/2 + chartWidth, y + chartHeight)
         canvas.drawBitmap(chartBitmap, null, chartRect, null); return y + chartHeight + 10
    }

    private fun drawMultiCurveCbrChart(canvas: Canvas, startY: Float, specimens: List<CbrSpecimenWithPoints>, factorStr: String): Float {
        val chartHeight = 220f; val chartWidth = CONTENT_WIDTH - 80f; val chartLeft = MARGIN + 55f; val chartTop = startY + 25f; val chartBottom = chartTop + chartHeight; val chartRight = chartLeft + chartWidth; val factor = factorStr.toDoubleOrNull() ?: 1.0
        paintTitle.textAlign = Paint.Align.CENTER; canvas.drawText("LOAD-PENETRATION CURVES (ALL SPECIMENS)", PAGE_WIDTH / 2f, startY + 12f, paintTitle.apply { textSize = 11f })
        canvas.drawRect(chartLeft, chartTop, chartRight, chartBottom, paintLine)
        var maxLoad = 0.0; specimens.forEach { s -> s.points.forEach { p -> maxLoad = max(maxLoad, p.dialReading * factor) } }
        if (maxLoad == 0.0) maxLoad = 20.0
        val yMax = ((maxLoad / 5).toInt() + 1) * 5.0
        for (i in 0..10) {
            val y = chartBottom - (i.toFloat() / 10 * chartHeight)
            canvas.drawLine(chartLeft, y, chartRight, y, paintGrid)
            canvas.drawText(String.format(Locale.US, "%.0f", i.toFloat() / 10 * yMax), chartLeft - 5f, y + 3f, paintTextNormal.apply { textAlign = Paint.Align.RIGHT; textSize = 7f })
        }
        val xMax = 12.7
        for (i in 0..12) {
            val x = chartLeft + (i.toFloat() / 12.7f * chartWidth)
            canvas.drawLine(x, chartTop, x, chartBottom, paintGrid); canvas.drawText(i.toString(), x, chartBottom + 12f, paintTextNormal.apply { textAlign = Paint.Align.CENTER })
        }
        canvas.drawText("Penetration (mm)", chartLeft + chartWidth / 2, chartBottom + 28f, paintTextBold)
        canvas.withRotation(-90f, chartLeft - 35f, chartTop + chartHeight / 2) { canvas.drawText("Load (kN)", chartLeft - 35f, chartTop + chartHeight / 2, paintTextBold) }
        specimens.forEachIndexed { index, spec ->
            val curvePaint = Paint().apply { color = curveColors[index % curveColors.size]; strokeWidth = 1.8f; style = Paint.Style.STROKE; isAntiAlias = true }
            val path = Path(); var first = true
            spec.points.sortedBy { it.penetration }.forEach { p ->
                val x = chartLeft + (p.penetration / xMax * chartWidth).toFloat(); val y = chartBottom - (p.dialReading * factor / yMax * chartHeight).toFloat()
                if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                canvas.drawCircle(x, y, 2f, Paint().apply { color = curvePaint.color; style = Paint.Style.FILL })
            }
            canvas.drawPath(path, curvePaint)
            val legendY = chartTop + 15 + (index * 12); canvas.drawLine(chartRight - 80, legendY, chartRight - 60, legendY, curvePaint)
            canvas.drawText("${spec.specimen.blowCount} Blows", chartRight - 55, legendY + 3, paintTextNormal.apply { textAlign = Paint.Align.LEFT; textSize = 7f })
        }
        return chartBottom + 45f
    }

    private fun drawDensityVsCbrChart(canvas: Canvas, startY: Float, details: DesignCbrTestWithDetails): Float {
        val chartHeight = 220f; val chartWidth = CONTENT_WIDTH - 80f; val chartLeft = MARGIN + 55f; val chartTop = startY + 25f; val chartBottom = chartTop + chartHeight; val chartRight = chartLeft + chartWidth
        paintTitle.textAlign = Paint.Align.CENTER; canvas.drawText("DRY DENSITY vs. CBR (DESIGN CURVE)", PAGE_WIDTH / 2f, startY + 12f, paintTitle.apply { textSize = 11f })
        canvas.drawRect(chartLeft, chartTop, chartRight, chartBottom, paintLine)
        
        val specimens = details.specimens
        if (specimens.isEmpty()) return chartBottom + 20f
        
        var minDens = specimens.minOf { it.specimen.achievedDryDensity }; var maxDens = specimens.maxOf { it.specimen.achievedDryDensity }
        details.designTest.targetDryDensity?.let { minDens = min(minDens, it); maxDens = max(maxDens, it) }
        
        val densRange = (maxDens - minDens).coerceAtLeast(0.2)
        val densMin = (minDens - 0.05); val densMax = (maxDens + 0.05)
        
        var minCbr = specimens.minOf { it.specimen.result.finalCbrValue }; var maxCbr = specimens.maxOf { it.specimen.result.finalCbrValue }
        details.designTest.designCbrValue?.let { minCbr = min(minCbr, it); maxCbr = max(maxCbr, it) }
        val cbrMax = ((maxCbr / 5).toInt() + 1) * 5.0
        
        // Grid Y (CBR)
        for (i in 0..10) {
            val y = chartBottom - (i.toFloat() / 10 * chartHeight)
            canvas.drawLine(chartLeft, y, chartRight, y, paintGrid)
            canvas.drawText(String.format(Locale.US, "%.0f", i.toFloat() / 10 * cbrMax), chartLeft - 5f, y + 3f, paintTextNormal.apply { textAlign = Paint.Align.RIGHT; textSize = 7f })
        }
        // Grid X (Density)
        for (i in 0..5) {
            val d = densMin + (i.toFloat() / 5 * (densMax - densMin))
            val x = chartLeft + (i.toFloat() / 5 * chartWidth)
            canvas.drawLine(x, chartTop, x, chartBottom, paintGrid)
            canvas.drawText(String.format(Locale.US, "%.2f", d), x, chartBottom + 12f, paintTextNormal.apply { textAlign = Paint.Align.CENTER; textSize = 7f })
        }
        
        canvas.drawText("Dry Density (g/cm³)", chartLeft + chartWidth/2, chartBottom + 28f, paintTextBold)
        canvas.withRotation(-90f, chartLeft - 35f, chartTop + chartHeight / 2) { canvas.drawText("CBR (%)", chartLeft - 35f, chartTop + chartHeight / 2, paintTextBold) }
        
        // Curve
        val sortedPoints = specimens.map { it.specimen.achievedDryDensity to it.specimen.result.finalCbrValue }.sortedBy { it.first }
        val path = Path(); var first = true
        val curvePaint = Paint().apply { color = Color.BLUE; strokeWidth = 2f; style = Paint.Style.STROKE; isAntiAlias = true }
        sortedPoints.forEach { p ->
            val x = chartLeft + ((p.first - densMin) / (densMax - densMin) * chartWidth).toFloat()
            val y = chartBottom - (p.second / cbrMax * chartHeight).toFloat()
            if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
            canvas.drawCircle(x, y, 3f, Paint().apply { color = Color.RED; style = Paint.Style.FILL })
        }
        canvas.drawPath(path, curvePaint)
        
        // Target Lines
        val targetD = details.designTest.targetDryDensity ?: 0.0
        val targetC = details.designTest.designCbrValue ?: 0.0
        if (targetD > 0 && targetC > 0) {
            val tx = chartLeft + ((targetD - densMin) / (densMax - densMin) * chartWidth).toFloat()
            val ty = chartBottom - (targetC / cbrMax * chartHeight).toFloat()
            val dashPaint = Paint().apply { color = Color.MAGENTA; strokeWidth = 1f; style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f) }
            canvas.drawLine(tx, chartBottom, tx, ty, dashPaint); canvas.drawLine(chartLeft, ty, tx, ty, dashPaint)
            canvas.drawCircle(tx, ty, 4f, Paint().apply { color = Color.MAGENTA; style = Paint.Style.FILL })
            canvas.drawText("Target: ${details.designTest.targetCompactionPercent}%", tx + 5, ty - 5, paintTextNormal.apply { color = Color.MAGENTA; textSize = 7f; textAlign = Paint.Align.LEFT })
        }

        return chartBottom + 45f
    }

    private fun drawApprovalSection(canvas: Canvas, y: Float, isApproved: Boolean, approvedBy: String?, date: Long?, testInfo: TestInfo) {
        val sigLineY = y + 40f; val sigLabelY = sigLineY + 12f; val sigNameY = sigLineY - 5f; val sectionWidth = CONTENT_WIDTH / 3
        canvas.drawLine(MARGIN, sigLineY, MARGIN + sectionWidth - 20, sigLineY, paintLine)
        canvas.drawText("TESTED BY", MARGIN + (sectionWidth - 20) / 2, sigLabelY, paintTextBold.apply { textAlign = Paint.Align.CENTER })
        if (testInfo.testedBy.isNotEmpty()) canvas.drawText(testInfo.testedBy, MARGIN + (sectionWidth - 20) / 2, sigNameY, paintTextNormal.apply { textAlign = Paint.Align.CENTER })
        canvas.drawLine(MARGIN + sectionWidth, sigLineY, MARGIN + 2 * sectionWidth - 20, sigLineY, paintLine)
        canvas.drawText("CHECKED BY", MARGIN + sectionWidth + (sectionWidth - 20) / 2, sigLabelY, paintTextBold)
        if (testInfo.checkedBy.isNotEmpty()) canvas.drawText(testInfo.checkedBy, MARGIN + sectionWidth + (sectionWidth - 20) / 2, sigNameY, paintTextNormal)
        canvas.drawLine(MARGIN + 2 * sectionWidth, sigLineY, MARGIN + 3 * sectionWidth, sigLineY, paintLine)
        canvas.drawText("APPROVED BY", MARGIN + 2 * sectionWidth + sectionWidth / 2, sigLabelY, paintTextBold)
        if (isApproved && approvedBy != null) {
             canvas.drawText(approvedBy, MARGIN + 2 * sectionWidth + sectionWidth / 2, sigNameY, paintTextNormal)
             canvas.drawText("Date: ${SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date(date ?: 0))}", MARGIN + 2 * sectionWidth + sectionWidth / 2, sigLabelY + 15f, paintTextNormal.apply { textSize = 7f })
        }
        canvas.drawText("Generated by SoilLab Pro - Standards Compliant", MARGIN, PAGE_HEIGHT - 25f, Paint(paintTextNormal).apply { textSize = 7f; color = Color.GRAY; textAlign = Paint.Align.LEFT })
    }

    private fun savePdfToFile(context: Context, document: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "reports"); if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName); FileOutputStream(file).use { document.writeTo(it) }; return file
    }
}
