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
class MarshallTestPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generate(
        project: Project,
        borehole: Borehole,
        test: AsphaltMarshallTest,
        specimens: List<MarshallSpecimenEntity>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        pdfEngine.drawPageInfrastructure(canvas, project, borehole, test.testInfo, "DAILY MARSHALL QUALITY CONTROL REPORT", 1, 1, profile, userProfile)
        
        val paint = Paint().apply { color = Color.BLACK; textSize = 9f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isFakeBoldText = true }

        var y = 265f
        
        // --- TOP BLOCK: MIX CONSTANTS ---
        canvas.drawRect(50f, y, 545f, y + 15f, Paint().apply { color = Color.rgb(240, 248, 255) })
        canvas.drawText("A. % Bitumen (By Wt. Total Mix):", 55f, y + 11f, paint)
        canvas.drawText("${test.asphaltContent}%", 200f, y + 11f, boldPaint)
        canvas.drawText("Y. % Aggregate (By Wt. Total Mix):", 300f, y + 11f, paint)
        canvas.drawText("${String.format(Locale.US, "%.2f", 100.0 - test.asphaltContent)}%", 480f, y + 11f, boldPaint)
        y += 25f

        // --- SPECIMEN TABLE (Horizontal like spreadsheet) ---
        canvas.drawRect(50f, y, 545f, y + 15f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("B. Specimen No.", 55f, y + 11f, boldPaint)
        for (i in 1..6) canvas.drawText(i.toString(), 180f + ((i-1) * 50f), y + 11f, boldPaint)
        canvas.drawText("AVE", 500f, y + 11f, boldPaint)
        y += 15f

        val sorted = specimens.sortedBy { it.specimenIndex }
        fun drawRow(label: String, values: List<Double>, avg: Double?, isSpGr: Boolean = false) {
            canvas.drawText(label, 55f, y + 10f, paint)
            values.forEachIndexed { i, v ->
                if (v > 0) canvas.drawText(String.format(Locale.US, if(isSpGr) "%.3f" else "%.1f", v), 180f + (i * 50f), y + 10f, paint)
            }
            if (avg != null && avg > 0) canvas.drawText(String.format(Locale.US, if(isSpGr) "%.3f" else "%.1f", avg), 500f, y + 10f, boldPaint)
            canvas.drawLine(50f, y + 13f, 545f, y + 13f, Paint().apply { color = Color.LTGRAY; strokeWidth = 0.5f })
            y += 13f
        }

        drawRow("C1. Wt. In Air Dry (gm)", sorted.map { it.weightInAir }, null)
        drawRow("C2. S.S.D. Wt.", sorted.map { it.weightSSD }, null)
        drawRow("D. Wt in Water", sorted.map { it.weightInWater }, null)
        drawRow("E. Volume (cc)", sorted.map { it.weightSSD - it.weightInWater }, null)
        
        val spGrs = sorted.map { val vol = it.weightSSD - it.weightInWater; if(vol > 0) it.weightInAir / vol else 0.0 }
        val avgGmb = spGrs.filter { it > 0 }.average().let { if(it.isNaN()) 0.0 else it }
        drawRow("F. Sp. Gr. (Gmb)", spGrs, avgGmb, true)

        y += 10f
        val gmm = if (test.gmmOverride > 0) test.gmmOverride else 2.505
        val res = AsphaltVolumetricLogic.calculateDetailedVolumetrics(avgGmb, gmm, test.gsb, test.gb, test.asphaltContent)
        
        // --- SUMMARY RESULTS ---
        canvas.drawText("H. Max. Sp. Gr. (Gmm) - Rice", 55f, y + 10f, paint)
        canvas.drawText(String.format(Locale.US, "%.3f", gmm), 400f, y + 10f, boldPaint); y += 12f
        canvas.drawText("L. % Air Voids (VTM)", 55f, y + 10f, paint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", res.vtm), 400f, y + 10f, boldPaint); y += 12f
        canvas.drawText("M. % Voids in Agg. (VMA)", 55f, y + 10f, paint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", res.vma), 400f, y + 10f, boldPaint); y += 12f
        canvas.drawText("N. % Voids Filled (VFA)", 55f, y + 10f, paint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", res.vfa), 400f, y + 10f, boldPaint); y += 20f

        // --- STABILITY & FLOW ---
        canvas.drawText("O. Stability (Dial) KN", 55f, y + 10f, paint)
        sorted.forEachIndexed { i, s -> if(s.stabilityRaw > 0) canvas.drawText(String.format(Locale.US, "%.2f", s.stabilityRaw), 180f + (i*50f), y + 10f, paint) }
        y += 13f
        val avgStabKn = sorted.filter { it.stabilityRaw > 0 }.map { it.stabilityRaw }.average().let { if(it.isNaN()) 0.0 else it }
        canvas.drawText("S. Stability (Corrected) Kg", 55f, y + 10f, paint)
        sorted.forEachIndexed { i, s -> if(s.stabilityRaw > 0) canvas.drawText(String.format(Locale.US, "%.0f", s.stabilityRaw * test.dialFactor), 180f + (i*50f), y + 10f, paint) }
        y += 13f
        canvas.drawText("T. Average Stability Kg", 55f, y + 10f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.0f", avgStabKn * test.dialFactor), 400f, y + 10f, boldPaint); y += 15f

        canvas.drawText("U. Flow (mm)", 55f, y + 10f, paint)
        sorted.forEachIndexed { i, s -> if(s.flowRaw > 0) canvas.drawText(String.format(Locale.US, "%.1f", s.flowRaw), 180f + (i*50f), y + 10f, paint) }
        val avgFlow = sorted.filter { it.flowRaw > 0 }.map { it.flowRaw }.average().let { if(it.isNaN()) 0.0 else it }
        y += 13f
        canvas.drawText("V. Average Flow (mm)", 55f, y + 10f, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f", avgFlow), 400f, y + 10f, boldPaint)

        y += 30f
        val footPaint = Paint().apply { color = Color.BLACK; textSize = 9f; isFakeBoldText = true }
        canvas.drawText("Gsb: ${String.format(Locale.US,"%.3f", test.gsb)}", 60f, y, footPaint)
        canvas.drawText("Gb: ${String.format(Locale.US,"%.3f", test.gb)}", 60f, y + 15f, footPaint)
        canvas.drawText("Gse: ${String.format(Locale.US,"%.3f", res.gse)}", 200f, y, footPaint)
        canvas.drawText("Pbe: ${String.format(Locale.US,"%.3f %%", res.pbe)}", 200f, y + 15f, footPaint)

        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }
}
