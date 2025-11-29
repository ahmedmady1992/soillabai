package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import com.example.soillab.reports.engine.renderers.ReportRenderer
import com.example.soillab.reports.settings.OrganizationProfile
import java.io.File
import java.io.FileOutputStream

class PdfReportEngine(
    private val context: Context,
    private val profile: OrganizationProfile
) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 25f
    private val contentWidth = pageWidth - (2 * margin)

    // كائن الستايل الموحد
    private val style = ReportStyle()

    fun createReport(
        fileName: String,
        isoCode: String,
        testTitle: String,
        projectInfo: Map<String, String>,
        renderer: ReportRenderer // نستقبل هنا أي "راسم" لأي اختبار
    ): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var currentY = margin

        // 1. الهيدر
        currentY = drawHeaderBlock(canvas, currentY)
        currentY = drawTitleBlock(canvas, currentY, isoCode, testTitle)
        currentY = drawProjectInfoGrid(canvas, currentY, projectInfo)

        // 2. منطقة المحتوى (يتم رسمها بواسطة الـ Renderer الخارجي)
        val footerHeight = 80f
        val contentRect = RectF(
            margin,
            currentY + 10,
            margin + contentWidth,
            pageHeight - margin - footerHeight - 10
        )

        // رسم حدود منطقة المحتوى
        canvas.drawRect(contentRect, style.borderPaint)

        // ** هنا يتم استدعاء الكلاس الخارجي لرسم الاختبار **
        renderer.draw(canvas, contentRect, style)

        // 3. الفوتر
        drawFooterBlock(canvas, pageHeight - margin - footerHeight)

        document.finishPage(page)
        return savePdfToFile(document, fileName)
    }

    // --- دوال الرسم الثابتة (الهيكل العام) ---

    private fun drawHeaderBlock(canvas: Canvas, startY: Float): Float {
        val height = 65f
        val colW = contentWidth / 3
        canvas.drawRect(RectF(margin, startY, margin + contentWidth, startY + height), style.borderPaint)
        canvas.drawLine(margin + colW, startY, margin + colW, startY + height, style.borderPaint)
        canvas.drawLine(margin + colW * 2, startY, margin + colW * 2, startY + height, style.borderPaint)

        drawHeaderCell(canvas, RectF(margin, startY, margin + colW, startY + height), profile.clientTitle, profile.clientName, profile.clientLogoUri)
        drawHeaderCell(canvas, RectF(margin + colW, startY, margin + colW*2, startY + height), profile.consultantTitle, profile.consultantName, profile.consultantLogoUri)
        drawHeaderCell(canvas, RectF(margin + colW*2, startY, margin + contentWidth, startY + height), profile.contractorTitle, profile.contractorName, profile.contractorLogoUri)
        return startY + height
    }

    private fun drawHeaderCell(canvas: Canvas, rect: RectF, title: String, name: String, logoUri: String?) {
        if (logoUri != null) drawLogo(canvas, logoUri, RectF(rect.centerX() - 20, rect.top + 5, rect.centerX() + 20, rect.top + 45))
        val p = Paint(style.boldTextPaint).apply { textSize = 8f }
        canvas.drawText(title, rect.centerX(), rect.top + 55, p)
        canvas.drawText(name, rect.centerX(), rect.top + 65, p)
    }

    private fun drawTitleBlock(canvas: Canvas, startY: Float, code: String, title: String): Float {
        val height = 25f
        val rect = RectF(margin, startY, margin + contentWidth, startY + height)
        canvas.drawRect(rect, style.borderPaint)
        val pCode = Paint(style.boldTextPaint).apply { textSize = 8f }
        canvas.drawText(code, rect.centerX(), rect.top + 10, pCode)
        val pTitle = Paint(style.boldTextPaint).apply { textSize = 12f; isUnderlineText = true }
        canvas.drawText(title, rect.centerX(), rect.bottom - 5, pTitle)
        return startY + height
    }

    private fun drawProjectInfoGrid(canvas: Canvas, startY: Float, info: Map<String, String>): Float {
        val rowHeight = 15f
        val colW = contentWidth / 4
        var y = startY
        val keys = info.keys.toList()
        for (i in 0 until keys.size step 2) {
            val k1 = keys[i]; val v1 = info[k1] ?: ""
            val k2 = if (i+1 < keys.size) keys[i+1] else ""; val v2 = if (i+1 < keys.size) info[k2] ?: "" else ""
            drawCell(canvas, k1, margin, y, colW, rowHeight, true)
            drawCell(canvas, v1, margin + colW, y, colW, rowHeight, false)
            drawCell(canvas, k2, margin + colW*2, y, colW, rowHeight, true)
            drawCell(canvas, v2, margin + colW*3, y, colW, rowHeight, false)
            y += rowHeight
        }
        return y
    }

    private fun drawFooterBlock(canvas: Canvas, startY: Float) {
        val height = 60f
        val colW = contentWidth / 3
        var x = margin
        val titles = listOf(profile.footerTestedByTitle, profile.footerCheckedByTitle, profile.footerApprovedByTitle)
        titles.forEach { title ->
            drawCell(canvas, title, x, startY, colW, 20f, true)
            val sigRect = RectF(x, startY + 20, x + colW, startY + height)
            canvas.drawRect(sigRect, style.borderPaint)
            x += colW
        }
    }

    private fun drawCell(c: Canvas, text: String, x: Float, y: Float, w: Float, h: Float, isHeader: Boolean) {
        val r = RectF(x, y, x + w, y + h)
        if (isHeader) c.drawRect(r, style.headerFillPaint)
        c.drawRect(r, style.borderPaint)
        val pText = if (isHeader) style.boldTextPaint else style.textPaint
        c.drawText(text, r.centerX(), r.centerY() + 4, pText)
    }

    private fun drawLogo(canvas: Canvas, uriStr: String, dest: RectF) {
        try {
            val uri = Uri.parse(uriStr)
            val stream = context.contentResolver.openInputStream(uri)
            val bmp = BitmapFactory.decodeStream(stream)
            stream?.close()
            if (bmp != null) canvas.drawBitmap(bmp, null, dest, null)
        } catch (e: Exception) { }
    }

    private fun savePdfToFile(doc: PdfDocument, name: String): File? {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Reports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$name.pdf")
        try { doc.writeTo(FileOutputStream(file)); doc.close(); return file } catch (e: Exception) { return null }
    }
}