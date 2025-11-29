package com.example.soillab.reports.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.dcp.DcpResult
import com.example.soillab.hydrometer.HydrometerResult
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityTestType
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.reports.engine.renderers.DcpReportRenderer
import com.example.soillab.reports.engine.renderers.HydrometerReportRenderer
import com.example.soillab.reports.engine.renderers.MaterialStrengthReportRenderer
import com.example.soillab.reports.engine.renderers.PermeabilityReportRenderer
import com.example.soillab.reports.engine.renderers.ProctorReportRenderer
import com.example.soillab.reports.engine.renderers.SieveReportRenderer
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveSpecification
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

class PdfReportEngine @Inject constructor(
    // Removed @ApplicationContext private val context: Context
) {

    private val pageWidth = 595
    private val pageHeight = 842
    private val marginLeft = 40f
    private val marginRight = 40f
    private val marginTop = 30f
    private val marginBottom = 40f
    private val contentWidth = pageWidth - (marginLeft + marginRight)
    private val headerHeight = 165f
    private val footerHeight = 80f

    private val paintTitle = Paint().apply { color = Color.BLACK; textSize = 18f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER; isAntiAlias = true }
    private val paintHeaderLabel = Paint().apply { color = Color.DKGRAY; textSize = 8f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textAlign = Paint.Align.LEFT; isAntiAlias = true }
    private val paintHeaderValue = Paint().apply { color = Color.BLACK; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.LEFT; isAntiAlias = true }
    private val paintLine = Paint().apply { color = Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE }
    private val paintBorder = Paint().apply { color = Color.BLACK; strokeWidth = 1.5f; style = Paint.Style.STROKE }
    private val paintFooterText = Paint().apply { color = Color.GRAY; textSize = 9f; textAlign = Paint.Align.LEFT; isAntiAlias = true }

    fun generateProctorReport(project: Project, borehole: Borehole, report: ProctorReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val proctorRenderer = ProctorReportRenderer()
            val testInfo = report.parameters.testInfo

            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Compaction Test (Proctor)", 1, 1, profile)
            proctorRenderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)

            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }
    
    fun generateSieveReport(project: Project, borehole: Borehole, parameters: ClassificationParameters, sieves: List<Sieve>, result: com.example.soillab.sieveanalysis.SieveCalculationResult, profile: OrganizationProfile, testInfo: TestInfo, selectedSpec: SieveSpecification?, file: File) {
        val document = PdfDocument()
        try {
            val wrapperReport = SieveAnalysisReport(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = testInfo,
                parameters = parameters,
                sieves = sieves,
                result = result,
                selectedSpecId = selectedSpec?.id
            )
            val sieveRenderer = SieveReportRenderer()

            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Particle Size Distribution Test", 1, 2, profile)
            sieveRenderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, wrapperReport)
            document.finishPage(page1)

            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageInfrastructure(page2.canvas, project, borehole, testInfo, "Particle Size Distribution Test", 2, 2, profile)
            sieveRenderer.renderPageTwo(page2.canvas, marginTop + headerHeight, contentWidth, wrapperReport)
            document.finishPage(page2)

            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateHydrometerReport(project: Project, borehole: Borehole, result: HydrometerResult, profile: OrganizationProfile, testInfo: TestInfo, file: File) {
        val document = PdfDocument()
        try {
            val renderer = HydrometerReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)

            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Hydrometer Analysis", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, result)

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generatePermeabilityReport(project: Project, borehole: Borehole, testInfo: TestInfo, testType: PermeabilityTestType, data: PermeabilityData, result: Double, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = PermeabilityReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)

            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Coefficient of Permeability Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, testType, data, result)

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateDcpReport(project: Project, borehole: Borehole, testInfo: TestInfo, readings: List<DcpReadingPoint>, result: DcpResult, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = DcpReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)

            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Dynamic Cone Penetrometer (DCP) Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, readings, result)

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }
    
    fun generateMaterialStrengthReport(project: Project, borehole: Borehole, testInfo: TestInfo, testType: StrengthTestType, data: MaterialStrengthData, result: Double, unit: String, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = MaterialStrengthReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            
            val title = if(testType == StrengthTestType.UCS) "Unconfined Compressive Strength" else "Indirect Tensile Strength"
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, testType, data, result, unit)
            
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    private fun drawPageInfrastructure(canvas: Canvas, project: Project, borehole: Borehole, testInfo: TestInfo, title: String, pageNum: Int, totalPages: Int, profile: OrganizationProfile) {
        drawPageBorder(canvas)
        drawHeader(canvas, project, borehole, testInfo, title, profile)
        drawFooter(canvas, pageNum, totalPages, testInfo)
    }

    private fun drawPageBorder(canvas: Canvas) {
        canvas.drawRect(20f, 20f, pageWidth - 20f, pageHeight - 20f, paintBorder)
    }

    private fun drawHeader(canvas: Canvas, project: Project, borehole: Borehole, testInfo: TestInfo, title: String, profile: OrganizationProfile) {
        var currentY = marginTop
        canvas.drawText("SOIL MASTER LABORATORY", pageWidth / 2f, currentY + 15, paintTitle)
        val subTitlePaint = Paint(paintTitle).apply { textSize = 14f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        canvas.drawText(title.uppercase(), pageWidth / 2f, currentY + 35, subTitlePaint)
        currentY += 45

        val tableStartX = marginLeft
        val tableEndX = pageWidth - marginRight
        val tableTopY = currentY
        val rowHeight = 18f
        val numRows = 5
        val tableBottomY = tableTopY + (numRows * rowHeight)
        val col1X = tableStartX
        val col2X = tableStartX + contentWidth * 0.5f

        for (i in 0..numRows) {
            canvas.drawLine(tableStartX, tableTopY + i * rowHeight, tableEndX, tableTopY + i * rowHeight, paintLine)
        }
        canvas.drawLine(col1X, tableTopY, col1X, tableBottomY, paintLine)
        canvas.drawLine(col2X, tableTopY, col2X, tableBottomY, paintLine)
        canvas.drawLine(tableEndX, tableTopY, tableEndX, tableBottomY, paintLine)

        var rowY = tableTopY
        val padding = 5f
        drawLabelValue(canvas, "PROJECT NAME", project.projectName, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "SAMPLE NO", testInfo.sampleNo, col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "CLIENT", project.clientName, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "LOCATION / BH NO", "${project.location} / ${borehole.boreholeName}", col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "CONSULTANT", "N/A", col1X + padding, rowY + 13) // Replaced project.consultant
        drawLabelValue(canvas, "SAMPLE DEPTH", testInfo.depth, col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "CONTRACTOR", "N/A", col1X + padding, rowY + 13) // Replaced project.contractor
        drawLabelValue(canvas, "SAMPLE DESCRIPTION", testInfo.sampleDescription, col2X + padding, rowY + 13)
        rowY += rowHeight
        drawLabelValue(canvas, "TEST DATE", testInfo.testDate, col1X + padding, rowY + 13)
        drawLabelValue(canvas, "REPORT DATE", getCurrentDate(), col2X + padding, rowY + 13)

        // Drawing OrganizationProfile details
        canvas.drawText(profile.organizationName, col1X + padding, currentY - 55, Paint(paintHeaderValue).apply { textSize = 12f })
        canvas.drawText("Address: N/A", col1X + padding, currentY - 40, paintHeaderLabel) // Replaced profile.address
        canvas.drawText("Phone: N/A", col1X + padding, currentY - 30, paintHeaderLabel) // Replaced profile.phone
        canvas.drawText("Email: N/A", col1X + padding, currentY - 20, paintHeaderLabel) // Replaced profile.email
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String?, x: Float, y: Float) {
        c.drawText(label, x, y - 6, paintHeaderLabel)
        c.drawText(value ?: "-", x + 2, y + 5, paintHeaderValue)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, testInfo: TestInfo) {
        val footerTopY = pageHeight - marginBottom - footerHeight
        canvas.drawLine(marginLeft, footerTopY, pageWidth - marginRight, footerTopY, paintLine)

        val colWidth = contentWidth / 3
        val sigY = footerTopY + 20f
        val lineY = sigY + 25f
        val roleY = lineY + 12f
        val sigPaint = Paint().apply { color = Color.BLACK; textSize = 10f; textAlign = Paint.Align.CENTER; isAntiAlias = true }

        val x1 = marginLeft + (colWidth / 2)
        canvas.drawLine(x1 - 50, lineY, x1 + 50, lineY, paintLine)
        canvas.drawText(testInfo.testedBy.ifEmpty { "Technician" }, x1, lineY - 5, sigPaint)
        canvas.drawText("Tested By", x1, roleY, paintHeaderLabel)

        val x2 = marginLeft + colWidth + (colWidth / 2)
        canvas.drawLine(x2 - 50, lineY, x2 + 50, lineY, paintLine)
        canvas.drawText(testInfo.checkedBy.ifEmpty { "Lab Manager" }, x2, lineY - 5, sigPaint)
        canvas.drawText("Checked By", x2, roleY, paintHeaderLabel)

        val x3 = marginLeft + (colWidth * 2) + (colWidth / 2)
        canvas.drawLine(x3 - 50, lineY, x3 + 50, lineY, paintLine)
        canvas.drawText("QA/QC Engineer", x3, roleY, paintHeaderLabel)

        val bottomTextY = pageHeight - marginBottom + 10f
        canvas.drawText("Page $pageNum of $totalPages", pageWidth - marginRight, bottomTextY, Paint(paintFooterText).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Generated by SoilMaster", marginLeft, bottomTextY, paintFooterText)
    }

    private fun getCurrentDate(): String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
}