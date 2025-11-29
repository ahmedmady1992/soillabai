package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.MediaStore
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.SieveSpecification
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

class SieveReportRenderer(private val context: Context) {

    // A4 Size (72 dpi)
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 30f

    // --- Paints ---
    private val blackPaint = Paint().apply { color = Color.BLACK; isAntiAlias = true }
    private val bluePaint = Paint().apply { color = Color.rgb(0, 51, 153); isAntiAlias = true } // Official Blue

    // Fonts
    private val fontTitle = Paint(bluePaint).apply { textSize = 13f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
    private val fontSubTitle = Paint(blackPaint).apply { textSize = 9f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
    private val fontHeader = Paint(blackPaint).apply { textSize = 7f; textAlign = Paint.Align.CENTER }
    private val fontHeaderBold = Paint(blackPaint).apply { textSize = 7.5f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
    private val fontBody = Paint(blackPaint).apply { textSize = 8.5f }
    private val fontBodyBold = Paint(blackPaint).apply { textSize = 8.5f; isFakeBoldText = true }
    private val fontSmall = Paint(blackPaint).apply { textSize = 7f }
    private val fontTableHead = Paint(blackPaint).apply { textSize = 8f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
    private val fontTableCell = Paint(blackPaint).apply { textSize = 8f; textAlign = Paint.Align.CENTER }

    // Lines
    private val borderPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.8f; color = Color.BLACK }
    private val thickBorderPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = Color.BLACK }
    private val gridPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.4f; color = Color.LTGRAY }
    private val curvePaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 2.0f; color = Color.BLUE; isAntiAlias = true }
    private val specPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = Color.RED; pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f); isAntiAlias = true }

    fun generateProfessionalPdf(
        project: Project,
        borehole: Borehole,
        testInfo: TestInfo,
        result: SieveCalculationResult,
        profile: OrganizationProfile,
        spec: SieveSpecification?,
        sampleType: com.example.soillab.sieveanalysis.SampleType
    ): PdfDocument {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var currentY = margin

        // 1. Header (Logos & Blocks)
        currentY = drawAdvancedHeader(canvas, currentY, profile)

        // 2. Titles
        currentY = drawReportTitles(canvas, currentY, profile)

        // 3. Project Info Grid
        currentY = drawProjectInfoGrid(canvas, currentY, project, borehole, testInfo)

        // 4. Log Chart
        val chartHeight = 210f
        drawLogChart(canvas, currentY + 12f, margin + 25f, pageWidth - margin - 15f, chartHeight, result, spec)
        currentY += chartHeight + 35f

        // 5. Data Table
        currentY = drawDetailedDataTable(canvas, currentY, result, spec)

        // 6. Footer & Signatures
        drawSignaturesFooter(canvas, currentY + 15f, result, profile)

        document.finishPage(page)
        return document
    }

    private fun drawAdvancedHeader(canvas: Canvas, y: Float, profile: OrganizationProfile): Float {
        val h = 70f
        val cw = (pageWidth - 2 * margin) / 3f

        // Borders
        canvas.drawRect(margin, y, pageWidth - margin, y + h, thickBorderPaint)
        canvas.drawLine(margin + cw, y, margin + cw, y + h, borderPaint)
        canvas.drawLine(margin + 2*cw, y, margin + 2*cw, y + h, borderPaint)

        // Helper to draw cell content
        fun drawCell(title: String, name: String, logoUri: String?, startX: Float) {
            // Draw Logo
            drawLogo(canvas, logoUri, startX + cw/2 - 20f, y + 4f, 40f)

            // Draw Text
            val textStart = y + 50f
            val lines = title.split("\n")
            var ly = textStart
            lines.forEach { canvas.drawText(it, startX + cw/2, ly, fontHeader); ly += 8f }
            canvas.drawText(name, startX + cw/2, ly + 1f, fontHeaderBold)
        }

        drawCell(profile.clientTitle, profile.clientName, profile.clientLogoUri, margin)
        drawCell(profile.consultantTitle, profile.consultantName, profile.consultantLogoUri, margin + cw)
        drawCell(profile.contractorTitle, profile.contractorName, profile.contractorLogoUri, margin + 2 * cw)

        return y + h + 8f
    }

    private fun drawReportTitles(canvas: Canvas, y: Float, profile: OrganizationProfile): Float {
        // Gray background box for title
        val bgPaint = Paint().apply { color = Color.rgb(245, 245, 245); style = Paint.Style.FILL }
        canvas.drawRect(margin, y, pageWidth - margin, y + 35f, bgPaint)
        canvas.drawRect(margin, y, pageWidth - margin, y + 35f, borderPaint)

        canvas.drawText(profile.reportMainTitle, pageWidth / 2f, y + 14f, fontTitle)
        canvas.drawText(profile.reportSubTitle.uppercase(), pageWidth / 2f, y + 28f, fontSubTitle)
        return y + 40f
    }

    private fun drawProjectInfoGrid(canvas: Canvas, y: Float, p: Project, b: Borehole, t: TestInfo): Float {
        val rowH = 15f
        val midX = pageWidth / 2f

        val dataL = listOf("Project:" to p.name, "Location:" to p.location, "Client:" to p.client, "Date Tested:" to t.testDate)
        val dataR = listOf("Borehole No:" to b.name, "Sample No:" to t.sampleNo, "Depth (m):" to t.depth, "Description:" to t.sampleDescription.take(25))

        // Draw Rows
        for (i in 0..3) {
            val cy = y + i * rowH
            // Left Data
            canvas.drawText(dataL[i].first, margin + 5f, cy + 10f, fontBodyBold)
            canvas.drawText(dataL[i].second, margin + 70f, cy + 10f, fontBody)
            // Right Data
            canvas.drawText(dataR[i].first, midX + 5f, cy + 10f, fontBodyBold)
            canvas.drawText(dataR[i].second, midX + 85f, cy + 10f, fontBody)

            // Horizontal line (except last)
            if (i < 3) canvas.drawLine(margin, cy + rowH, pageWidth - margin, cy + rowH, gridPaint)
        }
        // Main Borders
        canvas.drawRect(margin, y, pageWidth - margin, y + 4 * rowH, borderPaint)
        canvas.drawLine(midX, y, midX, y + 4 * rowH, borderPaint)

        return y + 4 * rowH + 8f
    }

    private fun drawDetailedDataTable(canvas: Canvas, top: Float, result: SieveCalculationResult, spec: SieveSpecification?): Float {
        var y = top
        val rowH = 13f
        val cols = floatArrayOf(margin, margin+60, margin+115, margin+180, margin+250, margin+320, margin+390, pageWidth-margin)

        // Header
        val hBg = Paint().apply { color = Color.rgb(230, 230, 230); style = Paint.Style.FILL }
        canvas.drawRect(margin, y, pageWidth - margin, y + rowH, hBg)
        canvas.drawRect(margin, y, pageWidth - margin, y + rowH, borderPaint)

        val headers = listOf("Sieve", "Size(mm)", "Retained", "Cum.Wt", "% Ret", "% Pass", "Specs")
        headers.forEachIndexed { i, txt ->
            canvas.drawText(txt, (cols[i] + cols[i+1])/2, y + 10f, fontTableHead)
        }
        y += rowH

        // Rows
        result.sieves.forEach { s ->
            if (result.sieves.indexOf(s) % 2 != 0) canvas.drawRect(margin, y, pageWidth-margin, y+rowH, Paint().apply { color = Color.rgb(248, 248, 248) })

            val limit = spec?.limits?.find { abs(it.sizeMm - s.sizeMm) < 0.01 }
            val specTxt = if (limit != null) "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}" else ""

            val isFail = limit != null && (s.percentPassing < limit.minPassing || s.percentPassing > limit.maxPassing)
            val pFail = Paint(fontTableCell).apply { color = Color.RED; isFakeBoldText = true }

            val rowData = listOf(
                s.name,
                "%.3f".format(Locale.US, s.sizeMm),
                s.retainedWeight,
                "%.1f".format(Locale.US, s.cumulativeRetained),
                "%.1f".format(Locale.US, s.percentRetained),
                "%.1f".format(Locale.US, s.percentPassing),
                specTxt
            )

            rowData.forEachIndexed { i, v ->
                canvas.drawText(v, (cols[i] + cols[i+1])/2, y + 9.5f, if(i==6 && isFail) pFail else fontTableCell)
            }

            // Grid lines
            cols.forEach { x -> canvas.drawLine(x, top, x, y+rowH, gridPaint) }
            y += rowH
        }
        canvas.drawRect(margin, top, pageWidth - margin, y, borderPaint)
        return y
    }

    private fun drawLogChart(canvas: Canvas, top: Float, left: Float, right: Float, height: Float, result: SieveCalculationResult, spec: SieveSpecification?) {
        val bottom = top + height
        canvas.drawRect(left, top, right, bottom, borderPaint)

        val minLog = -3.0; val logRange = 5.0; val w = right - left
        fun getX(sz: Double) = (left + w * ((log10(sz.coerceAtLeast(0.001)) - minLog) / logRange)).toFloat()
        fun getY(p: Double) = (bottom - (height * p / 100.0)).toFloat()

        // X-Axis Grid
        listOf(0.001, 0.01, 0.1, 1.0, 10.0, 100.0).forEach { base ->
            val x = getX(base)
            canvas.drawLine(x, top, x, bottom, borderPaint)
            canvas.drawText(if(base < 1) "$base" else "${base.toInt()}", x, bottom + 10f, fontSmall.apply { textAlign = Paint.Align.CENTER })
            for (j in 2..9) {
                val sub = base * j
                if (sub <= 100.0) canvas.drawLine(getX(sub), top, getX(sub), bottom, gridPaint)
            }
        }

        // Y-Axis Grid
        for (i in 0..10) {
            val yv = getY(i * 10.0)
            canvas.drawLine(left, yv, right, yv, gridPaint)
            canvas.drawText("${i*10}", left - 4f, yv + 3f, fontSmall.apply { textAlign = Paint.Align.RIGHT })
        }

        // Titles
        canvas.drawText("GRAIN SIZE (mm)", (left+right)/2, bottom + 20f, fontHeaderBold)
        canvas.save()
        canvas.rotate(-90f, left - 25f, (top+bottom)/2)
        canvas.drawText("PERCENT PASSING (%)", left - 25f, (top+bottom)/2, fontHeaderBold)
        canvas.restore()

        // Curve
        val path = Path()
        var first = true
        result.sieves.filter { !it.isPan && it.sizeMm > 0 }.sortedByDescending { it.sizeMm }.forEach { s ->
            val px = getX(s.sizeMm); val py = getY(s.percentPassing)
            if (px in left..right) {
                if (first) { path.moveTo(px, py); first = false } else path.lineTo(px, py)
                canvas.drawCircle(px, py, 2.0f, Paint().apply { color = Color.BLUE; style = Paint.Style.FILL })
            }
        }
        canvas.drawPath(path, curvePaint)

        // Spec Envelope
        if (spec != null) {
            val p1 = Path(); val p2 = Path(); var f = true
            spec.limits.sortedByDescending { it.sizeMm }.forEach { l ->
                val px = getX(l.sizeMm)
                if (px in left..right) {
                    val y1 = getY(l.maxPassing.toDouble()); val y2 = getY(l.minPassing.toDouble())
                    if (f) { p1.moveTo(px, y1); p2.moveTo(px, y2); f=false } else { p1.lineTo(px, y1); p2.lineTo(px, y2) }
                }
            }
            canvas.drawPath(p1, specPaint); canvas.drawPath(p2, specPaint)
        }
    }

    private fun drawSignaturesFooter(canvas: Canvas, y: Float, result: SieveCalculationResult, profile: OrganizationProfile) {
        // Classification Box
        canvas.drawRect(margin, y, pageWidth - margin, y + 40f, borderPaint)
        canvas.drawText("Engineering Classification:", margin + 5f, y + 12f, fontBodyBold.apply { textAlign = Paint.Align.LEFT })
        val desc = result.classification?.customCommentary ?: "N/A"
        // Truncate long text
        canvas.drawText(if(desc.length > 95) desc.substring(0, 95) + "..." else desc, margin + 10f, y + 28f, fontSmall.apply { textAlign = Paint.Align.LEFT })

        // Signatures
        val sigY = pageHeight - margin - 35f
        val w = (pageWidth - 2 * margin) / 3f
        val p = Paint(fontBodyBold).apply { textAlign = Paint.Align.CENTER }

        canvas.drawText(profile.footerTestedByTitle, margin + w/2, sigY - 15f, p)
        canvas.drawText(profile.footerCheckedByTitle, margin + 1.5f * w, sigY - 15f, p)
        canvas.drawText(profile.footerApprovedByTitle, margin + 2.5f * w, sigY - 15f, p)

        val lineY = sigY + 5f
        canvas.drawLine(margin + 20f, lineY, margin + w - 20f, lineY, borderPaint)
        canvas.drawLine(margin + w + 20f, lineY, margin + 2*w - 20f, lineY, borderPaint)
        canvas.drawLine(margin + 2*w + 20f, lineY, pageWidth - margin - 20f, lineY, borderPaint)

        // Timestamp
        canvas.drawText("Generated by SoilLab App - ${java.text.SimpleDateFormat("dd/MM/yyyy", Locale.US).format(java.util.Date())}", margin, pageHeight - 10f, fontSmall.apply { textAlign = Paint.Align.LEFT })
    }

    private fun drawLogo(canvas: Canvas, uriStr: String?, x: Float, y: Float, size: Float) {
        if (uriStr == null) return
        try {
            val bitmap = MediaStore.Images.Media.getBitmap(context.contentResolver, Uri.parse(uriStr))
            val scaled = Bitmap.createScaledBitmap(bitmap, size.toInt(), size.toInt(), true)
            canvas.drawBitmap(scaled, x, y, null)
        } catch (e: Exception) { }
    }
}