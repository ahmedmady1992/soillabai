package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.proctor.ProctorResult
import com.example.soillab.reports.settings.OrganizationProfile
import java.util.Locale

class ProctorReportRenderer(private val context: Context) {

    fun generateProctorPdf(
        project: Project,
        borehole: Borehole,
        result: ProctorResult,
        profile: OrganizationProfile
    ): PdfDocument {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        // استخدام نفس الترويسة الموحدة
        drawTripleHeader(canvas, profile, paint)

        // بيانات المشروع
        drawProjectHeader(canvas, project, borehole, paint)

        // جدول المحتوى المائي والكثافة
        val tableBottom = drawProctorData(canvas, result, paint)

        // منحنى الدمك (Compaction Curve)
        drawCompactionGraph(canvas, result, tableBottom + 30f, paint)

        // النتائج النهائية
        drawSummaryAndFooter(canvas, result, profile, paint)

        pdfDocument.finishPage(page)
        return pdfDocument
    }

    private fun drawTripleHeader(canvas: Canvas, profile: OrganizationProfile, paint: Paint) {
        paint.isFakeBoldText = true
        paint.textSize = 14f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(profile.reportMainTitle, 297f, 40f, paint)

        paint.textSize = 9f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(profile.clientName, 50f, 70f, paint)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(profile.consultantName, 297f, 70f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(profile.contractorName, 545f, 70f, paint)

        canvas.drawLine(50f, 85f, 545f, 85f, paint)
    }

    private fun drawProjectHeader(canvas: Canvas, p: Project, b: Borehole, paint: Paint) {
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 10f
        val y = 105f
        canvas.drawText("Project: ${p.projectName}", 55f, y, paint)
        canvas.drawText("Borehole: ${b.boreholeName}", 350f, y, paint)
    }

    private fun drawProctorData(canvas: Canvas, result: ProctorResult, paint: Paint): Float {
        var y = 140f
        val h = 18f
        paint.isFakeBoldText = true
        canvas.drawText("Point", 60f, y + 13, paint)
        canvas.drawText("Moisture %", 150f, y + 13, paint)
        canvas.drawText("Dry Density g/cm³", 350f, y + 13, paint)

        y += h
        paint.isFakeBoldText = false
        result.points.forEachIndexed { i, pt ->
            canvas.drawText("${i+1}", 60f, y + 13, paint)
            canvas.drawText("%.1f".format(pt.moistureContent), 150f, y + 13, paint)
            canvas.drawText("%.3f".format(pt.dryDensity), 350f, y + 13, paint)
            y += h
        }
        return y
    }

    private fun drawCompactionGraph(canvas: Canvas, result: ProctorResult, top: Float, paint: Paint) {
        paint.style = Paint.Style.STROKE
        paint.color = Color.BLACK
        canvas.drawRect(100f, top, 500f, top + 200f, paint)
        // منطق رسم المنحنى يوضع هنا بناءً على نقاط النتيجة
    }

    private fun drawSummaryAndFooter(canvas: Canvas, result: ProctorResult, profile: OrganizationProfile, paint: Paint) {
        val y = 730f
        paint.style = Paint.Style.FILL
        paint.isFakeBoldText = true
        canvas.drawText("MAX DRY DENSITY: ${"%.3f".format(result.maxDryDensity)} g/cm³", 55f, y, paint)
        canvas.drawText("OPTIMUM MOISTURE: ${"%.1f".format(result.optimumMoistureContent)} %", 55f, y + 20, paint)

        val fy = y + 60f
        paint.textSize = 9f
        canvas.drawText(profile.footerTestedByTitle, 55f, fy, paint)
        canvas.drawText(profile.footerCheckedByTitle, 297f, fy, paint)
        canvas.drawText(profile.footerApprovedByTitle, 545f, fy, paint)
    }
}