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

// تعريف نموذج البيانات القديم لحل مشكلة Unresolved reference
data class SieveRowData(
    val size: String,
    val ret: String,
    val cumRet: String,
    val pass: String,
    val percentRet: String,
    val percentPass: String,
    val spec: String,
    val remarks: String
)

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

    fun createCustomRendererReport(
        fileName: String,
        renderer: ReportRenderer
    ): File? {
        // نمرر بيانات وهمية للعنوان إذا لم تتوفر، فالريندرر يتولى رسم المحتوى
        return createReport(fileName, "SM-REP-001", profile.reportMainTitle, emptyMap(), renderer)
    }

    fun createReport(
        fileName: String,
        isoCode: String,
        testTitle: String,
        projectInfo: Map<String, String>,
        renderer: ReportRenderer
    ): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var currentY = margin

        // 1. الهيدر الاحترافي (3 أعمدة)
        currentY = drawHeaderBlock(canvas, currentY)

        // 2. شريط العنوان
        currentY = drawTitleBlock(canvas, currentY, isoCode, testTitle)

        if (projectInfo.isNotEmpty()) {
            currentY = drawProjectInfoGrid(canvas, currentY, projectInfo)
        }

        // 3. منطقة المحتوى
        val footerHeight = 60f
        val contentRect = RectF(
            margin,
            currentY + 10f,
            margin + contentWidth,
            pageHeight - margin - footerHeight - 10f
        )

        // استدعاء الريندرر
        renderer.draw(canvas, contentRect, style)

        // 4. الفوتر (التواقيع)
        drawFooterBlock(canvas, pageHeight - margin - footerHeight)

        document.finishPage(page)
        return savePdfToFile(document, fileName)
    }

    private fun drawHeaderBlock(canvas: Canvas, startY: Float): Float {
        val height = 70f
        val colW = contentWidth / 3

        val headerRect = RectF(margin, startY, margin + contentWidth, startY + height)
        canvas.drawRect(headerRect, style.borderPaint)

        canvas.drawLine(margin + colW, startY, margin + colW, startY + height, style.borderPaint)
        canvas.drawLine(margin + colW * 2, startY, margin + colW * 2, startY + height, style.borderPaint)

        drawHeaderCell(canvas, RectF(margin, startY, margin + colW, startY + height),
            profile.clientTitle, profile.clientName, profile.clientLogoUri)

        drawHeaderCell(canvas, RectF(margin + colW, startY, margin + colW*2, startY + height),
            profile.consultantTitle, profile.consultantName, profile.consultantLogoUri)

        drawHeaderCell(canvas, RectF(margin + colW*2, startY, margin + contentWidth, startY + height),
            profile.contractorTitle, profile.contractorName, profile.contractorLogoUri)

        return startY + height + 5f
    }

    private fun drawHeaderCell(canvas: Canvas, rect: RectF, title: String, name: String, logoUri: String?) {
        if (logoUri != null) {
            val logoRect = RectF(rect.centerX() - 25, rect.top + 5, rect.centerX() + 25, rect.top + 40)
            drawLogo(canvas, logoUri, logoRect)
        }

        val pTitle = Paint(style.boldTextPaint).apply { textSize = 7f; color = android.graphics.Color.DKGRAY }
        val pName = Paint(style.boldTextPaint).apply { textSize = 8f }

        canvas.drawText(title, rect.centerX(), rect.top + 50, pTitle)
        canvas.drawText(name, rect.centerX(), rect.top + 62, pName)
    }

    private fun drawTitleBlock(canvas: Canvas, startY: Float, code: String, title: String): Float {
        val height = 25f
        val rect = RectF(margin, startY, margin + contentWidth, startY + height)

        canvas.drawRect(rect, Paint().apply { color = android.graphics.Color.parseColor("#F5F5F5"); style = Paint.Style.FILL })
        canvas.drawRect(rect, style.borderPaint)

        val pCode = Paint(style.textPaint).apply { textAlign = Paint.Align.LEFT; textSize = 8f }
        canvas.drawText(code, rect.left + 5f, rect.centerY() + 3f, pCode)

        val pTitle = Paint(style.boldTextPaint).apply { textSize = 12f; isUnderlineText = false }
        canvas.drawText(title, rect.centerX(), rect.centerY() + 4f, pTitle)

        return startY + height + 10f
    }

    private fun drawProjectInfoGrid(canvas: Canvas, startY: Float, info: Map<String, String>): Float {
        return startY
    }

    private fun drawFooterBlock(canvas: Canvas, startY: Float) {
        val height = 50f
        val colW = contentWidth / 3
        var x = margin

        val titles = listOf(profile.footerTestedByTitle, profile.footerCheckedByTitle, profile.footerApprovedByTitle)

        titles.forEach { title ->
            val boxRect = RectF(x, startY, x + colW - 5f, startY + height)
            canvas.drawRect(boxRect, style.borderPaint)

            val headerRect = RectF(boxRect.left, boxRect.top, boxRect.right, boxRect.top + 15f)
            canvas.drawRect(headerRect, style.headerFillPaint)
            canvas.drawLine(headerRect.left, headerRect.bottom, headerRect.right, headerRect.bottom, style.borderPaint)

            val pTitle = Paint(style.boldTextPaint).apply { textSize = 8f }
            canvas.drawText(title, headerRect.centerX(), headerRect.centerY() + 3f, pTitle)

            x += colW
        }

        val pCopy = Paint(style.textPaint).apply { textSize = 6f; color = android.graphics.Color.GRAY; textAlign = Paint.Align.LEFT }
        canvas.drawText("Generated by Soil Master App", margin, startY + height + 8f, pCopy)
    }

    private fun drawLogo(canvas: Canvas, uriStr: String, dest: RectF) {
        try {
            val uri = Uri.parse(uriStr)
            val stream = context.contentResolver.openInputStream(uri)
            val bmp = BitmapFactory.decodeStream(stream)
            stream?.close()
            if (bmp != null) {
                val ratio = bmp.width.toFloat() / bmp.height.toFloat()
                val newWidth = dest.height() * ratio
                val centeredLeft = dest.centerX() - (newWidth / 2)
                val finalDest = RectF(centeredLeft, dest.top, centeredLeft + newWidth, dest.bottom)
                canvas.drawBitmap(bmp, null, finalDest, null)
            }
        } catch (e: Exception) { }
    }

    private fun savePdfToFile(doc: PdfDocument, name: String): File? {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Reports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$name.pdf")
        try { doc.writeTo(FileOutputStream(file)); doc.close(); return file } catch (e: Exception) { return null }
    }

    // دالة Legacy للتوافق
    fun createMRTDM204SieveReport(
        fileName: String,
        projectInfo: Map<String, String>,
        weightData: Map<String, String>,
        sieveData: List<SieveRowData>,
        footerData: Map<String, String>
    ): File? {
        return null
    }
}