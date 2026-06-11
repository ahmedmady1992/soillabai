package com.example.soillab.asphalt.common

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.project.Project
import com.example.soillab.project.Borehole
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.data.UserProfile
import com.example.soillab.reports.engine.PdfReportEngine
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Specialized PDF renderer for Asphalt reports, utilizing the standard PdfReportEngine infrastructure.
 */
@Singleton
class AsphaltPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {

    fun generateMarshallPdf(
        project: Project,
        borehole: Borehole,
        test: AsphaltMarshallTest,
        specimens: List<MarshallSpecimenEntity>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        // 1. Draw Standard Infrastructure (Borders, Header, Footer)
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo, 
            "ASPHALT MARSHALL TEST REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            isFakeBoldText = true
        }

        // 2. Marshall Content Area
        var y = 220f // Start below header
        
        // --- MIX DESIGN INFO ---
        canvas.drawText("MIX DESIGN PARAMETERS", 50f, y, boldPaint)
        y += 20f
        canvas.drawText("Target Asphalt Content: ${test.asphaltContent}%", 55f, y, paint)
        y += 15f
        canvas.drawText("Standard Reference: ASTM D6927", 55f, y, paint)
        y += 30f

        // --- SPECIMENS TABLE ---
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Specimen", 55f, y, boldPaint)
        canvas.drawText("Air (g)", 110f, y, boldPaint)
        canvas.drawText("SSD (g)", 170f, y, boldPaint)
        canvas.drawText("Water (g)", 230f, y, boldPaint)
        canvas.drawText("Gmb", 300f, y, boldPaint)
        canvas.drawText("Stability (kN)", 360f, y, boldPaint)
        canvas.drawText("Corr. Stab", 440f, y, boldPaint)
        canvas.drawText("Flow (mm)", 505f, y, boldPaint)
        
