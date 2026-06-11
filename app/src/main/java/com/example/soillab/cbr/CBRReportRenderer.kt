package com.example.soillab.cbr

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.soillab.R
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
    private val paintHeaderBg = Paint().apply { color = "#8D6E63".toColorInt(); style = Paint.Style.FILL } // Branded Brown
    private val paintAccent = Paint().apply { color = "#8D6E63".toColorInt(); style = Paint.Style.FILL }

    private fun isRtl(context: Context): Boolean = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
    
    private fun getAppLogo(context: Context): Bitmap? {
        return ResourcesCompat.getDrawable(context.resources, R.drawable.a3, null)?.toBitmap(80, 80)
    }

    fun renderToPdf(
        context: Context,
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

        var yPos = drawHeader(context, canvas, 30f, project, borehole, test.testInfo, context.getString(R.string.rep_cbr_title))
        yPos = drawTestParameters(context, canvas, yPos, test)
        yPos = drawResultsSummary(context, canvas, yPos, testDetails.result)
        
        yPos = drawDataTable(context, canvas, yPos, testDetails.points, test, context.getString(R.string.rep_data_calculations))
        
        chartBitmap?.let {
             if (yPos + 300 > PAGE_HEIGHT - FOOTER_HEIGHT - 100f) { // Check if chart fits
                drawFooter(context, canvas, 1, 2, test.testInfo)
                document.finishPage(page)
                val newPage = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
                yPos = drawHeader(context, newPage.canvas, 30f, project, borehole, test.testInfo, context.getString(R.string.rep_cbr_chart_title))
                drawChart(newPage.canvas, yPos, it)
                drawFooter(context, newPage.canvas, 2, 2, test.testInfo)
                document.finishPage(newPage)
             } else {
                drawChart(canvas, yPos + 15f, it)
                drawFooter(context, canvas, 1, 1, test.testInfo)
                document.finishPage(page)
             }
        } ?: run {
            drawFooter(context, canvas, 1, 1, test.testInfo)
            document.finishPage(page)
        }
        
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    }

    fun renderDesignToPdf(
        context: Context,
        testDetails: DesignCbrTestWithDetails,
        project: Project,
        borehole: Borehole,
        densityCbrChart: Bitmap?,
        multiCurveChart: Bitmap?,
        factor: String,
        file: File
    ) {
        val document = PdfDocument()
        val test = testDetails.designTest

        // --- Page 1: Summary & Main Curves ---
        val page1 = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        val canvas1 = page1.canvas
        var yPos = drawHeader(context, canvas1, 30f, project, borehole, test.testInfo, context.getString(R.string.rep_design_cbr_summary))

        yPos = drawDesignParameters(context, canvas1, yPos, test, factor)
        
        multiCurveChart?.let {
            yPos = drawChart(canvas1, yPos + 10f, it, context.getString(R.string.rep_combined_curves))
        }

        yPos = drawDesignSummaryTable(context, canvas1, yPos + 10f, testDetails.specimens)
        yPos = drawDesignResultBox(context, canvas1, yPos + 10f, test)

        densityCbrChart?.let {
            yPos = drawChart(canvas1, yPos + 10f, it, context.getString(R.string.rep_density_cbr_rel))
        }
        
        drawFooter(context, canvas1, 1, 2, test.testInfo)
        document.finishPage(page1)

        // --- Page 2: Detailed Data ---
        val page2 = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
        val canvas2 = page2.canvas
        yPos = drawHeader(context, canvas2, 30f, project, borehole, test.testInfo, context.getString(R.string.rep_data_calculations))
        
        val sortedSpecimens = testDetails.specimens.sortedBy { it.specimen.blowCount }
        sortedSpecimens.forEach { specimenWithPoints ->
            val specimenTitle = "${specimenWithPoints.specimen.blowCount} ${context.getString(R.string.blows)}"
            yPos = drawDataTableForSpecimen(context, canvas2, yPos, specimenWithPoints, test.loadUnit, factor, specimenTitle)
        }

        drawFooter(context, canvas2, 2, 2, test.testInfo)
        document.finishPage(page2)

        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    }
    
    private fun drawHeader(context: Context, canvas: Canvas, y: Float, project: Project, borehole: Borehole, testInfo: TestInfo, title: String): Float {
        val isRtl = isRtl(context)
        var currentY = y
        
        // 1. Top Accent Bar
        canvas.drawRect(20f, 20f, PAGE_WIDTH - 20f, 35f, paintAccent)
        currentY += 15f

        // 2. Branding (Logo removed per professional request)
        val orgName = context.getString(R.string.app_name)
        val orgPaint = Paint(paintTextBold).apply { 
            textSize = 14f 
            color = Color.BLACK
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val orgX = if (isRtl) PAGE_WIDTH - MARGIN - 20f else MARGIN + 20f
        canvas.drawText(orgName.uppercase(), orgX, currentY + 25, orgPaint)
        
        val subOrgPaint = Paint(paintTextNormal).apply { 
            textSize = 8.5f 
            color = Color.DKGRAY
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(context.getString(R.string.rep_label_eng_professional), orgX, currentY + 38, subOrgPaint)

        // 3. Document Title (Centered)
        canvas.drawText(context.getString(R.string.app_name).uppercase() + " LABORATORY", PAGE_WIDTH / 2f, currentY + 65, paintTitle)
        val subTitlePaint = Paint(paintTitle).apply { textSize = 13f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); color = Color.parseColor("#5D4037") }
        canvas.drawText(title.uppercase(), PAGE_WIDTH / 2f, currentY + 85, subTitlePaint)
        
        currentY += 95
        
        val tableTopY = currentY
        val rowHeight = 22f
        val tableBottomY = tableTopY + (4 * rowHeight)
        val col2X = MARGIN + CONTENT_WIDTH * 0.5f
        
        val paintTableBg = Paint().apply { color = Color.parseColor("#F5F5F5"); style = Paint.Style.FILL }
        canvas.drawRect(MARGIN, tableTopY, PAGE_WIDTH - MARGIN, tableBottomY, paintTableBg)

        // Draw Table Grid
        for (i in 0..4) {
            canvas.drawLine(MARGIN, tableTopY + i * rowHeight, PAGE_WIDTH - MARGIN, tableTopY + i * rowHeight, paintLine)
        }
        canvas.drawLine(MARGIN, tableTopY, MARGIN, tableBottomY, paintLine)
        canvas.drawLine(col2X, tableTopY, col2X, tableBottomY, paintLine)
        canvas.drawLine(PAGE_WIDTH - MARGIN, tableTopY, PAGE_WIDTH - MARGIN, tableBottomY, paintLine)

        val padding = 8f
        val finalProjectName = project.projectName
        val finalClientName = project.clientName ?: "-"
        val finalLocation = project.location ?: "-"
        val finalBoreholeNo = borehole.boreholeName

        if (isRtl) {
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_project_name), finalProjectName, col2X - padding, tableTopY)
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_sample_no), testInfo.sampleNo, PAGE_WIDTH - MARGIN - padding, tableTopY)
            
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_client), finalClientName, col2X - padding, tableTopY + rowHeight)
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_location_bh), "$finalLocation / $finalBoreholeNo", PAGE_WIDTH - MARGIN - padding, tableTopY + rowHeight)
            
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_sample_depth), testInfo.depth, col2X - padding, tableTopY + 2 * rowHeight)
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_test_date), testInfo.testDate, PAGE_WIDTH - MARGIN - padding, tableTopY + 2 * rowHeight)
            
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_tested_by), testInfo.testedBy, col2X - padding, tableTopY + 3 * rowHeight)
            drawLabelValueRtl(canvas, context.getString(R.string.rep_label_checked_by), testInfo.checkedBy, PAGE_WIDTH - MARGIN - padding, tableTopY + 3 * rowHeight)
        } else {
            drawLabelValue(canvas, context.getString(R.string.rep_label_project_name), finalProjectName, MARGIN + padding, tableTopY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_no), testInfo.sampleNo, col2X + padding, tableTopY)
            
            drawLabelValue(canvas, context.getString(R.string.rep_label_client), finalClientName, MARGIN + padding, tableTopY + rowHeight)
            drawLabelValue(canvas, context.getString(R.string.rep_label_location_bh), "$finalLocation / $finalBoreholeNo", col2X + padding, tableTopY + rowHeight)
            
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_depth), testInfo.depth, MARGIN + padding, tableTopY + 2 * rowHeight)
            drawLabelValue(canvas, context.getString(R.string.rep_label_test_date), testInfo.testDate, col2X + padding, tableTopY + 2 * rowHeight)
            
            drawLabelValue(canvas, context.getString(R.string.rep_label_tested_by), testInfo.testedBy, MARGIN + padding, tableTopY + 3 * rowHeight)
            drawLabelValue(canvas, context.getString(R.string.rep_label_checked_by), testInfo.checkedBy, col2X + padding, tableTopY + 3 * rowHeight)
        }

        return tableBottomY + 15f
    }

    private fun drawLabelValueRtl(c: Canvas, label: String, value: String, x: Float, y: Float) {
        c.drawText(label, x, y + 9f, Paint(paintTextBold).apply { textSize = 7.5f; color = Color.DKGRAY; textAlign = Paint.Align.RIGHT })
        c.drawText(value, x, y + 19f, paintTextNormal.apply { textAlign = Paint.Align.RIGHT })
    }
    
    private fun drawFooter(context: Context, canvas: Canvas, pageNum: Int, totalPages: Int, testInfo: TestInfo) {
        val footerTopY = PAGE_HEIGHT - FOOTER_HEIGHT - 30f
        
        val separatorPaint = Paint().apply { 
            color = Color.LTGRAY 
            strokeWidth = 1f 
            style = Paint.Style.STROKE 
        }
        canvas.drawLine(MARGIN, footerTopY, PAGE_WIDTH - MARGIN, footerTopY, separatorPaint)

        val sectionWidth = CONTENT_WIDTH / 3
        val sigCenterY = footerTopY + 35f
        
        val paintRole = Paint().apply {
            color = Color.DKGRAY
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        
        val paintName = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val paintSigLine = Paint().apply {
            color = Color.BLACK
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }

        val paintDate = Paint().apply {
            color = Color.GRAY
            textSize = 8f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        fun drawSigBlock(xCenter: Float, roleResId: Int, name: String) {
            canvas.drawText(context.getString(roleResId), xCenter, sigCenterY - 25f, paintRole)
            if (name.isNotEmpty()) {
                canvas.drawText(name, xCenter, sigCenterY - 5f, paintName)
            }
            val lineY = sigCenterY + 5f
            canvas.drawLine(xCenter - 50f, lineY, xCenter + 50f, lineY, paintSigLine)
            canvas.drawText("${context.getString(R.string.rep_label_date_sig)}:  ___ / ___ / ______", xCenter, lineY + 15f, paintDate)
        }

        val x1 = MARGIN + (sectionWidth / 2)
        drawSigBlock(x1, R.string.rep_label_tested_by, testInfo.testedBy)

        val x2 = MARGIN + sectionWidth + (sectionWidth / 2)
        drawSigBlock(x2, R.string.rep_label_checked_by, testInfo.checkedBy)

        val x3 = MARGIN + (sectionWidth * 2) + (sectionWidth / 2)
        drawSigBlock(x3, R.string.rep_label_approved_by, "")

        val bottomY = PAGE_HEIGHT - 20f
        val paintBottom = Paint().apply {
            color = Color.GRAY
            textSize = 8f
            isAntiAlias = true
        }
        
        paintBottom.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_label_generated_by), MARGIN, bottomY, paintBottom)
        
        paintBottom.textAlign = Paint.Align.RIGHT
        canvas.drawText(context.getString(R.string.rep_label_page_format, pageNum, totalPages), PAGE_WIDTH - MARGIN, bottomY, paintBottom)
    }
    
    private fun drawLabelValue(canvas: Canvas, label: String, value: String, x: Float, y: Float) {
        canvas.drawText(label, x, y + 7f, Paint(paintTextBold).apply { textSize = 7f; color = Color.DKGRAY })
        canvas.drawText(value, x, y + 16f, paintTextNormal)
    }

    private fun drawTestParameters(context: Context, canvas: Canvas, y: Float, test: CbrTest): Float {
        val params = mutableListOf(
            context.getString(R.string.test_method) to (test.testInfo.testStandard ?: "N/A"),
            context.getString(R.string.rep_load_unit) to test.loadUnit
        )
        if (test.loadUnit == LoadUnit.DIAL.name) {
            params.add(context.getString(R.string.rep_proving_ring_factor) to test.provingRingFactor)
        }
        params.add(context.getString(R.string.rep_soaking_time_days) to test.soakingTime)
        params.add(context.getString(R.string.rep_surcharge_kg) to test.surchargeWeight)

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
    
    private fun drawResultsSummary(context: Context, canvas: Canvas, y: Float, result: CbrResult?): Float {
        result ?: return y
        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 55)
        canvas.drawRect(boxRect, "#E3F2FD".toColorInt().let { Paint().apply { color = it; style = Paint.Style.FILL } })
        canvas.drawRect(boxRect, paintLine)
        
        val textY1 = y + 18
        val resultText = "${context.getString(R.string.rep_cbr_at_2_5)}: ${String.format(Locale.US, "%.1f", result.cbrAt2_5)}%   |   ${context.getString(R.string.rep_cbr_at_5_0)}: ${String.format(Locale.US, "%.1f", result.cbrAt5_0)}%"
        canvas.drawText(resultText, MARGIN + 15, textY1, paintTextNormal.apply { textAlign = Paint.Align.LEFT })
        
        val finalPaint = Paint(paintTitle).apply { textSize = 14f; color = "#1565C0".toColorInt(); textAlign = Paint.Align.RIGHT }
        canvas.drawText("${context.getString(R.string.rep_final_cbr)}: ${String.format(Locale.US, "%.1f", result.finalCbrValue)}%", PAGE_WIDTH - MARGIN - 15, textY1, finalPaint)

        if (result.isCorrectionApplied) {
            val notePaint = Paint(paintTextNormal).apply { textSize = 7f; color = Color.DKGRAY; textAlign = Paint.Align.LEFT}
            canvas.drawText(context.getString(R.string.rep_cbr_correction_note), MARGIN + 15, y + 45, notePaint)
        }
        
        return y + 70
    }
    
    private fun drawDataTable(context: Context, canvas: Canvas, y: Float, points: List<CbrDataPointEntity>, test: CbrTest, title: String): Float {
        var currentY = y
        val isRtl = isRtl(context)
        val titleX = if (isRtl) PAGE_WIDTH - MARGIN else MARGIN
        canvas.drawText(title, titleX, currentY, paintTextBold.apply { textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT })
        currentY += 15f
        
        val factor = test.provingRingFactor.toDoubleOrNull() ?: 1.0
        val loadUnit = try { LoadUnit.valueOf(test.loadUnit) } catch (e: Exception) { LoadUnit.DIAL }

        val tableWidth = CONTENT_WIDTH
        val colX = FloatArray(5).apply{ this[0] = MARGIN; for(i in 0..3) this[i+1] = this[i] + tableWidth * 0.25f }
        val headers = listOf(
            context.getString(R.string.rep_pen_mm), 
            context.getString(R.string.load_unit_dial), 
            context.getString(R.string.rep_load_kn), 
            context.getString(R.string.rep_pressure_mpa)
        )
        
        val rtlHeaders = if (isRtl) headers.reversed() else headers

        val headerY = currentY
        val paintHeaderFull = Paint(paintHeaderBg).apply { color = Color.parseColor("#8D6E63") }
        canvas.drawRect(RectF(MARGIN, headerY, MARGIN + tableWidth, headerY + 22), paintHeaderFull)
        
        paintTextBold.color = Color.WHITE
        rtlHeaders.forEachIndexed { i, header -> drawCellText(canvas, header, colX[i], colX[i+1], headerY + 2, paintTextBold) }
        paintTextBold.color = Color.BLACK

        currentY += 22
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

            val rowData = listOf(
                "%.2f".format(point.penetration),
                "%.2f".format(point.dialReading),
                "%.3f".format(loadInKN),
                "%.3f".format(pressureMPa)
            )
            
            val rtlRowData = if (isRtl) rowData.reversed() else rowData

            for (i in rtlRowData.indices) {
                drawCellText(canvas, rtlRowData[i], colX[i], colX[i+1], currentY)
                if (i > 0) canvas.drawLine(colX[i], currentY, colX[i], currentY + 20, paintLine)
            }
            
            currentY += 20
        }
        canvas.drawRect(RectF(MARGIN, headerY, MARGIN + tableWidth, currentY), paintLine)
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
    
    private fun drawDesignParameters(context: Context, canvas: Canvas, y: Float, test: DesignCbrTest, factor: String): Float {
        val params = listOf(
            context.getString(R.string.rep_target_compaction_pct) to "${test.targetCompactionPercent}%",
            context.getString(R.string.rep_proctor_mdd_gcm3) to test.proctorMDD.toString(),
            context.getString(R.string.rep_load_unit) to test.loadUnit,
            context.getString(R.string.rep_proving_ring_factor) to factor
        )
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
    private fun drawDesignSummaryTable(context: Context, canvas: Canvas, y: Float, specimens: List<CbrSpecimenWithPoints>): Float {
        var currentY = y
        val isRtl = isRtl(context)
        val titleX = if (isRtl) PAGE_WIDTH - MARGIN else MARGIN
        canvas.drawText(context.getString(R.string.rep_analysis_summary), titleX, currentY, paintTextBold.apply { textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT })
        currentY += 15f

        val tableWidth = CONTENT_WIDTH
        val colWidths = floatArrayOf(0.15f, 0.2f, 0.2f, 0.2f, 0.25f)
        val colX = FloatArray(6).apply { this[0] = MARGIN; for (i in 0..4) this[i + 1] = this[i] + tableWidth * colWidths[i] }
        
        val headers = listOf(
            context.getString(R.string.blows),
            context.getString(R.string.rep_moisture_pct),
            context.getString(R.string.rep_dry_density_unit),
            "CBR@2.5mm",
            context.getString(R.string.rep_final_cbr)
        )
        
        val rtlHeaders = if (isRtl) headers.reversed() else headers
        
        val headerRect = RectF(MARGIN, currentY, MARGIN + tableWidth, currentY + 22)
        val paintHeaderFull = Paint(paintHeaderBg).apply { color = Color.parseColor("#8D6E63") }
        canvas.drawRect(headerRect, paintHeaderFull)
        
        paintTextBold.color = Color.WHITE
        rtlHeaders.forEachIndexed { i, header -> drawCellText(canvas, header, colX[i], colX[i + 1], currentY + 3, paintTextBold) }
        paintTextBold.color = Color.BLACK
        
        currentY += 22
        specimens.forEachIndexed { index, item ->
            val rowRect = RectF(MARGIN, currentY, MARGIN + tableWidth, currentY + 20)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            
            val rowData = listOf(
                item.specimen.blowCount.toString(),
                String.format(Locale.US, "%.1f", item.specimen.moistureContent),
                String.format(Locale.US, "%.3f", item.specimen.achievedDryDensity),
                String.format(Locale.US, "%.1f%%", item.specimen.result.cbrAt2_5),
                String.format(Locale.US, "%.1f%%", item.specimen.result.finalCbrValue)
            )
            
            val rtlRowData = if (isRtl) rowData.reversed() else rowData
            for (i in rtlRowData.indices) {
                drawCellText(canvas, rtlRowData[i], colX[i], colX[i+1], currentY)
                if (i > 0) canvas.drawLine(colX[i], currentY, colX[i], currentY + 20, paintLine)
            }
            currentY += 20
        }
        canvas.drawRect(RectF(MARGIN, currentY - (specimens.size * 20) - 22, MARGIN + tableWidth, currentY), paintLine)
        
        return currentY + 15f
    }

    private fun drawDesignResultBox(context: Context, canvas: Canvas, y: Float, test: DesignCbrTest): Float {
        val isRtl = isRtl(context)
        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 60)
        canvas.drawRect(boxRect, Color.parseColor("#E3F2FD").let { Paint().apply { color = it; style = Paint.Style.FILL } })
        canvas.drawRect(boxRect, paintLine)

        val textY = y + 25f
        val label = context.getString(R.string.rep_final_cbr)
        val value = String.format(Locale.US, "%.1f%%", test.designCbrValue ?: 0.0)
        
        val paintValue = Paint(paintTitle).apply { textSize = 18f; color = Color.parseColor("#1565C0"); textAlign = if (isRtl) Paint.Align.LEFT else Paint.Align.RIGHT }
        val paintLabel = Paint(paintTextBold).apply { textSize = 12f; textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT }
        
        val labelX = if (isRtl) PAGE_WIDTH - MARGIN - 15f else MARGIN + 15f
        val valueX = if (isRtl) MARGIN + 15f else PAGE_WIDTH - MARGIN - 15f
        
        canvas.drawText(label, labelX, textY + 15f, paintLabel)
        canvas.drawText(value, valueX, textY + 15f, paintValue)
        
        return y + 75f
    }

    private fun drawDataTableForSpecimen(context: Context, canvas: Canvas, y: Float, specimenWithPoints: CbrSpecimenWithPoints, loadUnitName: String, prFactor: String, title: String): Float {
        var currentY = y
        val isRtl = isRtl(context)
        val titleX = if (isRtl) PAGE_WIDTH - MARGIN else MARGIN
        canvas.drawText(title.uppercase(), titleX, currentY, paintTextBold.apply { textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT })
        currentY += 15f
        
        val factor = prFactor.toDoubleOrNull() ?: 1.0
        val loadUnit = try { LoadUnit.valueOf(loadUnitName) } catch (e: Exception) { LoadUnit.DIAL }

        val tableWidth = CONTENT_WIDTH
        val colX = FloatArray(5).apply{ this[0] = MARGIN; for(i in 0..3) this[i+1] = this[i] + tableWidth * 0.25f }
        val headers = listOf(context.getString(R.string.rep_pen_mm), loadUnit.name, context.getString(R.string.rep_load_kn), context.getString(R.string.rep_pressure_mpa))
        val rtlHeaders = if (isRtl) headers.reversed() else headers

        val headerY = currentY
        val paintHeaderFull = Paint(paintHeaderBg).apply { color = Color.parseColor("#8D6E63") }
        canvas.drawRect(RectF(MARGIN, headerY, MARGIN + tableWidth, headerY + 20), paintHeaderFull)
        
        paintTextBold.color = Color.WHITE
        rtlHeaders.forEachIndexed { i, header -> drawCellText(canvas, header, colX[i], colX[i+1], headerY + 2, paintTextBold) }
        paintTextBold.color = Color.BLACK
        
        currentY += 20
        specimenWithPoints.points.forEachIndexed { index, point ->
            val rowRect = RectF(MARGIN, currentY, MARGIN + tableWidth, currentY + 18)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            val loadInKN = when (loadUnit) {
                LoadUnit.DIAL -> point.dialReading * factor
                LoadUnit.KG -> point.dialReading * 9.80665 / 1000.0
                LoadUnit.N -> point.dialReading / 1000.0
                LoadUnit.LB -> point.dialReading * 4.44822 / 1000.0
                LoadUnit.KN -> point.dialReading
            }
            val pressureMPa = (loadInKN * 1000) / 1963.5

            val rowData = listOf(
                "%.2f".format(point.penetration),
                "%.2f".format(point.dialReading),
                "%.3f".format(loadInKN),
                "%.3f".format(pressureMPa)
            )
            val rtlRowData = if (isRtl) rowData.reversed() else rowData
            for (i in rtlRowData.indices) {
                drawCellText(canvas, rtlRowData[i], colX[i], colX[i+1], currentY)
                if (i > 0) canvas.drawLine(colX[i], currentY, colX[i], currentY + 18, paintLine)
            }
            currentY += 18
        }
        canvas.drawRect(RectF(MARGIN, headerY, MARGIN + tableWidth, currentY), paintLine)
        return currentY + 20f
    }
}
