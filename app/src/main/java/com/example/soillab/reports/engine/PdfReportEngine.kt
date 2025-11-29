@file:Suppress("unused", "UNUSED_PARAMETER")

package com.example.soillab.reports.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport // Add this import
import com.example.soillab.aggregate.AggregateSgTestType
import com.example.soillab.consolidation.ConsolidationTestWithDetails
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.LaAbrasionCore
import com.example.soillab.data.TestInfo
import com.example.soillab.data.UnitWeightCore
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.dcp.DcpResult
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.proctor.ProctorTestType
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.relativesandtest.RelativeDensityReport
import com.example.soillab.reports.engine.renderers.*
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveSpecification
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import com.example.soillab.triaxial.TriaxialTestReport
import com.example.soillab.unconfined.UnconfinedTestReport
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
    private val contentWidth = (pageWidth - (marginLeft + marginRight))
    private val headerHeight = 175f
    private val footerHeight = 80f

    private val paintTitle = Paint().apply {
        color = Color.BLACK
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }
    private val paintHeaderLabel = Paint().apply {
        color = Color.DKGRAY
        textSize = 7.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }
    private val paintHeaderValue = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }
    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    private val paintBorder = Paint().apply {
        color = Color.BLACK
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
    }

    fun generateLAAbrasionReport(project: Project, borehole: Borehole, report: LaAbrasionCore, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val title = "Los Angeles Abrasion Test (ASTM C131)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 1, profile)
            
            var yPos = marginTop + headerHeight + 20f
            val canvas = page1.canvas
            val boldPaint = Paint(paintHeaderValue).apply { textSize = 10f }

            // Test Data
            canvas.drawText("TEST DATA", marginLeft, yPos, boldPaint)
            canvas.drawLine(marginLeft, yPos + 5f, pageWidth - marginRight, yPos + 5f, paintLine)
            yPos += 25f

            drawLabelValue(canvas, "Grading", report.data.grading, marginLeft, yPos)
            yPos += 20f
            drawLabelValue(canvas, "Initial Weight (g)", report.data.initialWeight, marginLeft, yPos)
            yPos += 20f
            drawLabelValue(canvas, "Final Weight (g)", report.data.finalWeight, marginLeft, yPos)
            yPos += 20f
            drawLabelValue(canvas, "Specification Limit (%)", report.data.specLimit, marginLeft, yPos)

            // Results
            yPos += 40f
            canvas.drawText("RESULTS", marginLeft, yPos, boldPaint)
            canvas.drawLine(marginLeft, yPos + 5f, pageWidth - marginRight, yPos + 5f, paintLine)
            yPos += 30f

            report.result?.let { res ->
                val resultText = "Percentage Loss: ${String.format(Locale.US, "%.1f", res.percentLoss)} %"
                val resultPaint = Paint(boldPaint).apply { textSize = 14f }
                canvas.drawText(resultText, marginLeft, yPos, resultPaint)
                
                yPos += 30f
                val passFail = if (res.isPassing) "PASS" else "FAIL"
                val statusColor = if (res.isPassing) Color.parseColor("#006400") else Color.RED
                val statusPaint = Paint(boldPaint).apply { textSize = 14f; color = statusColor }
                canvas.drawText("Status: $passFail", marginLeft, yPos, statusPaint)
            }

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateUnitWeightReport(project: Project, borehole: Borehole, report: UnitWeightCore, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = UnitWeightReportRenderer()
            val title = "Unit Weight and Voids in Aggregate (ASTM C29)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateAggregateSgReport(project: Project, borehole: Borehole, report: AggregateSgReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val title = if (report.testType == AggregateSgTestType.COARSE) {
                "Specific Gravity & Absorption of Coarse Aggregate (ASTM C127)"
            } else {
                "Specific Gravity & Absorption of Fine Aggregate (ASTM C128)"
            }
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 1, profile)

            var yPos = marginTop + headerHeight + 20f
            val canvas = page1.canvas
            val boldPaint = Paint(paintHeaderValue).apply { textSize = 10f }
            val col2X = marginLeft + contentWidth / 2f

            // Test Data
            canvas.drawText("TEST DATA", marginLeft, yPos, boldPaint)
            canvas.drawLine(marginLeft, yPos + 5f, pageWidth - marginRight, yPos + 5f, paintLine)
            yPos += 25f

            if (report.testType == AggregateSgTestType.COARSE) {
                drawLabelValue(canvas, "Oven-Dry Mass (g)", report.data.coarseDryMass, marginLeft, yPos)
                yPos += 20f
                drawLabelValue(canvas, "SSD Mass (g)", report.data.coarseSsdMass, marginLeft, yPos)
                yPos += 20f
                drawLabelValue(canvas, "Submerged Mass (g)", report.data.coarseSubmergedMass, marginLeft, yPos)
            } else { // Fine Aggregate
                drawLabelValue(canvas, "Oven-Dry Mass (g)", report.data.fineDryMass, marginLeft, yPos)
                yPos += 20f
                drawLabelValue(canvas, "Mass of Pycnometer + Water (g)", report.data.pycnometerWaterMass, marginLeft, yPos)
                yPos += 20f
                drawLabelValue(canvas, "Mass of Pycnometer + Soil + Water (g)", report.data.pycnometerSampleWaterMass, marginLeft, yPos)
                yPos += 20f
                drawLabelValue(canvas, "SSD Mass (g)", report.data.fineSsdMass, marginLeft, yPos)
            }

            // Results
            yPos += 40f
            canvas.drawText("RESULTS", marginLeft, yPos, boldPaint)
            canvas.drawLine(marginLeft, yPos + 5f, pageWidth - marginRight, yPos + 5f, paintLine)
            yPos += 30f

            report.result?.let { res ->
                drawLabelValue(canvas, "Bulk Dry Specific Gravity (Gs)", String.format(Locale.US, "%.3f", res.bulkDryGs), marginLeft, yPos)
                drawLabelValue(canvas, "SSD Specific Gravity (Gs)", String.format(Locale.US, "%.3f", res.bulkSsdGs), col2X, yPos)
                yPos += 20f
                drawLabelValue(canvas, "Apparent Specific Gravity (Gs)", String.format(Locale.US, "%.3f", res.apparentGs), marginLeft, yPos)
                drawLabelValue(canvas, "Absorption (%)‎", String.format(Locale.US, "%.2f", res.absorption), col2X, yPos)
            }

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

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
            val title = "Resilient Modulus (Mr) Test"

            // Page 1
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 2, profile)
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
            
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, testInfo)
            sieveRenderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, wrapperReport)
            document.finishPage(page2)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSandEquivalentReport(project: Project, borehole: Borehole, report: SandEquivalentTestWithDetails, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = SandEquivalentReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.test.testInfo, "Sand Equivalent Test (ASTM D2419)", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateParticleShapeReport(project: Project, borehole: Borehole, report: ParticleShapeTest, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = ParticleShapeReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val title = if (report.data.particleType == ParticleShapeType.FLAKY) "Flakiness Index Test" else "Elongation Index Test"
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "$title (ASTM D4791)", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateOversizeCorrectionReport(project: Project, borehole: Borehole, report: OversizeCorrectionReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = OversizeCorrectionReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Correction of Unit Weight & Water Content (ASTM D4718)", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateHydrometerReport(project: Project, borehole: Borehole, report: HydrometerReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = HydrometerReportRenderer()
            val title = "Particle-Size Distribution (Hydrometer) (ASTM D7928)"
            
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 2, profile)
            renderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, report.testInfo)
            renderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, report)
            document.finishPage(page2)

            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateAtterbergReport(project: Project, borehole: Borehole, report: AtterbergReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = AtterbergReportRenderer()
            
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Liquid Limit, Plastic Limit, and Plasticity Index (ASTM D4318)", 1, 2, profile)
            renderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, report.testInfo)
            renderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, report)
            document.finishPage(page2)

            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generatePermeabilityReport(project: Project, borehole: Borehole, report: PermeabilityReport, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val renderer = PermeabilityReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Coefficient of Permeability Test", 1, 1, profile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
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

    fun generateConsolidationReport(project: Project, borehole: Borehole, report: ConsolidationTestWithDetails, profile: OrganizationProfile, file: File) {
        val document = PdfDocument()
        try {
            val title = "One-Dimensional Consolidation Test (ASTM D2435)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.test.testInfo, title, 1, 1, profile)
            
            // Render content
            renderConsolidationContent(page1.canvas, marginTop + headerHeight, contentWidth, report)
            
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    private fun renderConsolidationContent(canvas: Canvas, startY: Float, width: Float, report: ConsolidationTestWithDetails) {
        var yPos = startY
        val textPaint = Paint(paintHeaderValue).apply { textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        val boldPaint = Paint(paintHeaderValue).apply { textSize = 9f }

        // Sample Parameters
        yPos += 20f
        canvas.drawText("SAMPLE PARAMETERS", marginLeft, yPos, paintHeaderValue)
        canvas.drawLine(marginLeft, yPos + 5f, marginLeft + width, yPos + 5f, paintLine)
        yPos += 20f
        
        val col2X = marginLeft + width / 2
        
        drawLabelValue(canvas, "Diameter (mm)", report.test.data.sampleDiameter, marginLeft, yPos)
        drawLabelValue(canvas, "Height (mm)", report.test.data.sampleHeight, col2X, yPos)
        yPos += 20f
        drawLabelValue(canvas, "Specific Gravity", report.test.data.specificGravity, marginLeft, yPos)
        drawLabelValue(canvas, "Initial Moisture (%)", report.test.data.initialMoisture, col2X, yPos)
        yPos += 20f
        drawLabelValue(canvas, "Final Moisture (%)", report.test.data.finalMoisture, marginLeft, yPos)
        
        // Readings
        yPos += 30f
        canvas.drawText("READINGS", marginLeft, yPos, paintHeaderValue)
        canvas.drawLine(marginLeft, yPos + 5f, marginLeft + width, yPos + 5f, paintLine)
        yPos += 20f
        
        // Table Header
        canvas.drawText("Pressure (kPa)", marginLeft + 20f, yPos, boldPaint)
        canvas.drawText("Final Dial (mm)", col2X + 20f, yPos, boldPaint)
        yPos += 15f
        canvas.drawLine(marginLeft, yPos, marginLeft + width, yPos, paintLine)
        yPos += 15f
        
        report.readings.forEach { reading ->
            canvas.drawText(reading.pressure, marginLeft + 20f, yPos, textPaint)
            canvas.drawText(reading.finalDialReading, col2X + 20f, yPos, textPaint)
            yPos += 15f
        }
        
        // Results
        yPos += 20f
        report.result?.let { res ->
            canvas.drawText("RESULTS", marginLeft, yPos, paintHeaderValue)
            canvas.drawLine(marginLeft, yPos + 5f, marginLeft + width, yPos + 5f, paintLine)
            yPos += 20f
            
            drawLabelValue(canvas, "Initial Void Ratio (e0)", String.format(Locale.US, "%.3f", res.initialVoidRatio), marginLeft, yPos)
            drawLabelValue(canvas, "Preconsolidation Pressure", String.format(Locale.US, "%.1f kPa", res.preconsolidationPressure), col2X, yPos)
            yPos += 20f
            drawLabelValue(canvas, "Compression Index (Cc)", String.format(Locale.US, "%.3f", res.compressionIndex), marginLeft, yPos)
            drawLabelValue(canvas, "Recompression Index (Cr)", String.format(Locale.US, "%.3f", res.recompressionIndex), col2X, yPos)
        }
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
        val col2X = tableStartX + contentWidth * 0.5f
        for (i in 0..numRows) {
            canvas.drawLine(tableStartX, tableTopY + i * rowHeight, tableEndX, tableTopY + i * rowHeight, paintLine)
        }
        canvas.drawLine(tableStartX, tableTopY, tableStartX, tableBottomY, paintLine)
        canvas.drawLine(col2X, tableTopY, col2X, tableBottomY, paintLine)
        canvas.drawLine(tableEndX, tableTopY, tableEndX, tableBottomY, paintLine)
        var rowY = tableTopY
        val padding = 5f
        
        val finalProjectName = testInfo.projectName.ifEmpty { project.projectName }
        val finalClientName = testInfo.clientName.ifEmpty { project.clientName ?: "" }
        val finalLocation = testInfo.location.ifEmpty { project.location ?: "" }
        val finalBoreholeNo = testInfo.boreholeNo.ifEmpty { borehole.boreholeName }

        drawLabelValue(canvas, "PROJECT NAME", finalProjectName, tableStartX + padding, rowY)
        drawLabelValue(canvas, "SAMPLE NO", testInfo.sampleNo, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CLIENT", finalClientName, tableStartX + padding, rowY)
        drawLabelValue(canvas, "LOCATION / BH NO", "$finalLocation / $finalBoreholeNo", col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CONSULTANT", testInfo.consultant.ifEmpty { "N/A" }, tableStartX + padding, rowY)
        drawLabelValue(canvas, "SAMPLE DEPTH", testInfo.depth, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "CONTRACTOR", testInfo.contractor.ifEmpty { "N/A" }, tableStartX + padding, rowY)
        drawLabelValue(canvas, "SAMPLE DESCRIPTION", testInfo.sampleDescription, col2X + padding, rowY)
        rowY += rowHeight
        drawLabelValue(canvas, "TEST DATE", testInfo.testDate, tableStartX + padding, rowY)
        drawLabelValue(canvas, "REPORT DATE", getCurrentDate(), col2X + padding, rowY)
        
        val orgPaint = Paint(paintHeaderValue).apply { textSize = 11f }
        canvas.drawText(profile.organizationName, tableStartX + padding, marginTop + 10, orgPaint)
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String?, x: Float, y: Float, labelPaint: Paint = paintHeaderLabel, valuePaint: Paint = paintHeaderValue) {
        c.drawText(label, x, y + 8f, labelPaint)
        c.drawText(value ?: "-", x, y + 17f, valuePaint)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int, testInfo: TestInfo) {
        val footerTopY = pageHeight - marginBottom - footerHeight + 10f
        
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

        fun drawSigBlock(xCenter: Float, role: String, name: String) {
            canvas.drawText(role, xCenter, sigCenterY - 25f, paintRole)
            if (name.isNotEmpty()) {
                canvas.drawText(name, xCenter, sigCenterY - 5f, paintName)
            }
            val lineY = sigCenterY + 5f
            canvas.drawLine(xCenter - 50f, lineY, xCenter + 50f, lineY, paintSigLine)
            canvas.drawText("Date:  ___ / ___ / ______", xCenter, lineY + 15f, paintDate)
        }

        val x1 = marginLeft + (sectionWidth / 2)
        drawSigBlock(x1, "TESTED BY", testInfo.testedBy)

        val x2 = marginLeft + sectionWidth + (sectionWidth / 2)
        drawSigBlock(x2, "CHECKED BY", testInfo.checkedBy)

        val x3 = marginLeft + (sectionWidth * 2) + (sectionWidth / 2)
        drawSigBlock(x3, "APPROVED BY", "")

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
