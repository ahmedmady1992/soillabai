package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import com.example.soillab.R
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.reports.engine.renderers.AtterbergReportRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdfReportGenerator(private val context: Context) {

    private val reportHeaderRenderer = ReportHeaderRenderer()
    private val atterbergRenderer = AtterbergReportRenderer(context)
    private val reportFooterRenderer = ReportFooterRenderer()

    suspend fun createAtterbergPdf(report: AtterbergReport): Result<Uri> {
        Log.d("PdfReportGenerator", "Starting Atterberg PDF creation for test ID: ${report.testId}")
        if (report.calculationResult == null) {
            Log.w("PdfReportGenerator", "CalculationResult is null for test ID: ${report.testId}")
        }
        
        return withContext(Dispatchers.IO) {
            try {
                val document = PdfDocument()
                val pageHeight = 1120 // A4 portrait height
                val pageWidth = 792  // A4 portrait width
                val margin = 40f

                // --- Page 1 ---
                Log.d("PdfReportGenerator", "Creating page 1")
                var pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                var page1 = document.startPage(pageInfo1)
                var canvas1 = page1.canvas

                var currentY = margin
                reportHeaderRenderer.drawHeader(context, canvas1, currentY, pageWidth - 2 * margin, report.testInfo, context.getString(R.string.rep_atterberg_title))
                currentY += reportHeaderRenderer.headerHeight

                atterbergRenderer.renderPageOne(canvas1, currentY, pageWidth - 2 * margin, report)
                
                reportFooterRenderer.drawFooter(context, canvas1, pageHeight.toFloat(), pageWidth.toFloat())

                document.finishPage(page1)
                Log.d("PdfReportGenerator", "Finished page 1")

                // --- Page 2 (Charts) ---
                Log.d("PdfReportGenerator", "Creating page 2")
                val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
                val page2 = document.startPage(pageInfo2)
                val canvas2 = page2.canvas

                currentY = margin
                atterbergRenderer.renderPageTwo(canvas2, currentY, pageWidth - 2 * margin, report)
                reportFooterRenderer.drawFooter(context, canvas2, pageHeight.toFloat(), pageWidth.toFloat())


                document.finishPage(page2)
                Log.d("PdfReportGenerator", "Finished page 2")


                // Save the document to a public directory
                val reportsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "reports")
                if (!reportsDir.exists()) {
                    reportsDir.mkdirs()
                }

                val fileName = "atterberg_report_${report.testInfo.sampleNo}_${report.testId.substring(0, 5)}.pdf"
                val file = File(reportsDir, fileName)
                Log.d("PdfReportGenerator", "Saving PDF to: ${file.absolutePath}")
                
                FileOutputStream(file).use {
                    document.writeTo(it)
                }
                document.close()
                Log.d("PdfReportGenerator", "PDF saved successfully")
                
                // Use FileProvider to create a content URI
                val authority = "${context.packageName}.provider"
                val uri = FileProvider.getUriForFile(context, authority, file)
                Log.d("PdfReportGenerator", "PDF URI created: $uri")

                Result.success(uri)

            } catch (e: Exception) {
                Log.e("PdfReportGenerator", "Error creating Atterberg PDF", e)
                e.printStackTrace()
                Result.failure(e)
            }
        }
    }
}
