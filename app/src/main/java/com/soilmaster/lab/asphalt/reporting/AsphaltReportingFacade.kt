package com.soilmaster.lab.asphalt.reporting

import com.soilmaster.lab.asphalt.common.*
import com.soilmaster.lab.data.UserProfile
import com.soilmaster.lab.project.Borehole
import com.soilmaster.lab.project.Project
import com.soilmaster.lab.reports.settings.OrganizationProfile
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
    val blend: AggregateBlendPdfRenderer,
    val batch: AsphaltBatchPdfRenderer
)
