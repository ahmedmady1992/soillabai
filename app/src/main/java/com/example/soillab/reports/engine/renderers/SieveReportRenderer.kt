package com.example.soillab.reports.engine.renderers

import android.graphics.*
import android.graphics.pdf.PdfDocument
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.SieveSpecification
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.log10
import kotlin.math.pow

class SieveReportRenderer {

    // --- Core Paint Objects ---
    private val borderPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = Color.BLACK
        isAntiAlias = true
    }

    private val titlePaint = Paint().apply {
        color = Color.rgb(0, 51, 102)
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val headerPaint = Paint().apply {
        color = Color.BLACK
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val bodyPaint = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    private val smallPaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    private val graphGridPaint = Paint().apply {
        color = Color.LTGRAY
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        isAntiAlias = true
    }

    private val curvePaint = Paint().apply {
        color = Color.BLUE
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
        pathEffect = CornerPathEffect(5f)
    }

    private val specPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        pathEffect = DashPathEffect(floatArrayOf(5f,5f), 0f)
        isAntiAlias = true
    }

    fun render(
        page: PdfDocument.Page,
        project: Project,
        borehole: Borehole,
        testInfo: TestInfo,
        result: SieveCalculationResult,
        profile: OrganizationProfile,
        spec: SieveSpecification?
    ) {
        val canvas = page.canvas
        val w = page.info.pageWidth.toFloat()
        val h = page.info.pageHeight.toFloat()
        val margin = 36f

        drawPageBorder(canvas, w, h, margin)

        val headerHeight = 120f
        val contentTop = margin + headerHeight + 10f
        drawHeader(canvas, margin, margin, w - 2*margin, headerHeight, project, borehole, testInfo, profile)

        val tableWidth = (w - 2*margin) * 0.45f
        val tableBottom = drawDataTable(canvas, margin, contentTop, tableWidth, result, spec)

        val graphLeft = margin + tableWidth + 20f
        val graphWidth = (w - 2*margin) - tableWidth - 20f
        val graphHeight = 350f
        drawGraph(canvas, graphLeft, contentTop, graphWidth, graphHeight, result, spec)

        val summaryTop = maxOf(tableBottom, contentTop + graphHeight) + 20f
        drawSummary(canvas, margin, summaryTop, w - 2*margin, result)

        drawFooter(canvas, margin, h - margin - 50f, w - 2*margin, profile)
    }

    private fun drawPageBorder(c: Canvas, w: Float, h: Float, m: Float) {
        c.drawRect(m, m, w - m, h - m, borderPaint)
    }

    private fun drawHeader(c: Canvas, x: Float, y: Float, w: Float, h: Float,
                           project: Project, borehole: Borehole, info: TestInfo, profile: OrganizationProfile) {
        val rowH = 36f
        // main separators
        c.drawLine(x, y + rowH, x + w, y + rowH, borderPaint)
        c.drawLine(x + w/3, y, x + w/3, y + rowH, borderPaint)
        c.drawLine(x + 2*w/3, y, x + 2*w/3, y + rowH, borderPaint)

        val centerP = Paint(headerPaint).apply { textAlign = Paint.Align.CENTER }

        // Client / Contractor
        c.drawText(profile.clientTitle, x + w/6, y + 14f, centerP)
        c.drawText(profile.clientName, x + w/6, y + 28f, centerP)

        c.drawText(profile.contractorTitle, x + 5*w/6, y + 14f, centerP)
        c.drawText(profile.contractorName, x + 5*w/6, y + 28f, centerP)

        // Main report title (line 1)
        c.drawText("GEOTECHNICAL LABORATORY REPORT", x + w/2, y + 16f, titlePaint)
        // Test title (line 2)
        c.drawText("SIEVE ANALYSIS", x + w/2, y + 32f, Paint(titlePaint).apply { textSize = 14f })

        val infoY = y + rowH + 12f
        val col2X = x + w/2 + 10f

        drawKV(c, "Project:", project.name, x + 5f, infoY)
        drawKV(c, "Location:", borehole.name, x + 5f, infoY + 15f)
        drawKV(c, "Sample No:", info.sampleNo, x + 5f, infoY + 30f)
        drawKV(c, "Depth (m):", fmt(info.depth.toDoubleOrNull()), x + 5f, infoY + 45f)

        drawKV(c, "Report No:", "---", col2X, infoY)
        drawKV(c, "Date:", SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()), col2X, infoY + 15f)
        drawKV(c, "Technician:", "Lab Tech", col2X, infoY + 30f)
    }

    private fun drawDataTable(c: Canvas, x: Float, y: Float, w: Float,
                              res: SieveCalculationResult, spec: SieveSpecification?): Float {
        val rowH = 16f
        val headerH = 22f

        val headerBg = Paint().apply { color = Color.rgb(0, 51, 102); style = Paint.Style.FILL }
        c.drawRect(x, y, x + w, y + headerH, headerBg)
        c.drawRect(x, y, x + w, y + headerH, borderPaint)

        val cw = w / 5f
        val centerP = Paint(headerPaint).apply { textAlign = Paint.Align.CENTER; color = Color.WHITE; textSize = 9f }
        c.drawText("Sieve", x + cw*0.5f, y + 15f, centerP)
        c.drawText("Wt.Ret", x + cw*1.5f, y + 15f, centerP)
        c.drawText("% Ret", x + cw*2.5f, y + 15f, centerP)
        c.drawText("% Pass", x + cw*3.5f, y + 15f, centerP)
        c.drawText("Specs", x + cw*4.5f, y + 15f, centerP)

        var curY = y + headerH
        val valP = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER }

        res.sieves.forEachIndexed { i, s ->
            if (!s.isPan && s.retainedWeight.isEmpty()) return@forEachIndexed
            val rowBg = Paint().apply { color = if(i % 2 == 0) Color.WHITE else Color.rgb(245,245,245); style = Paint.Style.FILL }
            c.drawRect(x, curY, x + w, curY + rowH, rowBg)
            c.drawRect(x, curY, x + w, curY + rowH, borderPaint)

            for(j in 1..4) c.drawLine(x + cw*j, curY, x + cw*j, curY + rowH, borderPaint)

            c.drawText(s.name, x + cw*0.5f, curY + 12f, valP)
            c.drawText(s.retainedWeight.ifEmpty {"0"}, x + cw*1.5f, curY + 12f, valP)
            c.drawText(fmt(s.percentRetained), x + cw*2.5f, curY + 12f, valP)
            c.drawText(fmt(s.percentPassing), x + cw*3.5f, curY + 12f, valP)
            val limit = spec?.limits?.find { kotlin.math.abs(it.sizeMm - s.sizeMm) < 0.01 }
            val specTxt = limit?.let { "${it.minPassing.toInt()}-${it.maxPassing.toInt()}" } ?: "-"
            c.drawText(specTxt, x + cw*4.5f, curY + 12f, valP)

            curY += rowH
        }

        c.drawRect(x, curY, x + w, curY + rowH, borderPaint)
        c.drawText("Total:", x + cw*0.5f, curY + 12f, Paint(valP).apply { typeface = Typeface.DEFAULT_BOLD })
        c.drawText(fmt(res.totalWeightOriginal), x + cw*1.5f, curY + 12f, valP)

        return curY + rowH
    }

    private fun drawGraph(c: Canvas, x: Float, y: Float, w: Float, h: Float,
                          res: SieveCalculationResult, spec: SieveSpecification?) {
        c.drawRect(x, y, x + w, y + h, borderPaint)

        val maxLog = 2.0
        val minLog = -2.0
        val logRange = 4.0

        fun getX(size: Double): Float {
            if(size <= 0.01) return x + w
            return x + w * (1 - ((log10(size) - minLog)/logRange).toFloat())
        }
        fun getY(pct: Double): Float =
            (y + h * (1.0 - (pct / 100.0))).toFloat()

        val gridP = Paint(smallPaint).apply { textAlign = Paint.Align.CENTER; color = Color.GRAY }

        listOf(100.0,10.0,1.0,0.1,0.01).forEach { v ->
            val gx = getX(v)
            c.drawLine(gx, y, gx, y + h, graphGridPaint)
            c.drawText(if(v>=1)v.toInt().toString() else fmt(v), gx, y + h + 10f, gridP)
        }

        for(i in 0..100 step 10) {
            val gy = getY(i.toDouble())
            c.drawLine(x, gy, x + w, gy, graphGridPaint)
            if(i % 20 == 0) c.drawText(i.toString(), x - 12f, gy + 3f, gridP)
        }

        spec?.limits?.let { limits ->
            val sorted = limits.sortedByDescending { it.sizeMm }
            if(sorted.isNotEmpty()) {
                val pUpper = Path()
                val pLower = Path()
                sorted.forEachIndexed { i, l ->
                    val px = getX(l.sizeMm)
                    val pyMin = getY(l.minPassing)
                    val pyMax = getY(l.maxPassing)
                    if(i==0){ pLower.moveTo(px, pyMin); pUpper.moveTo(px, pyMax)} else { pLower.lineTo(px, pyMin); pUpper.lineTo(px, pyMax)}
                }
                c.drawPath(pLower, specPaint)
                c.drawPath(pUpper, specPaint)
            }
        }

        val valid = res.sieves.filter { !it.isPan && it.percentPassing >= 0 && it.retainedWeight.isNotEmpty() }.sortedByDescending { it.sizeMm }
        if(valid.isNotEmpty()){
            val path = Path()
            valid.forEachIndexed { i, s ->
                val px = getX(s.sizeMm)
                val py = getY(s.percentPassing)
                if(px in x..(x+w)){
                    if(i==0) path.moveTo(px, py) else path.lineTo(px, py)
                    c.drawCircle(px, py, 2f, Paint(curvePaint))
                }
            }
            c.drawPath(path, curvePaint)
        }
    }

    private fun drawSummary(c: Canvas, x: Float, y: Float, w: Float, res: SieveCalculationResult){
        val h = 60f
        c.drawRect(x, y, x + w, y + h, borderPaint)
        c.drawText("SUMMARY", x + w/2, y + 18f, titlePaint)

        val p = Paint(bodyPaint)
        c.drawText("Gravel: ${fmt(res.percentGravel)}%   Sand: ${fmt(res.percentSand)}%   Fines: ${fmt(res.percentFines)}%", x + 10f, y + 35f, p)
        c.drawText("USCS: ${res.classification?.uscs?.groupSymbol} (${res.classification?.uscs?.groupNameFallback})", x + w/2 + 10f, y + 35f, p)
        c.drawText("AASHTO: ${res.classification?.aashto?.groupName} (${res.classification?.aashto?.groupIndex?.toInt()})", x + w/2 + 10f, y + 50f, p)
    }

    private fun drawFooter(c: Canvas, x: Float, y: Float, w: Float, profile: OrganizationProfile){
        val boxW = w / 3f
        val h = 40f
        drawSigBox(c, x, y, boxW, h, "Tested By", profile.footerTestedByTitle)
        drawSigBox(c, x + boxW, y, boxW, h, "Checked By", profile.footerCheckedByTitle)
        drawSigBox(c, x + 2*boxW, y, boxW, h, "Approved By", profile.footerApprovedByTitle)
    }

    private fun drawSigBox(c: Canvas, x: Float, y: Float, w: Float, h: Float, title: String, role: String){
        c.drawRect(x, y, x + w, y + h, borderPaint)
        // removed Tested / Checked labels as requested
        c.drawText(role, x + w/2, y + h/2 + 4f,
            Paint(headerPaint).apply { textAlign = Paint.Align.CENTER })
    }

    private fun drawKV(c: Canvas, key: String, value: String, x: Float, y: Float){
        c.drawText(key, x, y, headerPaint)
        c.drawText(value, x + 70f, y, bodyPaint)
    }

    private fun fmt(v: Double?): String = v?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
}
