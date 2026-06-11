package com.example.soillab.asphalt.reporting

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.asphalt.common.AsphaltMixDesign
import com.example.soillab.data.TestInfo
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
class JmfPdfRenderer @Inject constructor(
    private val pdfEngine: PdfReportEngine
) {
    fun generate(
        jmf: AsphaltMixDesign,
        profile: OrganizationProfile,
        userProfile: UserProfile?,
        file: File
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        pdfEngine.drawPageInfrastructure(
            canvas, 
            Project(id="none", userId="none", projectName="JMF LIBRARY", clientName="N/A", location=null), 
            Borehole(boreholeId="none", userId="none", projectId="none", boreholeName="LIBRARY", depth=null, latitude=null, longitude=null), 
            TestInfo(sampleNo = jmf.name), 
            "JOB MIX FORMULA REPORT", 1, 1, 
            profile, userProfile
        )

        val paint = Paint().apply { color = Color.BLACK; textSize = 10f }
        val boldPaint = Paint().apply { color = Color.BLACK; textSize = 10f; isFakeBoldText = true }
        var y = 265f
        
        canvas.drawText("DESIGN PARAMETERS", 50f, y, boldPaint); y += 20f
        canvas.drawText("Mix Name: ${jmf.name}", 55f, y, paint); y += 15f
        canvas.drawText("Mix Type: ${jmf.mixType}", 55f, y, paint); y += 15f
        canvas.drawText("Target AC%: ${jmf.targetAsphaltContent}%", 55f, y, paint); y += 15f
        canvas.drawText("Aggregate Gsb: ${jmf.gsb}", 55f, y, paint); y += 15f
        
        y += 30f
        canvas.drawText("DESIGN GRADATION", 50f, y, boldPaint); y += 25f
        canvas.drawRect(50f, y - 15f, 545f, y + 5f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("Sieve", 55f, y, boldPaint); canvas.drawText("Size(mm)", 150f, y, boldPaint); canvas.drawText("Target%", 300f, y, boldPaint); canvas.drawText("Range%", 450f, y, boldPaint); y += 20f
        
        jmf.gradation.forEach { p ->
            canvas.drawText(p.sieveName, 55f, y, paint)
            canvas.drawText(p.sieveSizeMm.toString(), 150f, y, paint)
            canvas.drawText(p.targetPassing.toString(), 300f, y, paint)
            canvas.drawText("${p.minLimit}-${p.maxLimit}", 450f, y, paint); y += 15f
        }

        document.finishPage(page)
        document.writeTo(FileOutputStream(file)); document.close()
    }
}
