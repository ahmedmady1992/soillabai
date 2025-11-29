package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.pdf.PdfDocument
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.reports.engine.renderers.SieveReportRenderer
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.SieveSpecification
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

/**
 * المحرك المركزي لتوليد ملفات PDF.
 * يقوم بتهيئة المستند وتوجيه البيانات إلى الـ Renderer المناسب.
 */
class PdfReportEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun generateSieveReport(
        project: Project,
        borehole: Borehole,
        result: SieveCalculationResult,
        profile: OrganizationProfile,
        spec: SieveSpecification?,
        testInfo: TestInfo,
        file: File
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = document.startPage(pageInfo)

        // 🟢 استدعاء الـ Renderer الصحيح
        val renderer = SieveReportRenderer()
        renderer.render(
            page = page,
            project = project,
            borehole = borehole,
            testInfo = testInfo,
            result = result,
            profile = profile,
            spec = spec
        )

        document.finishPage(page)

        try {
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
    }
}
