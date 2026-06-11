package com.example.soillab.asphalt.reporting

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.asphalt.common.*
import com.example.soillab.data.UserProfile
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExtractionPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generate(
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
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        pdfEngine.drawPageInfrastructure(canvas, project, borehole, test.testInfo, "BITUMEN EXTRACTION & GRADATION REPORT", 1, 1, profile, userProfile)

        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }

        var y = 265f
        canvas.drawText("1. BITUMEN CONTENT ANALYSIS", 50f, y, boldPaint); y += 20f
        canvas.drawText("Extraction Method: ${test.extractionMethod}", 55f, y, paint); y += 15f
        canvas.drawText("Basis: ${if(test.useAggregateBasis) "Aggregate Basis" else "Total Mix Basis"}", 55f, y, paint); y += 25f
        
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Parameter", 55f, y, boldPaint); canvas.drawText("Weight (g)", 450f, y, boldPaint); y += 20f
        
        val rows = if (test.extractionMethod == "Ignition Oven") {
            listOf("Initial Mix Weight" to test.initialSampleWeight, "Final Aggregate Weight" to test.dryAggregateWeight, "Calibration Factor (%)" to test.calibrationFactor)
        } else {
            listOf("Initial Sample Weight (W1)" to test.initialSampleWeight, "Dry Aggregate Weight (W2)" to test.dryAggregateWeight, "Filler in Filter (W3)" to test.filterWeight, "Moisture Weight" to test.waterWeight)
        }
        rows.forEach { (label, value) ->
            canvas.drawText(label, 55f, y, paint); canvas.drawText(String.format(Locale.US, "%.1f", value), 450f, y, paint); y += 15f
        }
        
        y += 20f
        val isPassing = Math.abs(test.bitumenContentCalculated - test.targetPb) <= test.tolerance
        canvas.drawRect(120f, y, 475f, y + 40f, Paint().apply { color = if(isPassing) Color.rgb(240, 255, 240) else Color.rgb(255, 240, 240) })
        canvas.drawText("FINAL BITUMEN CONTENT: ${String.format(Locale.US, "%.2f %%", test.bitumenContentCalculated)}", 150f, y + 25f, Paint(boldPaint).apply { textSize = 12f; color = if(isPassing) Color.rgb(0, 128, 0) else Color.RED })

        if (sieving != null) {
            y += 70f; canvas.drawText("2. EXTRACTED AGGREGATE GRADATION (ASTM C136)", 50f, y, boldPaint); y += 25f
            canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
            canvas.drawText("Sieve Size", 55f, y, boldPaint); canvas.drawText("Retained (g)", 180f, y, boldPaint); canvas.drawText("Passing (%)", 320f, y, boldPaint); y += 20f
            var cumulative = 0.0; val totalW = sieving.initialDryWeight
            sieveEntries.sortedByDescending { it.sieveSizeMm }.forEach { entry ->
                cumulative += entry.retainedWeight; val passing = if(totalW > 0) ((totalW - cumulative) / totalW) * 100.0 else 100.0
                canvas.drawText(entry.sieveName, 55f, y, paint); canvas.drawText(String.format(Locale.US, "%.1f", entry.retainedWeight), 180f, y, paint); canvas.drawText(String.format(Locale.US, "%.1f", passing), 320f, y, paint); y += 15f
            }
        }

        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }
}
