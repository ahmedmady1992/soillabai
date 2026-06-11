package com.example.soillab.asphalt.reporting

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.asphalt.common.AsphaltGmmSpecimen
import com.example.soillab.asphalt.common.AsphaltSuperpaveTest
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
class SuperpavePdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generate(
        project: Project,
        borehole: Borehole,
        test: AsphaltSuperpaveTest,
        gmmSpecimens: List<AsphaltGmmSpecimen>,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val page1 = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        pdfEngine.drawPageInfrastructure(page1.canvas, project, borehole, test.testInfo, "SUPERPAVE QUALITY CONTROL (Gmm/SGC)", 1, 2, profile, userProfile)
        
        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }

        var y = 265f
        page1.canvas.drawText("1. THEORETICAL MAX GRAVITY (Gmm) - ASTM D2041", 50f, y, boldPaint); y += 25f
        gmmSpecimens.forEach { s ->
            page1.canvas.drawText("Sample ${s.sampleIndex}: WeightInAir=${s.weightInAir}g, Gmm=${String.format(Locale.US, "%.3f", s.gmmCalculated)}", 55f, y, paint); y += 15f
        }
        page1.canvas.drawText("AVERAGE Gmm: ${String.format(Locale.US, "%.3f", test.gmm)}", 55f, y + 10f, boldPaint)
        document.finishPage(page1)

        val page2 = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 2).create())
        pdfEngine.drawPageInfrastructure(page2.canvas, project, borehole, test.testInfo, "SUPERPAVE GYRATORY COMPACTION", 2, 2, profile, userProfile)
        y = 265f; page2.canvas.drawText("2. COMPACTION DATA (AASHTO T312)", 50f, y, boldPaint); y += 25f
        val points = listOf(test.nInitial, test.nDesign, test.nMax)
        points.forEach { n ->
            val p = test.heights.find { it.gyration == n }
            page2.canvas.drawText("N = $n: Height = ${p?.heightMm ?: "--"} mm, %Gmm = ${String.format(Locale.US, "%.1f %%", p?.percentGmm ?: 0.0)}", 55f, y, paint); y += 18f
        }
        document.finishPage(page2)
        document.writeTo(FileOutputStream(file)); document.close()
    }
}
