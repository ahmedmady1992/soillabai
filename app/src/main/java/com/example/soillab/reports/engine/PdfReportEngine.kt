package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.dcp.DcpResult
import com.example.soillab.hydrometer.HydrometerResult
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityTestType
import com.example.soillab.reports.engine.renderers.DcpReportRenderer
import com.example.soillab.reports.engine.renderers.HydrometerReportRenderer
import com.example.soillab.reports.engine.renderers.MaterialStrengthReportRenderer
import com.example.soillab.reports.engine.renderers.PermeabilityReportRenderer
import com.example.soillab.reports.engine.renderers.SieveReportRenderer
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveSpecification
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class PdfReportEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val PAGE_WIDTH = 595
    private val PAGE_HEIGHT = 842
    private val MARGIN_LEFT = 40f
    private val MARGIN_RIGHT = 40f
    private val MARGIN_TOP = 30f
    private val MARGIN_BOTTOM = 40f
    private val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_LEFT + MARGIN_RIGHT)
    private val HEADER_HEIGHT = 165f
    private val FOOTER_HEIGHT = 80f

    private val paintTitle = Paint().apply { color = Color.BLACK; textSize = 18f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER; isAntiAlias = true }
    private val paintHeaderLabel = Paint().apply { color = Color.DKGRAY; textSize = 8f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textAlign = Paint.Align.LEFT; isAntiAlias = true }
    private val paintHeaderValue = Paint().apply { color = Color.BLACK; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.LEFT; isAntiAlias = true }
    private val paintLine = Paint().apply { color = Color.DKGRAY; strokeWidth = 0.5f; style = Paint.Style.STROKE }
    private val paintBorder = Paint().apply { color = Color.BLACK; strokeWidth = 1.5f; style = Paint.Style.STROKE }
    private val paintFooterText = Paint().apply { color = Color.GRAY; textSize = 9f; textAlign = Paint.Align.LEFT; isAntiAlias = true }

    fun generateSieveReport(project: Project, borehole: Borehole, result: com.example.soillab.sieveanalysis.SieveCalculationResult, profile: OrganizationProfile, spec: SieveSpecification?, testInfo: TestInfo, file: File) {
        val document = PdfDocument()
        try {
            val wrapperReport = SieveAnalysisReport(boreholeId = borehole.id, testInfo = testInfo, result = result)
            val sieveRenderer = SieveReportRenderer()

            val pageInfo1 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Particle Size Distribution Test", 1, 2)
            sieveRenderer.renderPageOne(page1.canvas, MARGIN_TOP + HEADER_HEIGHT, CONTENT_WIDTH, wrapperReport)
            document.finishPage(page1)

            val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageInfrastructure(page2.canvas, project, borehole, testInfo, "Particle Size Distribution Test", 2, 2)
            sieveRenderer.renderPageTwo(page2.canvas, MARGIN_TOP + HEADER_HEIGHT, CONTENT_WIDTH, wrapperReport)
            document.finishPage(page2)

            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateHydrometerReport(project: Project, borehole: Borehole, result: HydrometerResult, profile: OrganizationProfile, testInfo: TestInfo, file: File) {
        val document = PdfDocument()
        try {
            val renderer = HydrometerReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)

            drawPageInfrastructure(page.canvas, project, borehole, testInfo, "Hydrometer Analysis", 1, 1)
            renderer.render(page.canvas, MARGIN_TOP + HEADER_HEIGHT, CONTENT_WIDTH, result)

            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generatePermeabilityReport(project: Project, borehole: Borehole, testInfo: TestInfo, testType: PermeabilityTestType, data: PermeabilityData, result: Double, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = PermeabilityReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)

            drawPageInfrastructure(page.canvas, project, borehole, testInfo, "Coefficient of Permeability Test", 1, 1)
            renderer.render(page.canvas, MARGIN_TOP + HEADER_HEIGHT, CONTENT_WIDTH, testType, data, result)

            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateDcpReport(project: Project, borehole: Borehole, testInfo: TestInfo, readings: List<DcpReadingPoint>, result: DcpResult, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = DcpReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)

            drawPageInfrastructure(page.canvas, project, borehole, testInfo, "Dynamic Cone Penetrometer (DCP) Test", 1, 1)
            renderer.render(page.canvas, MARGIN_TOP + HEADER_HEIGHT, CONTENT_WIDTH, readings, result)

            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }
    
    fun generateMaterialStrengthReport(project: Project, borehole: Borehole, testInfo: TestInfo, testType: StrengthTestType, data: MaterialStrengthData, result: Double, unit: String, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = MaterialStrengthReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            
            val title = if(testType == StrengthTestType.UCS) "Unconfined Compressive Strength" else "Indirect Tensile Strength"
            drawPageInfrastructure(page.canvas, project, borehole, testInfo, title, 1, 1)
            renderer.render(page.canvas, MARGIN_TOP + HEADER_HEIGHT, CONTENT_WIDTH, testType, data, result, unit)
            
            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    private fun drawPageInfrastructure(canvas: Canvas, project: Project, borehole: Borehole, testInfo: TestInfo, title: String, pageNum: Int, totalPages: Int) {
        drawPageBorder(canvas)
        drawHeader(canvas, project, borehole, testInfo, title)
        drawFooter(canvas, pageNum, totalPages, testInfo)
    }

    private fun drawPageBorder(canvas: Canvas) {
        canvas.drawRect(20f, 20f, PAGE_WIDTH - 20f, PAGE_HEIGHT - 20f, paintBorder)
    }

    private fun drawHeader(canvas: Canvas, project: Project, borehole: Borehole, testInfo: TestInfo, title: String) {
        var currentY = MARGIN_TOP
        canvas.drawText("SOIL MASTER LABORATORY", PAGE_WIDTH / 2f, currentY + 15, paintTitle)
        val subTitlePaint = Paint(paintTitle).apply { textSize = 14f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        canvas.drawText(title.uppercase(), PAGE_WIDTH / 2f, currentY + 35, subTitlePaint)
        currentY += 45

        val tableStartX = MARGIN_LEFT
        val tableEndX = PAGE_WIDTH - MARGIN_RIGHT
        val tableTopY = currentY
        val rowHeight = 18f
        val numRows = 5
        val tableBottomY = tableTopY + (numRows * rowHeight)
        val col1X = tableStartX
        val col2X = tableStartX + CONTENT_WIDTH * 0.5f

        for (i in 0..numRows) {
            canvas.drawLine(tableStartX, tableTopY + i * rowHeight, tableEndX, tableTopY + i * rowHeight, paintLine)
        }
        canvas.drawLine(col1X, tableTopY, col1X, tableBottomY, paintLine)
        canvas.drawLine(col2X, tableTopY, col2X, tableBottomY, paintLine)
        canvas.drawLine(tableEndX, tableTopY, tableEndX, tableBottomY, paintLine)

        var rowY = tableTopY
        val padding = 5f
        drawLabelValue(canvas, "PROJECT NAME", project.name, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "SAMPLE NO", testInfo.sampleNo, col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "CLIENT", project.client, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "LOCATION / BH NO", "${project.location} / ${borehole.name}", col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "CONSULTANT", project.consultant, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "SAMPLE DEPTH", testInfo.depth, col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "CONTRACTOR", project.contractor, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "SAMPLE DESCRIPTION", testInfo.sampleDescription, col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "TEST DATE", testInfo.testDate, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "REPORT DATE", getCurrentDate(), col2X + padding, rowY + 13)
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String?, x: Float, y: Float) {
        c.drawText(label, x, y - 6, paintHeaderLabel)
        c.drawText(value ?: "-", x + 2, y + 5, paintHeaderValue)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, testInfo: TestInfo) {
        val footerTopY = PAGE_HEIGHT - MARGIN_BOTTOM - FOOTER_HEIGHT
        canvas.drawLine(MARGIN_LEFT, footerTopY, PAGE_WIDTH - MARGIN_RIGHT, footerTopY, paintLine)

        val colWidth = CONTENT_WIDTH / 3
        val sigY = footerTopY + 20f
        val lineY = sigY + 25f
        val roleY = lineY + 12f
        val sigPaint = Paint().apply { color = Color.BLACK; textSize = 10f; textAlign = Paint.Align.CENTER; isAntiAlias = true }

        val x1 = MARGIN_LEFT + (colWidth / 2)
        canvas.drawLine(x1 - 50, lineY, x1 + 50, lineY, paintLine)
        canvas.drawText(testInfo.testedBy.ifEmpty { "Technician" }, x1, lineY - 5, sigPaint)
        canvas.drawText("Tested By", x1, roleY, paintHeaderLabel)

        val x2 = MARGIN_LEFT + colWidth + (colWidth / 2)
        canvas.drawLine(x2 - 50, lineY, x2 + 50, lineY, paintLine)
        canvas.drawText(testInfo.checkedBy.ifEmpty { "Lab Manager" }, x2, lineY - 5, sigPaint)
        canvas.drawText("Checked By", x2, roleY, paintHeaderLabel)

        val x3 = MARGIN_LEFT + (colWidth * 2) + (colWidth / 2)
        canvas.drawLine(x3 - 50, lineY, x3 + 50, lineY, paintLine)
        canvas.drawText("QA/QC Engineer", x3, roleY, paintHeaderLabel)

        val bottomTextY = PAGE_HEIGHT - MARGIN_BOTTOM + 10f
        canvas.drawText("Page $pageNum of $totalPages", PAGE_WIDTH - MARGIN_RIGHT, bottomTextY, Paint(paintFooterText).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Generated by SoilMaster", MARGIN_LEFT, bottomTextY, paintFooterText)
    }

    private fun getCurrentDate(): String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
}