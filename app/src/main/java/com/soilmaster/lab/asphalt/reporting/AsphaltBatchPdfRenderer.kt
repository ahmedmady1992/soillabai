package com.soilmaster.lab.asphalt.reporting

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.soilmaster.lab.asphalt.batching.AsphaltBatchFractionTest
import com.soilmaster.lab.data.UserProfile
import com.soilmaster.lab.project.Borehole
import com.soilmaster.lab.project.Project
import com.soilmaster.lab.reports.engine.PdfReportEngine
import com.soilmaster.lab.reports.settings.OrganizationProfile
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AsphaltBatchPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generate(
        project: Project,
        borehole: Borehole,
        test: AsphaltBatchFractionTest,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        pdfEngine.drawPageInfrastructure(
            canvas, project, borehole, test.testInfo,
            "ASPHALT BATCH & SIEVE FRACTIONS REPORT", 1, 1, profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 9f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isFakeBoldText = true }
        val titlePaint = Paint().apply { color = Color.rgb(33, 33, 33); textSize = 11f; isFakeBoldText = true }

        var y = 265f

        // Section 1: Specimen Batch Summary
        canvas.drawText("1. SPECIMEN BATCH PARAMETERS", 50f, y, titlePaint); y += 18f

        val totalBatchWeightG = test.singleSpecimenWeightG * test.numberOfSpecimens
        val totalBitumenG = totalBatchWeightG * (test.bitumenPercent / 100.0)
        val totalAggregateG = totalBatchWeightG - totalBitumenG

        val paramBoxHeight = 55f
        canvas.drawRect(50f, y, 545f, y + paramBoxHeight, Paint().apply { color = Color.rgb(245, 245, 245) })

        canvas.drawText("Preset Type:", 60f, y + 18f, boldPaint)
        canvas.drawText(test.presetType.replace("_", " "), 140f, y + 18f, paint)

        canvas.drawText("Single Mold Wt:", 260f, y + 18f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f g", test.singleSpecimenWeightG), 350f, y + 18f, paint)

        canvas.drawText("No. Molds:", 430f, y + 18f, boldPaint)
        canvas.drawText("${test.numberOfSpecimens}", 490f, y + 18f, paint)

        canvas.drawText("Bitumen %:", 60f, y + 38f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", test.bitumenPercent), 140f, y + 38f, paint)

        canvas.drawText("Aggregate Wt:", 260f, y + 38f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f g", totalAggregateG), 350f, y + 38f, paint)

        canvas.drawText("Bitumen Wt:", 430f, y + 38f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f g", totalBitumenG), 490f, y + 38f, paint)

        y += paramBoxHeight + 25f

        // Section 2: Sieve Fraction Table
        canvas.drawText("2. SIEVE FRACTIONS & CUMULATIVE SCALE WEIGHING TABLE", 50f, y, titlePaint); y += 18f

        // Table Header
        canvas.drawRect(50f, y, 545f, y + 20f, Paint().apply { color = Color.rgb(33, 33, 33) })
        val headerTextPaint = Paint().apply { color = Color.WHITE; textSize = 8.5f; isFakeBoldText = true }

        canvas.drawText("Sieve", 55f, y + 14f, headerTextPaint)
        canvas.drawText("% Retained", 140f, y + 14f, headerTextPaint)
        canvas.drawText("1 Mold Wt (g)", 230f, y + 14f, headerTextPaint)
        canvas.drawText("Total Wt (g)", 330f, y + 14f, headerTextPaint)
        canvas.drawText("Cumul. Scale Wt (g)", 425f, y + 14f, headerTextPaint)

        y += 20f

        var runCumulG = 0.0
        val altPaint = Paint().apply { color = Color.rgb(250, 250, 250) }

        test.fractions.forEachIndexed { idx, frac ->
            if (idx % 2 == 1) {
                canvas.drawRect(50f, y, 545f, y + 16f, altPaint)
            }
            runCumulG += frac.totalBatchCumulativeWeightG

            canvas.drawText(frac.sieveName, 55f, y + 12f, paint)
            canvas.drawText(String.format(Locale.US, "%.2f %%", frac.percentRetained), 140f, y + 12f, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", frac.individualWeightG), 230f, y + 12f, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", frac.individualWeightG * test.numberOfSpecimens), 330f, y + 12f, paint)
            canvas.drawText(String.format(Locale.US, "%.1f", frac.totalBatchCumulativeWeightG), 425f, y + 12f, boldPaint)

            y += 16f
        }

        // Table Total Row
        canvas.drawRect(50f, y, 545f, y + 20f, Paint().apply { color = Color.rgb(230, 230, 230) })
        val totalRet = test.fractions.sumOf { it.percentRetained }
        canvas.drawText("TOTAL AGGREGATE", 55f, y + 14f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f %%", totalRet), 140f, y + 14f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f g", totalAggregateG / test.numberOfSpecimens), 230f, y + 14f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f g", totalAggregateG), 330f, y + 14f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f g", totalAggregateG), 425f, y + 14f, boldPaint)

        y += 35f

        // Notes section if present
        if (test.notes.isNotBlank()) {
            canvas.drawText("NOTES & OBSERVATIONS:", 50f, y, titlePaint); y += 15f
            canvas.drawText(test.notes, 55f, y, paint)
        }

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
    }
}
