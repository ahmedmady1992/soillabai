@file:Suppress("unused", "UNUSED_PARAMETER")

package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.soillab.R
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.AggregateSgTestType
import com.example.soillab.consolidation.ConsolidationTestWithDetails
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.LaAbrasionCore
import com.example.soillab.data.TestInfo
import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.data.UserProfile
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
import com.example.soillab.data.SampleType
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveSpecification
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import com.example.soillab.triaxial.TriaxialTestReport
import com.example.soillab.unconfined.UnconfinedTestReport
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class PdfReportEngine @Inject constructor(@ApplicationContext private val context: Context) {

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
    private val paintAccent = Paint().apply {
        color = Color.parseColor("#8D6E63") // Soil Brown
        style = Paint.Style.FILL
    }
    private val paintBorder = Paint().apply {
        color = Color.BLACK
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
    }

    private fun isRtl(): Boolean = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL

    private fun getAppLogo(): Bitmap? {
        return ResourcesCompat.getDrawable(context.resources, R.drawable.a3, null)?.toBitmap(80, 80)
    }

    fun generateLAAbrasionReport(project: Project, borehole: Borehole, report: LaAbrasionCore, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = "Los Angeles Abrasion Test (ASTM C131)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 1, profile, userProfile)
            
            var yPos = marginTop + headerHeight + 20f
            val canvas = page1.canvas
            val boldPaint = Paint(paintHeaderValue).apply { textSize = 10f }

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

    fun generateUnitWeightReport(project: Project, borehole: Borehole, report: UnitWeightTest, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = "Unit Weight and Voids in Aggregate (ASTM C29)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val canvas = page1.canvas
            drawPageInfrastructure(canvas, project, borehole, report.testInfo, title, 1, 1, profile, userProfile)

            var yPos = marginTop + headerHeight + 20f
            val tablePaint = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true }
            val headerPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD }

            // --- SECTION 1: CALIBRATION ---
            canvas.drawText("CALIBRATION OF MEASURE", marginLeft, yPos, headerPaint)
            yPos += 15f
            
            val numCal = report.calibrationTrials.size
            val calTable = Table(marginLeft, yPos, contentWidth, numCal + 1, 25f)
            val calHeader = mutableListOf("Description")
            for (i in 1..numCal) calHeader.add("Trial $i")
            calTable.setHeader(canvas, headerPaint, *headerStrings(calHeader))

            calTable.addRow(canvas, tablePaint, "Measure + Water (g)", *report.calibrationTrials.map { it.massMeasureAndWater }.toTypedArray())
            calTable.addRow(canvas, tablePaint, "Empty Measure (g)", *report.calibrationTrials.map { it.massEmptyMeasure }.toTypedArray())
            calTable.addRow(canvas, tablePaint, "Temperature (°C)", *report.calibrationTrials.map { it.testTemperature.toString() }.toTypedArray())
            
            calTable.draw(canvas, paintBorder)
            yPos = calTable.getCurrentY() + 30f

            // --- SECTION 2: UNIT MASS DETERMINATION ---
            canvas.drawText("UNIT MASS DETERMINATION", marginLeft, yPos, headerPaint)
            yPos += 15f

            val numMass = report.massTrials.size
            val massTable = Table(marginLeft, yPos, contentWidth, numMass + 1, 25f)
            val massHeader = mutableListOf("Description")
            for (i in 1..numMass) massHeader.add("Det. $i")
            massTable.setHeader(canvas, headerPaint, *headerStrings(massHeader))

            massTable.addRow(canvas, tablePaint, "Measure + Sample (g)", *report.massTrials.map { it.massMeasureAndSample }.toTypedArray())
            massTable.addRow(canvas, tablePaint, "Empty Measure (g)", *report.massTrials.map { it.massEmptyMeasure }.toTypedArray())
            
            massTable.draw(canvas, paintBorder)
            yPos = massTable.getCurrentY() + 30f

            // --- SECTION 3: FINAL RESULTS ---
            canvas.drawText("ANALYSIS RESULTS", marginLeft, yPos, headerPaint)
            yPos += 15f
            
            report.result?.let { res ->
                val resultTable = Table(marginLeft, yPos, contentWidth * 0.6f, 2, 25f)
                resultTable.addRow(canvas, tablePaint, "Calibrated Volume (m³)", String.format(Locale.US, "%.5f", res.measureVolume))
                resultTable.addRow(canvas, tablePaint, "Average Unit Weight (kg/m³)", String.format(Locale.US, "%.1f", res.unitWeight))
                resultTable.addRow(canvas, tablePaint, "Void Content (%)", String.format(Locale.US, "%.1f", res.voidsPercent ?: 0.0))
                resultTable.draw(canvas, paintBorder)
            }

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    private fun headerStrings(list: List<String>): Array<String> = list.toTypedArray()

    fun generateAggregateSgReport(project: Project, borehole: Borehole, report: AggregateSgReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = if (report.testType == AggregateSgTestType.COARSE) "Specific Gravity & Absorption of Coarse Aggregate (ASTM C127)" else "Specific Gravity & Absorption of Fine Aggregate (ASTM C128)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val canvas = page1.canvas
            drawPageInfrastructure(canvas, project, borehole, report.testInfo, title, 1, 1, profile, userProfile)

            var yPos = marginTop + 260f // Moved down to avoid overlap with Info Grid
            val tablePaint = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true }
            val headerPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD }

            val isCoarse = report.testType == AggregateSgTestType.COARSE
            val labels = if (isCoarse) {
                listOf(
                    "A. Mass of oven-dry sample in air, g",
                    "B. Mass of S.S.D sample in air, g",
                    "C. Mass of saturated sample in water, g",
                    "D. Bulk Specific Gravity Gsb",
                    "E. Bulk Specific Gravity s.s.d",
                    "F. Apparent Specific Gravity Gsa",
                    "G. Percent of Absorption"
                )
            } else {
                listOf(
                    "A. Mass of oven-dry sample in air, g",
                    "S. Mass of S.S.D sample in air, g",
                    "B. Mass of pycnometer filled with water, g",
                    "C. Mass of pycnom. with sample and water, g",
                    "Gsb. Bulk Specific Gravity Gsb",
                    "Gsb SSD. Bulk Specific Gravity S.S.D",
                    "Gsa. Apparent Specific Gravity Gsa",
                    "Abs. Percent of Absorption"
                )
            }

            val formulas = if (isCoarse) {
                listOf("", "", "", "A / (B - C)", "B / (B - C)", "A / (A - C)", "((B - A) / A) * 100")
            } else {
                listOf("", "", "", "", "A / (B + S - C)", "S / (B + S - C)", "A / (B + A - C)", "((S - A) / A) * 100")
            }

            val numTrials = report.data.trials.size
            val numCols = 3 + numTrials // Description, Formula, [Trials], Average
            val table = Table(marginLeft, yPos, contentWidth, numCols, 26f)
            
            // Adjusted proportions for better Formula column visibility
            val colWidths = mutableListOf(0.35f, 0.20f) // Description: 35%, Formula: 20%
            val trialProp = (1.0f - 0.35f - 0.20f - 0.15f) / numTrials
            for (i in 0 until numTrials) colWidths.add(trialProp)
            colWidths.add(0.15f) // Average: 15%
            table.setColumnWidths(colWidths.toFloatArray())

            val headerStrings = mutableListOf("Description", "Formula")
            for (i in 1..numTrials) headerStrings.add("Trial $i")
            headerStrings.add("Average")
            table.setHeader(canvas, headerPaint, *headerStrings.toTypedArray())

            for (i in labels.indices) {
                val rowData = mutableListOf(labels[i], formulas[i])
                for (j in 0 until numTrials) {
                    val trial = report.data.trials[j]
                    val calc = if (j < report.result.trialResults.size) report.result.trialResults[j] else null
                    
                    val value = if (isCoarse) {
                        when (i) {
                            0 -> trial.dryMass
                            1 -> trial.ssdMass
                            2 -> trial.submergedMass
                            3 -> String.format(Locale.US, "%.3f", calc?.bulkDryGs ?: 0.0)
                            4 -> String.format(Locale.US, "%.3f", calc?.bulkSsdGs ?: 0.0)
                            5 -> String.format(Locale.US, "%.3f", calc?.apparentGs ?: 0.0)
                            6 -> String.format(Locale.US, "%.2f", calc?.absorption ?: 0.0)
                            else -> ""
                        }
                    } else {
                        when (i) {
                            0 -> trial.dryMass
                            1 -> trial.ssdMass
                            2 -> trial.pycWaterMass
                            3 -> trial.pycSampleWaterMass
                            4 -> String.format(Locale.US, "%.3f", calc?.bulkDryGs ?: 0.0)
                            5 -> String.format(Locale.US, "%.3f", calc?.bulkSsdGs ?: 0.0)
                            6 -> String.format(Locale.US, "%.3f", calc?.apparentGs ?: 0.0)
                            7 -> String.format(Locale.US, "%.2f", calc?.absorption ?: 0.0)
                            else -> ""
                        }
                    }
                    rowData.add(value)
                }
                
                val resultStartIdx = if (isCoarse) 3 else 4
                val avgVal = if (i >= resultStartIdx) {
                    when (i - resultStartIdx) {
                        0 -> String.format(Locale.US, "%.3f", report.result.avgBulkDryGs)
                        1 -> String.format(Locale.US, "%.3f", report.result.avgBulkSsdGs)
                        2 -> String.format(Locale.US, "%.3f", report.result.avgApparentGs)
                        3 -> String.format(Locale.US, "%.2f", report.result.avgAbsorption)
                        else -> ""
                    }
                } else ""
                rowData.add(avgVal)
                table.addRow(canvas, tablePaint, *rowData.toTypedArray())
            }

            table.draw(canvas, paintBorder)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateRelativeDensityReport(project: Project, borehole: Borehole, report: RelativeDensityReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = RelativeDensityReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Relative Density of Soil (ASTM D4253, D4254)", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateFwdReport(project: Project, borehole: Borehole, report: FwdReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = FwdReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Falling Weight Deflectometer (FWD) Test", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateClayLumpsReport(project: Project, borehole: Borehole, report: ClayLumpsReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = "Clay Lumps and Friable Particles in Aggregates (ASTM C142)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val canvas = page1.canvas
            drawPageInfrastructure(canvas, project, borehole, report.testInfo, title, 1, 1, profile, userProfile)

            var yPos = marginTop + headerHeight + 20f
            val tablePaint = Paint().apply { color = Color.BLACK; textSize = 8.5f; isAntiAlias = true }
            val headerPaint = Paint().apply { color = Color.BLACK; textSize = 8.5f; isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD }

            val numCols = 8
            val colProportions = floatArrayOf(0.11f, 0.11f, 0.10f, 0.12f, 0.12f, 0.12f, 0.15f, 0.17f)
            val table = Table(marginLeft, yPos, contentWidth, numCols, 25f)
            table.setColumnWidths(colProportions)
            
            table.setHeader(canvas, headerPaint, "Pass S.", "Ret. S.", "Grad %", "Initial W.", "Test S.", "Ret. W.", "% Clay", "Weighted %")

            report.data.fractions.forEachIndexed { index, fraction ->
                val calc = if (index < report.result.fractionCalculations.size) report.result.fractionCalculations[index] else null
                table.addRow(
                    canvas, tablePaint,
                    fraction.passingSieve,
                    fraction.retainedSieve,
                    fraction.originalGradingPercent,
                    fraction.initialMass,
                    fraction.testSieve,
                    fraction.retainedMassAfter,
                    String.format(Locale.US, "%.2f", calc?.percentLoss ?: 0.0),
                    String.format(Locale.US, "%.2f", calc?.weightedLoss ?: 0.0)
                )
            }

            // Total Row
            val totalGrading = report.data.fractions.sumOf { it.originalGradingPercent.toDoubleOrNull() ?: 0.0 }
            val totalMass = report.data.fractions.sumOf { it.initialMass.toDoubleOrNull() ?: 0.0 }
            table.addRow(
                canvas, headerPaint,
                "TOTAL",
                "",
                String.format(Locale.US, "%.1f", totalGrading),
                String.format(Locale.US, "%.1f", totalMass),
                "",
                "",
                "",
                String.format(Locale.US, "%.2f %%", report.result.totalWeightedLossPercent)
            )

            table.draw(canvas, paintBorder)
            
            yPos = table.getCurrentY() + 30f
            val resultPaint = Paint(headerPaint).apply { textSize = 14f }
            val passFail = if (report.result.isPassing) "PASS" else "FAIL"
            val color = if (report.result.isPassing) Color.parseColor("#006400") else Color.RED
            resultPaint.color = color
            canvas.drawText("RESULT: ${String.format(Locale.US, "%.2f%%", report.result.totalWeightedLossPercent)} ($passFail)", marginLeft, yPos, resultPaint)

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateTriaxialReport(project: Project, borehole: Borehole, report: TriaxialTestReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = TriaxialReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Triaxial Shear Test", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateDirectShearReport(project: Project, borehole: Borehole, report: DirectShearReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = DirectShearReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Direct Shear Test", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateUnconfinedTestReport(project: Project, borehole: Borehole, report: UnconfinedTestReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = UnconfinedReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Unconfined Compressive Strength Test", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateResilientModulusReport(project: Project, borehole: Borehole, report: ResilientModulusReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = ResilientModulusReportRenderer(context)
            val title = "Resilient Modulus (Mr) Test"

            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 2, profile, userProfile)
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

    fun generateSoundnessReport(project: Project, borehole: Borehole, report: SoundnessReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = "Soundness of Aggregate by Sulfate (ASTM C88)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val canvas = page1.canvas
            drawPageInfrastructure(canvas, project, borehole, report.testInfo, title, 1, 1, profile, userProfile)

            var yPos = marginTop + headerHeight + 60f // Increased space after infrastructure header
            val tablePaint = Paint().apply { color = Color.BLACK; textSize = 7.5f; isAntiAlias = true } // Slightly smaller text for better fit
            val headerPaint = Paint().apply { color = Color.BLACK; textSize = 7.5f; isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD }

            // --- THE MASSIVE 12-COLUMN TABLE ---
            val numCols = 8
            val colProportions = floatArrayOf(0.16f, 0.11f, 0.11f, 0.10f, 0.11f, 0.10f, 0.11f, 0.20f) // Adjusted proportions
            val table = Table(marginLeft, yPos, contentWidth, numCols, 22f)
            table.setColumnWidths(colProportions)
            
            table.setHeader(canvas, headerPaint, 
                "Sieve (mm)", "Grading (A)", "Before (B)", "After S.", "After (D)", "Loss (E)", "Loss % (F)", "W. Loss (G)"
            )

            // Render Coarse then Fine
            val allTypes = listOf(SoundnessAggregateType.COARSE, SoundnessAggregateType.FINE)
            allTypes.forEach { type ->
                val typeFractions = report.data.fractions.filter { it.aggregateType == type }
                if (typeFractions.isNotEmpty()) {
                    table.addRow(canvas, headerPaint, type.name + " AGGREGATE", "", "", "", "", "", "", "")
                    typeFractions.forEach { f ->
                        val calc = report.result?.fractionResults?.find { it.fractionId == f.id }
                        table.addRow(canvas, tablePaint,
                            "${f.passingSieve}-${f.retainedSieve}",
                            f.originalGradingPercent,
                            f.massBefore,
                            f.afterTestSieve,
                            f.massAfter,
                            String.format(Locale.US, "%.1f", calc?.lossInMassG ?: 0.0),
                            String.format(Locale.US, "%.1f", calc?.lossInMassPct ?: 0.0),
                            String.format(Locale.US, "%.2f", calc?.massPercentageLoss ?: 0.0)
                        )
                    }
                }
            }

            table.draw(canvas, paintBorder)
            
            yPos = table.getCurrentY() + 30f
            val resultPaint = Paint(headerPaint).apply { textSize = 14f }
            canvas.drawText("TOTAL WEIGHTED LOSS: ${String.format(Locale.US, "%.2f%%", report.result?.weightedAverageLoss ?: 0.0)}", marginLeft, yPos, resultPaint)

            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSandConeReport(project: Project, borehole: Borehole, report: SandConeReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = SandConeReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Field Density Test (Sand Cone Method)", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSpecificGravityReport(project: Project, borehole: Borehole, report: SpecificGravityReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = "Specific Gravity of Soil Solids (ASTM D854)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val canvas = page1.canvas
            drawPageInfrastructure(canvas, project, borehole, report.testInfo, title, 1, 1, profile, userProfile)

            var yPos = marginTop + headerHeight + 20f
            val tablePaint = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true }
            val headerPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD }

            val rowLabels = listOf(
                "Pycnometer Number / ID",
                "Mass of empty pycnometer, W1 (g)",
                "Mass of pyc. + dry soil, W2 (g)",
                "Mass of dry soil, Ms = W2 - W1 (g)",
                "Mass of pyc. + soil + water, W3 (g)",
                "Test Temperature, T (°C)",
                "Mass of pyc. + water at T, W4 (g)",
                "Gs at T °C = Ms / (Ms + W4 - W3)",
                "Correction Factor (K)",
                "Specific Gravity at 20°C"
            )

            val numTrials = report.trials.size
            val numCols = 2 + numTrials // Label + [Trials] + Average
            val table = Table(marginLeft, yPos, contentWidth, numCols, 25f)
            
            val colWidths = mutableListOf(200f)
            val trialProp = (contentWidth - 200f - 70f) / numTrials
            for (i in 0 until numTrials) colWidths.add(trialProp)
            colWidths.add(70f)
            table.setColumnWidths(colWidths.toFloatArray())

            val headerStrings = mutableListOf("Description")
            for (i in 1..numTrials) headerStrings.add("Trial $i")
            headerStrings.add("Average")
            table.setHeader(canvas, headerPaint, *headerStrings.toTypedArray())

            val validGsAt20 = mutableListOf<Double>()

            for (i in 0 until 10) {
                val rowData = mutableListOf(rowLabels[i])
                var rowTotal = 0.0
                var count = 0
                
                for (j in 0 until numTrials) {
                    val trial = report.trials[j]
                    val w1 = trial.massPycnometer.toDoubleOrNull() ?: 0.0
                    val w2 = trial.massPycnometerSoil.toDoubleOrNull() ?: 0.0
                    val w3 = trial.massPycnometerSoilWater.toDoubleOrNull() ?: 0.0
                    val w4 = trial.massPycnometerWater.toDoubleOrNull() ?: 0.0
                    val temp = trial.temperature
                    val ms = w2 - w1
                    
                    val value = when (i) {
                        0 -> trial.id.takeLast(4)
                        1 -> trial.massPycnometer
                        2 -> trial.massPycnometerSoil
                        3 -> String.format(Locale.US, "%.2f", ms)
                        4 -> trial.massPycnometerSoilWater
                        5 -> String.format(Locale.US, "%.1f", temp)
                        6 -> trial.massPycnometerWater
                        7 -> {
                            val den = ms + w4 - w3
                            val gsT = if (den != 0.0 && ms > 0) ms / den else 0.0
                            String.format(Locale.US, "%.3f", gsT)
                        }
                        8 -> String.format(Locale.US, "%.4f", com.example.soillab.specificgravity.SpecificGravityCalculator.getTemperatureCorrectionFactor(temp))
                        9 -> {
                            val den = ms + w4 - w3
                            val gsT = if (den != 0.0 && ms > 0) ms / den else 0.0
                            val gs20 = gsT * com.example.soillab.specificgravity.SpecificGravityCalculator.getTemperatureCorrectionFactor(temp)
                            if (gs20 > 0) validGsAt20.add(gs20)
                            String.format(Locale.US, "%.3f", gs20)
                        }
                        else -> ""
                    }
                    rowData.add(value)
                }
                
                val avgValue = when (i) {
                    9 -> String.format(Locale.US, "%.3f", report.result.specificGravityAt20C)
                    else -> ""
                }
                rowData.add(avgValue)
                table.addRow(canvas, tablePaint, *rowData.toTypedArray())
            }

            table.draw(canvas, paintBorder)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateProctorReport(project: Project, borehole: Borehole, report: ProctorReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val proctorRenderer = ProctorReportRenderer(context)
            val testInfo = report.parameters.testInfo

            val title = if (report.parameters.testType == ProctorTestType.MODIFIED)
                 "Laboratory Compaction Characteristics of Soil (Modified Effort) (ASTM D1557)"
            else
                 "Laboratory Compaction Characteristics of Soil (Standard Effort) (ASTM D698)"

            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 1, profile, userProfile)
            proctorRenderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSieveReport(project: Project, borehole: Borehole, parameters: ClassificationParameters, sieves: List<Sieve>, result: com.example.soillab.sieveanalysis.SieveCalculationResult, profile: OrganizationProfile, userProfile: UserProfile? = null, testInfo: TestInfo, selectedSpec: SieveSpecification?, file: File) {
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

            val sieveRenderer = SieveReportRenderer(context)
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 2, profile, userProfile)
            sieveRenderer.renderPageOne(page1.canvas, marginTop + headerHeight, contentWidth, wrapperReport, selectedSpec)
            document.finishPage(page1)
            
            val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawPageBorder(page2.canvas)
            drawFooter(page2.canvas, 2, 2, testInfo)
            sieveRenderer.renderPageTwo(page2.canvas, marginTop + 20f, contentWidth, wrapperReport, selectedSpec)
            document.finishPage(page2)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateSandEquivalentReport(project: Project, borehole: Borehole, report: SandEquivalentTestWithDetails, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = SandEquivalentReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.test.testInfo, "Sand Equivalent Test (ASTM D2419)", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateParticleShapeReport(project: Project, borehole: Borehole, report: ParticleShapeTest, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = ParticleShapeReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val title = if (report.data.particleType == ParticleShapeType.FLAKY) "Flakiness Index Test" else "Elongation Index Test"
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "$title (ASTM D4791)", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateOversizeCorrectionReport(project: Project, borehole: Borehole, report: OversizeCorrectionReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = OversizeCorrectionReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Correction of Unit Weight & Water Content (ASTM D4718)", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateHydrometerReport(project: Project, borehole: Borehole, report: HydrometerReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = HydrometerReportRenderer(context)
            val title = "Particle-Size Distribution (Hydrometer) (ASTM D7928)"
            
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, title, 1, 2, profile, userProfile)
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

    fun generateAtterbergReport(project: Project, borehole: Borehole, report: AtterbergReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = AtterbergReportRenderer(context)
            
            val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo1)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Liquid Limit, Plastic Limit, and Plasticity Index (ASTM D4318)", 1, 2, profile, userProfile)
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

    fun generatePermeabilityReport(project: Project, borehole: Borehole, report: PermeabilityReport, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = PermeabilityReportRenderer(context)
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.testInfo, "Coefficient of Permeability Test", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, report)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateDcpReport(project: Project, borehole: Borehole, testInfo: TestInfo, readings: List<DcpReadingPoint>, result: DcpResult, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = DcpReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, "Dynamic Cone Penetrometer (DCP) Test", 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, readings, result)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateMaterialStrengthReport(project: Project, borehole: Borehole, testInfo: TestInfo, testType: StrengthTestType, data: MaterialStrengthData, result: Double, unit: String, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val renderer = MaterialStrengthReportRenderer()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            val title = if (testType == StrengthTestType.UCS) "Unconfined Compressive Strength" else "Indirect Tensile Strength"
            drawPageInfrastructure(page1.canvas, project, borehole, testInfo, title, 1, 1, profile, userProfile)
            renderer.render(page1.canvas, marginTop + headerHeight, contentWidth, testType, data, result, unit)
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    fun generateConsolidationReport(project: Project, borehole: Borehole, report: ConsolidationTestWithDetails, profile: OrganizationProfile, userProfile: UserProfile? = null, file: File) {
        val document = PdfDocument()
        try {
            val title = "One-Dimensional Consolidation Test (ASTM D2435)"
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(pageInfo)
            drawPageInfrastructure(page1.canvas, project, borehole, report.test.testInfo, title, 1, 1, profile, userProfile)
            
            renderConsolidationContent(page1.canvas, marginTop + headerHeight, contentWidth, report)
            
            document.finishPage(page1)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally { document.close() }
    }

    private fun renderConsolidationContent(canvas: Canvas, startY: Float, width: Float, report: ConsolidationTestWithDetails) {
        var yPos = startY
        val textPaint = Paint(paintHeaderValue).apply { textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        val boldPaint = Paint(paintHeaderValue).apply { textSize = 9f }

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
        
        yPos += 30f
        canvas.drawText("READINGS", marginLeft, yPos, paintHeaderValue)
        canvas.drawLine(marginLeft, yPos + 5f, marginLeft + width, yPos + 5f, paintLine)
        yPos += 20f
        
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

    fun drawPageInfrastructure(canvas: Canvas, project: Project, borehole: Borehole, testInfo: TestInfo, title: String, pageNum: Int, totalPages: Int, profile: OrganizationProfile, userProfile: UserProfile? = null) {
        drawPageBorder(canvas)
        drawHeader(canvas, project, borehole, testInfo, title, profile, userProfile)
        drawFooter(canvas, pageNum, totalPages, testInfo)
    }

    private fun drawPageBorder(canvas: Canvas) {
        canvas.drawRect(20f, 20f, pageWidth - 20f, pageHeight - 20f, paintBorder)
    }

    private fun drawHeader(canvas: Canvas, project: Project, borehole: Borehole, testInfo: TestInfo, title: String, profile: OrganizationProfile, userProfile: UserProfile? = null) {
        val isRtl = isRtl()
        var currentY = marginTop
        
        // 1. Top Accent Bar
        canvas.drawRect(20f, 20f, pageWidth - 20f, 35f, paintAccent)
        currentY += 15f

        // 2. Branding (Logo removed per professional request)
        val orgName = userProfile?.organization?.ifEmpty { profile.organizationName } ?: profile.organizationName
        val engineerTitle = userProfile?.specialization?.ifEmpty { context.getString(R.string.rep_label_eng_professional) } ?: context.getString(R.string.rep_label_eng_professional)
        val licenseNo = userProfile?.licenseNumber?.ifEmpty { "" } ?: ""

        val orgPaint = Paint(paintHeaderValue).apply { 
            textSize = 14f 
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val orgX = if (isRtl) pageWidth - marginRight - 20f else marginLeft + 20f
        canvas.drawText(orgName.uppercase(), orgX, currentY + 25, orgPaint)
        
        val subOrgPaint = Paint(paintHeaderLabel).apply { 
            textSize = 8.5f 
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText("$engineerTitle ${if(licenseNo.isNotEmpty()) "• ${context.getString(R.string.rep_label_license)}: $licenseNo" else ""}", orgX, currentY + 38, subOrgPaint)

        // 3. Document Title (Centered)
        canvas.drawText(context.getString(R.string.app_name).uppercase() + " LABORATORY", pageWidth / 2f, currentY + 65, paintTitle)
        val subTitlePaint = Paint(paintTitle).apply { textSize = 13f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); color = Color.parseColor("#5D4037") }
        canvas.drawText(title.uppercase(), pageWidth / 2f, currentY + 85, subTitlePaint)
        
        currentY += 95
        
        // 4. Information Grid (Modern Table)
        val tableStartX = marginLeft
        val tableEndX = pageWidth - marginRight
        val tableTopY = currentY
        val rowHeight = 22f
        val numRows = 5
        val tableBottomY = tableTopY + (numRows * rowHeight)
        val col2X = tableStartX + contentWidth * 0.5f
        
        val paintTableBg = Paint().apply { color = Color.parseColor("#F5F5F5"); style = Paint.Style.FILL }
        canvas.drawRect(tableStartX, tableTopY, tableEndX, tableBottomY, paintTableBg)

        for (i in 0..numRows) {
            canvas.drawLine(tableStartX, tableTopY + i * rowHeight, tableEndX, tableTopY + i * rowHeight, paintLine)
        }
        canvas.drawLine(tableStartX, tableTopY, tableStartX, tableBottomY, paintLine)
        canvas.drawLine(col2X, tableTopY, col2X, tableBottomY, paintLine)
        canvas.drawLine(tableEndX, tableTopY, tableEndX, tableBottomY, paintLine)
        
        var rowY = tableTopY
        val padding = 8f
        
        val finalProjectName = testInfo.projectName.ifEmpty { project.projectName }
        val finalClientName = testInfo.clientName.ifEmpty { project.clientName ?: "" }
        val finalLocation = testInfo.location.ifEmpty { project.location ?: "" }
        val finalBoreholeNo = testInfo.boreholeNo.ifEmpty { borehole.boreholeName }

        if (isRtl) {
            // RTL Layout for Grid
            drawLabelValue(canvas, context.getString(R.string.rep_label_project_name), finalProjectName, col2X - padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_no), testInfo.sampleNo, tableEndX - padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_client), finalClientName, col2X - padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_location_bh), "$finalLocation / $finalBoreholeNo", tableEndX - padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_consultant), testInfo.consultant.ifEmpty { "N/A" }, col2X - padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_depth), testInfo.depth, tableEndX - padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_contractor), testInfo.contractor.ifEmpty { "N/A" }, col2X - padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_desc), testInfo.sampleDescription, tableEndX - padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_test_date), testInfo.testDate, col2X - padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_report_date), getCurrentDate(), tableEndX - padding, rowY)
        } else {
            // LTR Layout for Grid
            drawLabelValue(canvas, context.getString(R.string.rep_label_project_name), finalProjectName, tableStartX + padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_no), testInfo.sampleNo, col2X + padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_client), finalClientName, tableStartX + padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_location_bh), "$finalLocation / $finalBoreholeNo", col2X + padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_consultant), testInfo.consultant.ifEmpty { "N/A" }, tableStartX + padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_depth), testInfo.depth, col2X + padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_contractor), testInfo.contractor.ifEmpty { "N/A" }, tableStartX + padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_sample_desc), testInfo.sampleDescription, col2X + padding, rowY)
            rowY += rowHeight
            drawLabelValue(canvas, context.getString(R.string.rep_label_test_date), testInfo.testDate, tableStartX + padding, rowY)
            drawLabelValue(canvas, context.getString(R.string.rep_label_report_date), getCurrentDate(), col2X + padding, rowY)
        }
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String?, x: Float, y: Float, labelPaint: Paint = paintHeaderLabel, valuePaint: Paint = paintHeaderValue) {
        val isRtl = isRtl()
        val currentLabelPaint = Paint(labelPaint).apply { textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT }
        val currentValuePaint = Paint(valuePaint).apply { textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT }
        c.drawText(label, x, y + 8f, currentLabelPaint)
        c.drawText(value ?: "-", x, y + 17f, currentValuePaint)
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

        fun drawSigBlock(xCenter: Float, roleResId: Int, name: String) {
            canvas.drawText(context.getString(roleResId), xCenter, sigCenterY - 25f, paintRole)
            if (name.isNotEmpty()) {
                canvas.drawText(name, xCenter, sigCenterY - 5f, paintName)
            }
            val lineY = sigCenterY + 5f
            canvas.drawLine(xCenter - 50f, lineY, xCenter + 50f, lineY, paintSigLine)
            canvas.drawText("${context.getString(R.string.rep_label_date_sig)}:  ___ / ___ / ______", xCenter, lineY + 15f, paintDate)
        }

        val x1 = marginLeft + (sectionWidth / 2)
        drawSigBlock(x1, R.string.rep_label_tested_by, testInfo.testedBy)

        val x2 = marginLeft + sectionWidth + (sectionWidth / 2)
        drawSigBlock(x2, R.string.rep_label_checked_by, testInfo.checkedBy)

        val x3 = marginLeft + (sectionWidth * 2) + (sectionWidth / 2)
        drawSigBlock(x3, R.string.rep_label_approved_by, "")

        val bottomY = pageHeight - marginBottom + 5f
        val paintBottom = Paint().apply {
            color = Color.GRAY
            textSize = 8f
            isAntiAlias = true
        }
        
        paintBottom.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_label_generated_by), marginLeft, bottomY, paintBottom)
        
        paintBottom.textAlign = Paint.Align.RIGHT
        canvas.drawText(context.getString(R.string.rep_label_page_format, pageNum, totalPages), pageWidth - marginRight, bottomY, paintBottom)
    }

    private fun getCurrentDate(): String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
}
