package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.proctor.ProctorResult
import com.example.soillab.reports.engine.renderers.ProctorReportRenderer
import com.example.soillab.reports.engine.renderers.SieveReportRenderer
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.SieveSpecification
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfReportEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val sieveRenderer = SieveReportRenderer(context)
    private val proctorRenderer = ProctorReportRenderer(context)

    fun generateSieveReport(
        project: Project,
        borehole: Borehole,
        result: SieveCalculationResult,
        profile: OrganizationProfile,
        spec: SieveSpecification?,
        testInfo: TestInfo, // 🟢 تم إضافة TestInfo هنا
        file: File
    ) {
        val document = sieveRenderer.generateProfessionalPdf(
            project = project,
            borehole = borehole,
            testInfo = testInfo,
            result = result,
            profile = profile,
            spec = spec,
            sampleType = com.example.soillab.sieveanalysis.SampleType.SOIL // 🟢 افتراضي للتربة، أو يمكنك تمريره من ViewModel
        )
        writeDocument(document, file)
    }

    // ... (باقي الدوال كما هي: generateProctorReport, writeDocument)
    fun generateProctorReport(
        project: Project,
        borehole: Borehole,
        result: ProctorResult,
        profile: OrganizationProfile,
        file: File
    ) {
        val document = proctorRenderer.generateProctorPdf(
            project = project,
            borehole = borehole,
            result = result,
            profile = profile
        )
        writeDocument(document, file)
    }

    private fun writeDocument(document: PdfDocument, file: File) {
        try {
            FileOutputStream(file).use { out -> document.writeTo(out) }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            document.close()
        }
    }
}