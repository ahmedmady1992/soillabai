
package com.example.soillab.reports

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.soillab.R
import com.example.soillab.project.Project
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

abstract class ReportRenderer {

    companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
    }

    protected fun createTitlePaint(): Paint = Paint().apply {
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    protected fun createHeaderPaint(): Paint = Paint().apply {
        textSize = 14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        color = Color.BLACK
        isAntiAlias = true
    }

    protected fun createTextPaint(): Paint = Paint().apply {
        textSize = 11f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        color = Color.BLACK
        isAntiAlias = true
    }

    protected fun drawHeader(canvas: Canvas, title: String): Float {
        canvas.drawText(title, (PAGE_WIDTH / 2).toFloat(), 80f, createTitlePaint())
        return 120f
    }

    protected fun drawProjectInfo(canvas: Canvas, project: Project?, startY: Float, context: Context): Float {
        var yPos = startY
        val headerPaint = createHeaderPaint()
        val textPaint = createTextPaint()
        canvas.drawText("${context.getString(R.string.rep_project)}: ${project?.projectName ?: "N/A"}", 40f, yPos, headerPaint)
        yPos += 20f
        canvas.drawText("${context.getString(R.string.client_label)}: ${project?.clientName ?: "N/A"}", 40f, yPos, textPaint)
        yPos += 20f
        canvas.drawText("${context.getString(R.string.location_label)}: ${project?.location ?: "N/A"}", 40f, yPos, textPaint)
        return yPos
    }

     protected fun drawSectionHeader(canvas: Canvas, title: String, yPos: Float) {
        val paint = createHeaderPaint().apply { color = Color.parseColor("#1A237E") }
        canvas.drawText(title, 40f, yPos, paint)
        canvas.drawLine(40f, yPos + 5f, PAGE_WIDTH - 40f, yPos + 5f, Paint().apply { color = Color.LTGRAY; strokeWidth = 1f })
    }

    protected fun drawTextPair(canvas: Canvas, label: String, value: String, x1: Float, x2: Float, y: Float, paint: Paint) {
        val labelPaint = Paint(paint).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        val valuePaint = Paint(paint).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        
        canvas.drawText("$label:", x1, y, labelPaint)
        canvas.drawText(value, x2, y, valuePaint)
    }


    protected fun saveAndOpenFile(context: Context, document: PdfDocument, fileName: String) {
        val tempFile = File(context.cacheDir, fileName)
        try {
            document.writeTo(FileOutputStream(tempFile))
            document.close()

            val publicUri = saveToPublicDownloads(context, tempFile, fileName)
            if (publicUri != null) {
                Toast.makeText(context, context.getString(R.string.file_exported_successfully), Toast.LENGTH_LONG).show()
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(publicUri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }

        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(context, "Error saving PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveToPublicDownloads(context: Context, tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        uri?.let {
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
        }
        return uri
    }
}