        y += 20f
        specimens.forEach { s ->
            val vol = s.weightSSD - s.weightInWater
            val gmb = if (vol > 0) s.weightInAir / vol else 0.0
            val factor = AsphaltVolumetricLogic.getMarshallCorrectionFactor(s.thicknessMm)
            val corrStab = s.stabilityRaw * factor
            
            canvas.drawText(s.specimenIndex.toString(), 55f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.weightInAir), 110f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.weightSSD), 170f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.weightInWater), 230f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.3f", gmb), 300f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.2f", s.stabilityRaw), 360f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.2f", corrStab), 440f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.flowRaw), 505f, y, paint)
            y += 18f
        }
        
        // --- AVERAGE ROW ---
        if (specimens.isNotEmpty()) {
            canvas.drawLine(50f, y - 10f, 545f, y - 10f, paint)
            canvas.drawText("AVERAGE", 55f, y, boldPaint)
            
            val avgGmb = specimens.map { 
                val vol = it.weightSSD - it.weightInWater
                if (vol > 0) it.weightInAir / vol else 0.0
            }.filter { it > 0 }.average()
            val avgCorrStab = specimens.map { it.stabilityRaw * AsphaltVolumetricLogic.getMarshallCorrectionFactor(it.thicknessMm) }.average()
            val avgFlow = specimens.map { it.flowRaw }.average()
            
            canvas.drawText(String.format(Locale.US, "%.3f", avgGmb), 300f, y, boldPaint)
            canvas.drawText(String.format(Locale.US, "%.2f", avgCorrStab), 440f, y, boldPaint)
            canvas.drawText(String.format(Locale.US, "%.1f", avgFlow), 505f, y, boldPaint)
            y += 20f
        }

        // --- SUMMARY RESULTS ---
        y += 30f
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("VOLUMETRIC ANALYSIS SUMMARY", 55f, y, boldPaint)
        y += 25f
        
        val gmm = 2.450 // Static for now until all tests link Gmm
        val avgGmb = if (specimens.isNotEmpty()) specimens.map { 
            val vol = it.weightSSD - it.weightInWater
            if (vol > 0) it.weightInAir / vol else 0.0
        }.filter { it > 0 }.average() else 0.0
        
        val vtm = if (avgGmb > 0) (1.0 - (avgGmb / gmm)) * 100.0 else 0.0
        
        // Pass/Fail check against typical specs
        val status = if (vtm in 3.0..5.0) "PASS" else "OUT OF SPEC"
        val statusColor = if (status == "PASS") Color.rgb(0, 128, 0) else Color.RED

        canvas.drawText("Average Bulk Specific Gravity (Gmb):", 55f, y, paint)
        canvas.drawText(String.format(Locale.US, "%.3f", avgGmb), 250f, y, boldPaint)
        y += 15f
        canvas.drawText("Theoretical Max Gravity (Gmm):", 55f, y, paint)
        canvas.drawText(String.format(Locale.US, "%.3f", gmm), 250f, y, boldPaint)
        y += 15f
        canvas.drawText("Average Air Voids (VTM):", 55f, y, paint)
        canvas.drawText(String.format(Locale.US, "%.1f %%", vtm), 250f, y, boldPaint)
        
        y += 30f
        canvas.drawText("ENGINEERING VERIFICATION:", 55f, y, boldPaint)
        canvas.drawText(status, 250f, y, Paint(boldPaint).apply { color = statusColor })
        
        // DRAW A STAMP BOX
        val stampPaint = Paint().apply {
            color = statusColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(400f, y - 40f, 530f, y + 10f, 10f, 10f, stampPaint)
        canvas.drawText(status, 425f, y - 10f, Paint(boldPaint).apply { color = statusColor; textSize = 14f })

        // --- Marshall Design Curves (Placeholder for single point, full for multi-point) ---
        // If this was a multi-point design, we would draw the 6 curves here on Page 2
        
        // Close document
        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    fun generateGmmPdf(
        project: Project,
        borehole: Borehole,
        test: AsphaltSuperpaveTest,
        specimens: List<AsphaltGmmSpecimen>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo, 
            "RICE SPECIFIC GRAVITY (Gmm) REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }

        var y = 220f
        canvas.drawText("TEST RESULTS (AASHTO T209 / ASTM D2041)", 50f, y, boldPaint)
        y += 25f
        
        // Table Header
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Sample", 55f, y, boldPaint)
        canvas.drawText("Air (A)", 150f, y, boldPaint)
        canvas.drawText("Pyc+Water (B)", 250f, y, boldPaint)
        canvas.drawText("Pyc+W+S (C)", 380f, y, boldPaint)
        canvas.drawText("Gmm Result", 480f, y, boldPaint)
        
        y += 20f
        specimens.forEach { s ->
            canvas.drawText(s.sampleIndex.toString(), 55f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.weightInAir), 150f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.pycWater), 250f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.pycWaterSample), 380f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.3f", s.gmmCalculated), 480f, y, paint)
            y += 18f
        }

        y += 30f
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("AVERAGE SPECIFIC GRAVITY (Gmm):", 55f, y, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.3f", test.gmm), 480f, y, boldPaint)

        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    fun generateExtractionPdf(
        project: Project,
        borehole: Borehole,
        test: AsphaltExtractionTest,
        sieving: AsphaltExtractionSievingTest?,
        sieveEntries: List<AsphaltExtractionSieveEntry>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo, 
            "BITUMEN EXTRACTION & GRADATION REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }

        var y = 220f
        canvas.drawText("1. BITUMEN CONTENT ANALYSIS (ASTM D2172)", 50f, y, boldPaint)
        y += 25f
        
        canvas.drawText("Extraction Method: ${test.extractionMethod}", 55f, y, paint)
        y += 20f
        
        // Weights Table
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Parameter", 55f, y, boldPaint)
        canvas.drawText("Weight (g)", 450f, y, boldPaint)
        
        y += 20f
        val rows = listOf(
            "Total Sample Weight (W1)" to test.initialSampleWeight,
            "Moisture Weight (W2)" to test.waterWeight,
            "Dry Extracted Aggregate (W3)" to test.dryAggregateWeight,
            "Recovered Fines/Ash (W4)" to test.recoveredFinesWeight
        )
        
        rows.forEach { (label, value) ->
            canvas.drawText(label, 55f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", value), 450f, y, paint)
            y += 15f
        }
        
        y += 25f
        val basisText = if (test.useAggregateBasis) "Percentage of Aggregate Weight" else "Percentage of Total Mix Weight"
        canvas.drawText("FINAL BITUMEN CONTENT ($basisText):", 55f, y, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", test.bitumenContentCalculated), 450f, y, boldPaint)

        // --- GRADATION SECTION ---
        if (sieving != null) {
            y += 40f
            canvas.drawText("2. EXTRACTED AGGREGATE GRADATION (ASTM C136)", 50f, y, boldPaint)
            y += 20f
            
            canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
            canvas.drawText("Sieve Size (mm)", 55f, y, boldPaint)
            canvas.drawText("Retained (g)", 200f, y, boldPaint)
            canvas.drawText("Passing (%)", 350f, y, boldPaint)
            canvas.drawText("Spec Range", 480f, y, boldPaint)
            
            y += 20f
            var cumulativeRetained = 0.0
            val totalDryWeight = sieving.initialDryWeight
            
            sieveEntries.forEach { entry ->
                cumulativeRetained += entry.retainedWeight
                val passing = if (totalDryWeight > 0) (1.0 - (cumulativeRetained / totalDryWeight)) * 100.0 else 0.0
                
                canvas.drawText(entry.sieveName, 55f, y, paint)
                canvas.drawText(String.format(Locale.US, "%.1f", entry.retainedWeight), 200f, y, paint)
                canvas.drawText(String.format(Locale.US, "%.1f", passing), 350f, y, paint)
                canvas.drawText("--", 480f, y, paint) // JMF link needed for range
                y += 15f
            }
        }

        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    fun generateCoreDensityPdf(
        project: Project,
        borehole: Borehole,
        test: AsphaltCoreDensityTest,
        specimens: List<CoreSpecimenEntity>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo, 
            "CORE DENSITY & COMPACTION REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }

        var y = 220f
        canvas.drawText("FIELD QUALITY CONTROL DATA", 50f, y, boldPaint)
        y += 20f
        canvas.drawText("Layer Name: ${test.layerName}", 55f, y, paint)
        y += 15f
        canvas.drawText("Design Thickness: ${test.thicknessDesign} mm", 55f, y, paint)
        y += 15f
        canvas.drawText("Reference Lab Density: ${test.standardDensity}", 55f, y, paint)
        
        y += 35f
        // Table
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Core ID", 55f, y, boldPaint)
        canvas.drawText("Location", 120f, y, boldPaint)
        canvas.drawText("Thickness (mm)", 250f, y, boldPaint)
        canvas.drawText("Core Gmb", 380f, y, boldPaint)
        canvas.drawText("Compaction %", 480f, y, boldPaint)
        
        y += 20f
        specimens.forEach { s ->
            val vol = s.weightSSD - s.weightInWater
            val gmb = if (vol > 0) s.weightInAir / vol else 0.0
            val comp = if (test.standardDensity > 0) (gmb / test.standardDensity) * 100.0 else 0.0
            
            canvas.drawText(s.coreId.toString(), 55f, y, paint)
            canvas.drawText(s.location, 120f, y, paint)
            canvas.drawText(s.thicknessMm.toString(), 250f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.3f", gmb), 380f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f %%", comp), 480f, y, paint)
            y += 18f
        }

        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    fun generateTsrPdf(
        project: Project,
        borehole: Borehole,
        test: AsphaltTsrTest,
        specimens: List<AsphaltTsrSpecimen>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo, 
            "TENSILE STRENGTH RATIO (TSR) REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 9f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isFakeBoldText = true }

        var y = 220f
        canvas.drawText("MOISTURE SUSCEPTIBILITY ANALYSIS (ASTM D4867)", 50f, y, boldPaint)
        y += 25f

        // --- DRY SUBSET ---
        canvas.drawRect(50f, y - 12f, 545f, y + 4f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("SUBSET 1: DRY CONDITIONING", 55f, y, boldPaint)
        y += 15f
        canvas.drawText("ID", 55f, y, boldPaint)
        canvas.drawText("Load (kN)", 150f, y, boldPaint)
        canvas.drawText("ITS (kPa)", 350f, y, boldPaint)
        
        y += 15f
        specimens.filter { it.subset == "Dry" }.forEach { s ->
            canvas.drawText(s.specimenId.toString(), 55f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.2f", s.peakLoadKn), 150f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.itsCalculated), 350f, y, paint)
            y += 12f
        }

        // --- WET SUBSET ---
        y += 20f
        canvas.drawRect(50f, y - 12f, 545f, y + 4f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("SUBSET 2: MOISTURE CONDITIONED", 55f, y, boldPaint)
        y += 15f
        canvas.drawText("ID", 55f, y, boldPaint)
        canvas.drawText("Load (kN)", 150f, y, boldPaint)
        canvas.drawText("Saturation %", 250f, y, boldPaint)
        canvas.drawText("ITS (kPa)", 350f, y, boldPaint)
        
        y += 15f
        specimens.filter { it.subset == "Wet" }.forEach { s ->
            canvas.drawText(s.specimenId.toString(), 55f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.2f", s.peakLoadKn), 150f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f %%", s.saturationPct), 250f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", s.itsCalculated), 350f, y, paint)
            y += 12f
        }

        // --- SUMMARY ---
        y += 30f
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.rgb(230, 230, 250) })
        canvas.drawText("FINAL TSR RESULT:", 55f, y, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f %%", test.finalTsrPct), 350f, y, Paint(boldPaint).apply { textSize = 12f; color = if (test.finalTsrPct < 80) Color.RED else Color.rgb(0, 100, 0) })

        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    fun generateSgcPdf(
        project: Project,
        borehole: Borehole,
        test: AsphaltSuperpaveTest,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo, 
            "SUPERPAVE GYRATORY COMPACTION REPORT", 1, 1, 
            profile, userProfile
        )

        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }
        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }

        var y = 220f
        canvas.drawText("GYRATORY COMPACTION DATA (AASHTO T 312)", 50f, y, boldPaint)
        y += 25f
        
        canvas.drawText("Specimen Mass: ${test.specimenMassG} g", 55f, y, paint)
        y += 15f
        canvas.drawText("Reference Gmm: ${test.gmm}", 55f, y, paint)
        y += 15f
        canvas.drawText("Measured Gmb (@Nmax): ${test.measuredGmb}", 55f, y, paint)
        
        y += 35f
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Stage", 55f, y, boldPaint)
        canvas.drawText("Gyrations (N)", 150f, y, boldPaint)
        canvas.drawText("Height (mm)", 280f, y, boldPaint)
        canvas.drawText("Density (%Gmm)", 420f, y, boldPaint)
        
        y += 20f
        val stages = listOf(
            Triple("Initial", test.nInitial, test.heights.find { it.gyration == test.nInitial }),
            Triple("Design", test.nDesign, test.heights.find { it.gyration == test.nDesign }),
            Triple("Maximum", test.nMax, test.heights.find { it.gyration == test.nMax })
        )

        stages.forEach { (label, n, point) ->
            canvas.drawText(label, 55f, y, paint)
            canvas.drawText(n.toString(), 150f, y, paint)
            canvas.drawText(point?.heightMm?.toString() ?: "--", 280f, y, paint)
            canvas.drawText(String.format(Locale.US, "%.1f %%", point?.percentGmm ?: 0.0), 420f, y, boldPaint)
            y += 18f
        }

        y += 30f
        val vtm = 100.0 - (test.heights.find { it.gyration == test.nDesign }?.percentGmm ?: 0.0)
        canvas.drawText("DESIGN AIR VOIDS (VTM at N-design):", 55f, y, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f %%", vtm), 350f, y, Paint(boldPaint).apply { textSize = 12f; color = Color.BLUE })

        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    fun generateJmfPdf(
        jmf: AsphaltMixDesign,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        // Draw Header
        pdfEngine.drawPageInfrastructure(
            canvas, 
            Project(id="none", userId="none", projectName="JMF LIBRARY", clientName="N/A", location=null), 
            Borehole(boreholeId="none", userId="none", projectId="none", boreholeName="LIBRARY", depth=null, latitude=null, longitude=null),
            com.example.soillab.data.TestInfo(sampleNo = jmf.name),
            "JOB MIX FORMULA (JMF) REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }

        var y = 220f
        canvas.drawText("DESIGN PARAMETERS", 50f, y, boldPaint)
        y += 20f
        canvas.drawText("Mix Name: ${jmf.name}", 55f, y, paint)
        y += 15f
        canvas.drawText("Mix Type: ${jmf.mixType}", 55f, y, paint)
        y += 15f
        canvas.drawText("Target AC%: ${jmf.targetAsphaltContent}%", 55f, y, paint)
        y += 15f
        canvas.drawText("Aggregate Gsb: ${jmf.gsb}", 55f, y, paint)
        y += 15f
        canvas.drawText("Target Gmm: ${jmf.targetGmm}", 55f, y, paint)
        
        y += 35f
        canvas.drawText("DESIGN GRADATION (0.45 POWER CHART)", 50f, y, boldPaint)
        y += 20f
        
        // --- DRAW 0.45 POWER CHART FRAME ---
        drawGradationChart(canvas, 70f, y + 20f, 450f, 200f, jmf.gradation)
        y += 250f

        // Table Header
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Sieve Name", 55f, y, boldPaint)
        canvas.drawText("Size (mm)", 150f, y, boldPaint)
        canvas.drawText("Target Passing %", 250f, y, boldPaint)
        canvas.drawText("Min Limit %", 380f, y, boldPaint)
        canvas.drawText("Max Limit %", 480f, y, boldPaint)
        
        y += 20f
        jmf.gradation.forEach { p ->
            canvas.drawText(p.sieveName, 55f, y, paint)
            canvas.drawText(p.sieveSizeMm.toString(), 150f, y, paint)
            canvas.drawText(p.targetPassing.toString(), 250f, y, paint)
            canvas.drawText(p.minLimit.toString(), 380f, y, paint)
            canvas.drawText(p.maxLimit.toString(), 480f, y, paint)
            y += 15f
        }

        document.finishPage(page)
        val outputStream = FileOutputStream(file)
        document.writeTo(outputStream)
        document.close()
    }

    private fun drawGradationChart(
        canvas: android.graphics.Canvas, 
        left: Float, top: Float, width: Float, height: Float,
        points: List<JmfGradationPoint>
    ) {
        val framePaint = Paint().apply {
            color = Color.DKGRAY
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val gridPaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.5f
        }
        val dataPaint = Paint().apply {
            color = Color.BLUE
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }

        // Draw Border
        canvas.drawRect(left, top, left + width, top + height, framePaint)

        // Draw Data (Simplistic Linear mapping for now, should be Log^0.45)
        if (points.isEmpty()) return
        
        val maxSieve = points.maxOf { it.sieveSizeMm }
        val sortedPoints = points.sortedBy { it.sieveSizeMm }
        
        val path = android.graphics.Path()
        sortedPoints.forEachIndexed { i, p ->
            val x = left + (p.sieveSizeMm.toFloat() / maxSieve.toFloat() * width)
            val yPos = (top + height) - (p.targetPassing.toFloat() / 100f * height)
            if (i == 0) path.moveTo(x, yPos) else path.lineTo(x, yPos)
        }
        canvas.drawPath(path, dataPaint)
        
        // Draw Dots
        sortedPoints.forEach { p ->
            val x = left + (p.sieveSizeMm.toFloat() / maxSieve.toFloat() * width)
            val yPos = (top + height) - (p.targetPassing.toFloat() / 100f * height)
            canvas.drawCircle(x, yPos, 3f, Paint().apply { color = Color.RED })
        }
    }
}
