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
class AsphaltControlPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generateSprayRate(
        project: Project, borehole: Borehole, test: AsphaltSprayRateTest,
        trays: List<TraySpecimenEntity>, profile: OrganizationProfile,
        userProfile: UserProfile?, file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        pdfEngine.drawPageInfrastructure(page.canvas, project, borehole, test.testInfo, "BITUMINOUS SPRAY RATE REPORT", 1, 1, profile, userProfile)
        
        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }
        var y = 265f
        canvasDrawText(page.canvas, "TEST PARAMETERS", 50f, y, boldPaint); y += 20f
        canvasDrawText(page.canvas, "Binder Type: ${test.binderType}", 55f, y, paint); y += 15f
        canvasDrawText(page.canvas, "Target Rate: ${test.targetRate} kg/m²", 55f, y, paint); y += 35f
        
        var totalRate = 0.0
        trays.forEach { t ->
            val rate = AsphaltVolumetricLogic.calculateSprayRate(t.weightEmpty, t.weightFull, test.trayLengthCm, test.trayWidthCm)
            totalRate += rate
            canvasDrawText(page.canvas, "Tray ${t.trayId} (${t.position}): Empty=${t.weightEmpty}g, Full=${t.weightFull}g, Rate=${String.format(Locale.US, "%.3f", rate)}", 55f, y, paint); y += 15f
        }
        val avgRate = if(trays.isNotEmpty()) totalRate / trays.size else 0.0
        y += 20f; canvasDrawText(page.canvas, "AVERAGE SPRAY RATE: ${String.format(Locale.US, "%.3f kg/m²", avgRate)}", 55f, y, boldPaint)
        
        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }

    fun generateCoreDensity(
        project: Project, borehole: Borehole, test: AsphaltCoreDensityTest,
        specimens: List<CoreSpecimenEntity>, profile: OrganizationProfile,
        userProfile: UserProfile?, file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        pdfEngine.drawPageInfrastructure(page.canvas, project, borehole, test.testInfo, "CORE DENSITY REPORT", 1, 1, profile, userProfile)
        var y = 265f
        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }
        
        canvasDrawText(page.canvas, "LAYER: ${test.layerName}", 50f, y, boldPaint); y += 20f
        specimens.forEach { s ->
            val vol = s.weightSSD - s.weightInWater; val gmb = if (vol > 0) s.weightInAir / vol else 0.0
            val comp = if (test.standardDensity > 0) (gmb / test.standardDensity) * 100.0 else 0.0
            canvasDrawText(page.canvas, "Core ${s.coreId} (${s.location}): Thick=${s.thicknessMm}mm, Gmb=${String.format(Locale.US, "%.3f", gmb)}, Comp=${String.format(Locale.US, "%.1f%%", comp)}", 55f, y, paint); y += 15f
        }
        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }

    fun generateTsr(
        project: Project, borehole: Borehole, test: AsphaltTsrTest,
        specimens: List<AsphaltTsrSpecimen>, profile: OrganizationProfile,
        userProfile: UserProfile?, file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        pdfEngine.drawPageInfrastructure(page.canvas, project, borehole, test.testInfo, "TSR REPORT", 1, 1, profile, userProfile)
        
        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }
        
        var y = 265f
        canvasDrawText(page.canvas, "TENSILE STRENGTH RATIO (TSR): ${String.format(Locale.US, "%.1f %%", test.finalTsrPct)}", 50f, y, Paint().apply { textSize = 14f; isFakeBoldText = true; color = Color.BLUE })
        y += 40f
        
        canvasDrawText(page.canvas, "SPECIMEN RESULTS", 50f, y, boldPaint); y += 20f
        specimens.forEach { s ->
            canvasDrawText(page.canvas, "ID ${s.specimenId} (${s.subset}): Load=${s.peakLoadKn}kN, ITS=${String.format(Locale.US, "%.1f", s.itsCalculated)}kPa", 55f, y, paint); y += 15f
        }
        
        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }

    private fun canvasDrawText(canvas: android.graphics.Canvas, text: String, x: Float, y: Float, paint: Paint) {
        canvas.drawText(text, x, y, paint)
    }
}
