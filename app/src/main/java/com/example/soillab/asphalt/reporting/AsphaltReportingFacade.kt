package com.example.soillab.asphalt.reporting

import com.example.soillab.asphalt.common.*
import com.example.soillab.data.UserProfile
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.settings.OrganizationProfile
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AsphaltReportingFacade @Inject constructor(
    val marshallDesign: MarshallDesignPdfRenderer,
    val marshallTest: MarshallTestPdfRenderer,
    val extraction: ExtractionPdfRenderer,
    val superpave: SuperpavePdfRenderer,
    val control: AsphaltControlPdfRenderer,
    val jmf: JmfPdfRenderer,
    val blend: AggregateBlendPdfRenderer
)
