
package com.example.soillab.reports

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.soillab.R
import com.example.soillab.project.Project // Corrected import
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

abstract class ReportRenderer {

    companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
    }

    protected fun createTitlePaint(): Paint = Paint().apply {
        textSize = 18f
        isFakeBoldText = true
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
    }

    protected fun createHeaderPaint(): Paint = Paint().apply {
        textSize = 14f
        isFakeBoldText = true
        color = Color.BLACK
    }

    protected fun createTextPaint(): Paint = Paint().apply {
        textSize = 12f
        color = Color.DKGRAY
    }

    protected fun drawHeader(canvas: Canvas, title: String) {
        canvas.drawText(title, (PAGE_WIDTH / 2).toFloat(), 80f, createTitlePaint())
    }

    protected fun drawProjectInfo(canvas: Canvas, project: Project?, startY: Float, context: Context) {
        var yPos = startY
        val headerPaint = createHeaderPaint()
        val textPaint = createTextPaint()
        canvas.drawText("${context.getString(R.string.rep_project)}: ${project?.projectName ?: "N/A"}", 40f, yPos, headerPaint) // Corrected .name to .projectName
        yPos += 20f
        canvas.drawText("${context.getString(R.string.client_label)}: ${project?.clientName ?: "N/A"}", 40f, yPos, textPaint) // Corrected .client to .clientName
        yPos += 20f
        canvas.drawText("${context.getString(R.string.location_label)}: ${project?.location ?: "N/A"}", 40f, yPos, textPaint)
    }

     protected fun drawSectionHeader(canvas: Canvas, title: String, yPos: Float) {
        canvas.drawText(title, 40f, yPos, createHeaderPaint())
    }

    protected fun drawTextPair(canvas: Canvas, label: String, value: String, x1: Float, x2: Float, y: Float, paint: Paint) {
        canvas.drawText("$label: $value", x1, y, paint)
    }


    protected fun saveAndOpenFile(context: Context, document: PdfDocument, fileName: String) {
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
        try {
            document.writeTo(FileOutputStream(file))
            Toast.makeText(context, context.getString(R.string.file_exported_successfully), Toast.LENGTH_LONG).show()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)

        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(context, "Error saving PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            document.close()
        }
    }
}
