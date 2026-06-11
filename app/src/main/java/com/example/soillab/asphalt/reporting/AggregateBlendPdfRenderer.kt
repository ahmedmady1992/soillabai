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
class AggregateBlendPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generate(
        project: Project,
        borehole: Borehole,
        test: AsphaltAggregateBlendTest,
        bins: List<AggregateBlendBin>,
        trials: List<AggregateBlendTrial>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        
        pdfEngine.drawPageInfrastructure(canvas, project, borehole, test.testInfo, "AVERAGE OF SPECIFIC GRAVITY", 1, 1, profile, userProfile)

        val paint = Paint().apply { color = Color.BLACK; textSize = 9f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isFakeBoldText = true }
        
        var y = 240f
        
        // --- Render Each Bin in vertical blocks ---
        bins.forEach { bin ->
            if (y > 700) { // New page if near bottom
                document.finishPage(page)
                // In a production app, we'd handle pagination better here
            }
            
            // Header Row for Bin
            canvas.drawRect(50f, y, 545f, y + 15f, Paint().apply { color = Color.rgb(255, 255, 224) }) // Light Yellow
            canvas.drawText("SIZE OF AGGREGATE :", 55f, y + 11f, boldPaint)
            canvas.drawText(bin.binName, 180f, y + 11f, boldPaint)
            canvas.drawText("% OF BLENDING", 300f, y + 11f, boldPaint)
            canvas.drawText(bin.blendPercentage.toString(), 480f, y + 11f, boldPaint)
            y += 15f
            
            // Trial Numbers
            canvas.drawText("TRIAL #", 55f, y + 11f, boldPaint)
            canvas.drawText("1", 200f, y + 11f, paint)
            canvas.drawText("2", 300f, y + 11f, paint)
            canvas.drawText("3", 400f, y + 11f, paint)
            canvas.drawText("AVE", 500f, y + 11f, boldPaint)
            y += 15f
            
            val binTrials = trials.filter { it.binId == bin.binId }.sortedBy { it.trialIndex }
            
            // Row 1: Gsb OD
            drawDataRow(canvas, "Bulk Specific gravity ( OD )", binTrials.map { it.gsbOd }, bin.avgGsbOd, 55f, y, paint, boldPaint)
            y += 12f
            // Row 2: Gsb SSD
            drawDataRow(canvas, "Bulk Specific gravity ( SSD )", binTrials.map { it.gsbSsd }, bin.avgGsbSsd, 55f, y, paint, boldPaint)
            y += 12f
            // Row 3: Gsa
            drawDataRow(canvas, "Apparent Specific gravity", binTrials.map { it.gsa }, bin.avgGsa, 55f, y, paint, boldPaint)
            y += 12f
            // Row 4: Abs
            drawDataRow(canvas, "Absorption in %", binTrials.map { it.absorption }, bin.avgAbs, 55f, y, paint, boldPaint)
            y += 25f // Gap between bins
        }

        // --- FINAL COMBINED TABLE ---
        y += 10f
        val combinedBoxPaint = Paint().apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 1f }
        canvas.drawRect(250f, y, 545f, y + 80f, combinedBoxPaint)
        
        val footerLabels = listOf(
            "COMBIND BULK .O.D. SPE.GRAVITY" to test.combinedGsbOd,
            "COMBIND BULK .S.SD. SPE.GRAVITY" to test.combinedGsbSsd,
            "COMBIND APPARENT SPE.GRAVITY" to test.combinedGsa,
            "COMBIND ABSORRPTION" to test.combinedAbs
        )
        
        var fy = y + 15f
        footerLabels.forEach { (label, value) ->
            canvas.drawText(label, 260f, fy, boldPaint)
            canvas.drawText(String.format(Locale.US, "%.3f", value), 480f, fy, boldPaint)
            fy += 18f
        }

        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }

    private fun drawDataRow(canvas: android.graphics.Canvas, label: String, values: List<Double>, ave: Double, x: Float, y: Float, paint: Paint, boldPaint: Paint) {
        canvas.drawText(label, x, y + 9f, paint)
        values.forEachIndexed { i, v ->
            if (v > 0) canvas.drawText(String.format(Locale.US, "%.3f", v), x + 145f + (i * 100f), y + 9f, paint)
        }
        if (ave > 0) canvas.drawText(String.format(Locale.US, "%.3f", ave), x + 445f, y + 9f, boldPaint)
        canvas.drawLine(x - 5f, y + 12f, 545f, y + 12f, Paint().apply { color = Color.LTGRAY; strokeWidth = 0.5f })
    }
}
