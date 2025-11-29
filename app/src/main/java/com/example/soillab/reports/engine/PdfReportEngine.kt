package com.example.soillab.reports.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.dcp.DcpResult
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerData
import com.example.soillab.hydrometer.HydrometerResult
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityTestType
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.reports.engine.renderers.*
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.relativesandtest.RelativeDensityReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveSpecification
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import com.example.soillab.triaxial.TriaxialTestReport
import com.example.soillab.unconfined.UnconfinedTestReport
import com.example.soillab.proctor.ProctorTestType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class PdfReportEngine @Inject constructor() {

    private val pageWidth = 595
    private val pageHeight = 842
    private val marginLeft = 40f
    private val marginRight = 40f
    private val marginTop = 30f
    private val marginBottom = 40f
    private val contentWidth = pageWidth - (marginLeft + marginRight)
    private val headerHeight = 175f 
    private val footerHeight = 80f

    private val paintTitle = Paint().apply { color = Color.BLACK; textSize = 18f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER; isAntiAlias = true }
    private val paintHeaderLabel = Paint().apply { color = Color.DKGRAY; textSize = 7.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textAlign = Paint.Align.LEFT; isAntiAlias = true }
    private val paintHeaderValue = Paint().apply { color = Color.BLACK; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.LEFT; isAntiAlias = true }
    private val paintLine = Paint().apply { color = Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE }
    private val paintBorder = Paint().apply { color = Color.BLACK; strokeWidth = 1.5f; style = Paint.Style.STROKE }
    private val paintFooterText = Paint().apply { color = Color.GRAY; textSize = 9f; textAlign = Paint.Align.LEFT; isAntiAlias = true }

    fun generateRelativeDensityReport(project: Project, borehole: Borehole, report: RelativeDensityReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = RelativeDensityReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Relative Density of Soil (ASTM D4253, D4254)", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateFwdReport(project: Project, borehole: Borehole, report: FwdReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = FwdReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Falling Weight Deflectometer (FWD) Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateClayLumpsReport(project: Project, borehole: Borehole, report: ClayLumpsReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = ClayLumpsReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Clay Lumps and Friable Particles Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateTriaxialReport(project: Project, borehole: Borehole, report: TriaxialTestReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = TriaxialReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Triaxial Shear Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateDirectShearReport(project: Project, borehole: Borehole, report: DirectShearReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = DirectShearReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Direct Shear Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateUnconfinedTestReport(project: Project, borehole: Borehole, report: UnconfinedTestReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = UnconfinedReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Unconfined Compressive Strength Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateResilientModulusReport(project: Project, borehole: Borehole, report: ResilientModulusReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = ResilientModulusReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Resilient Modulus (Mr) Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSoundnessReport(project: Project, borehole: Borehole, report: SoundnessReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = SoundnessReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Soundness of Aggregate Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSandConeReport(project: Project, borehole: Borehole, report: SandConeReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = SandConeReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Field Density Test (Sand Cone Method)", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSpecificGravityReport(project: Project, borehole: Borehole, report: SpecificGravityReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = SpecificGravityReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Specific Gravity (Gs) Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateProctorReport(project: Project, borehole: Borehole, report: ProctorReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val proctorRenderer = ProctorReportRenderer()
            val testInfo = report.parameters.testInfo

            // Determine Title based on Proctor Type
            val title = if (report.parameters.testType == ProctorTestType.MODIFIED)
                 "Laboratory Compaction Characteristics of Soil (Modified Effort) (ASTM D1557)"
            else
                 "Laboratory Compaction Characteristics of Soil (Standard Effort) (ASTM D698)"

            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 1, profile)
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

            // Determine Title based on SampleType
            val title = if (parameters.sampleType == SampleType.SOIL)
                "Particle-Size Distribution (Gradation) of Soils (ASTM D6913)"
            else
                "Sieve Analysis of Fine and Coarse Aggregates (ASTM C136)"

            val sieveRenderer = SieveReportRenderer()
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 2, profile)
            sieveRenderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, wrapperReport, selectedSpec)
            document.finishPage(page1)
            
            // Page 2: No Header
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            
            // Manually draw border and footer only (Skip Header)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, testInfo)
            
            // Adjust startY to be near top margin (plus some padding) since header is absent
            sieveRenderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, wrapperReport)
            
            document.finishPage(page2)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateHydrometerReport(project: Project, borehole: Borehole, data: HydrometerData, result: HydrometerResult, profile: OrganizationProfile, testInfo: TestInfo, file: File) {
        val document = PdfDocument()
        try {
            val renderer = HydrometerReportRenderer()
            val title = "Particle-Size Distribution (Hydrometer) (ASTM D7928)"
            
            // Page 1
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 2, profile)
            renderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, data, result)
            document.finishPage(page1)
            
            // Page 2
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, testInfo)
            renderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, data, result)
            document.finishPage(page2)

            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateAtterbergReport(project: Project, borehole: Borehole, report: AtterbergReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = AtterbergReportRenderer()
            
            // Page 1
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Liquid Limit, Plastic Limit, and Plasticity Index (ASTM D4318)", 1, 2, profile)
            renderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            
            // Page 2
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, report.testInfo)
            renderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, report)
            document.finishPage(page2)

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
            val title = if (testType == StrengthTestType.UCS) "Unconfined Compressive Strength" else "Indirect Tensile Strength"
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
        val subTitlePaint = Paint(paintTitle).apply { textSize = 13f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        canvas.drawText(title.uppercase(), pageWidth / 2f, currentY + 35, subTitlePaint)
        currentY += 45
        val tableStartX = marginLeft
        val tableEndX = pageWidth - marginRight
        val tableTopY = currentY
        val rowHeight = 20f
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
        
        // Use overrides from testInfo if available, otherwise fallback to project/borehole data
        val finalProjectName = testInfo.projectName.ifEmpty { project.projectName }
        val finalClientName = testInfo.clientName.ifEmpty { project.clientName ?: "" }
        val finalLocation = testInfo.location.ifEmpty { project.location ?: "" }
        val finalBoreholeNo = testInfo.boreholeNo.ifEmpty { borehole.boreholeName }

        drawLabelValue(canvas, "PROJECT NAME", finalProjectName, col1X + padding, rowY)
        drawLabelValue(canvas, "SAMPLE NO", testInfo.sampleNo, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CLIENT", finalClientName, col1X + padding, rowY)
        drawLabelValue(canvas, "LOCATION / BH NO", "$finalLocation / $finalBoreholeNo", col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CONSULTANT", testInfo.consultant.ifEmpty { "N/A" }, col1X + padding, rowY)
        drawLabelValue(canvas, "SAMPLE DEPTH", testInfo.depth, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CONTRACTOR", testInfo.contractor.ifEmpty { "N/A" }, col1X + padding, rowY)
        drawLabelValue(canvas, "SAMPLE DESCRIPTION", testInfo.sampleDescription, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "TEST DATE", testInfo.testDate, col1X + padding, rowY)
        drawLabelValue(canvas, "REPORT DATE", getCurrentDate(), col2X + padding, rowY)
        
        val orgPaint = Paint(paintHeaderValue).apply { textSize = 11f }
        canvas.drawText(profile.organizationName, col1X + padding, marginTop + 10, orgPaint)
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String?, x: Float, y: Float) {
        c.drawText(label, x, y + 8f, paintHeaderLabel)
        c.drawText(value ?: "-", x, y + 17f, paintHeaderValue)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, testInfo: TestInfo) {
        val footerTopY = pageHeight - marginBottom - footerHeight + 10f
        
        // Draw main separator
        val separatorPaint = Paint().apply { 
            color = Color.LTGRAY 
            strokeWidth = 1f 
            style = Paint.Style.STROKE 
        }
        canvas.drawLine(marginLeft, footerTopY, pageWidth - marginRight, footerTopY, separatorPaint)

        val sectionWidth = contentWidth / 3
        val sigCenterY = footerTopY + 35f
        
        val paintRole = Paint().apply {
            color = Color.DKGRAY
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) // Bold Role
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

        // Helper to draw signature block
        fun drawSigBlock(xCenter: Float, role: String, name: String) {
            // Role Title
            canvas.drawText(role, xCenter, sigCenterY - 25f, paintRole)
            
            // Name (if available)
            if (name.isNotEmpty()) {
                canvas.drawText(name, xCenter, sigCenterY - 5f, paintName)
            }
            
            // Line
            val lineY = sigCenterY + 5f
            canvas.drawLine(xCenter - 50f, lineY, xCenter + 50f, lineY, paintSigLine)
            
            // Date Placeholder
            canvas.drawText("Date:  ___ / ___ / ______", xCenter, lineY + 15f, paintDate)
        }

        val x1 = marginLeft + (sectionWidth / 2)
        drawSigBlock(x1, "TESTED BY", testInfo.testedBy)

        val x2 = marginLeft + sectionWidth + (sectionWidth / 2)
        drawSigBlock(x2, "CHECKED BY", testInfo.checkedBy)

        val x3 = marginLeft + (sectionWidth * 2) + (sectionWidth / 2)
        drawSigBlock(x3, "APPROVED BY", "") // Approved by usually blank for signature

        // Bottom Page Info
        val bottomY = pageHeight - marginBottom + 5f
        val paintBottom = Paint().apply {
            color = Color.GRAY
            textSize = 8f
            isAntiAlias = true
        }
        
        paintBottom.textAlign = Paint.Align.LEFT
        canvas.drawText("Generated by SoilMaster", marginLeft, bottomY, paintBottom)
        
        paintBottom.textAlign = Paint.Align.RIGHT
        canvas.drawText("Page $pageNum of $totalPages", pageWidth - marginRight, bottomY, paintBottom)
    }

    private fun getCurrentDate(): String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
}
