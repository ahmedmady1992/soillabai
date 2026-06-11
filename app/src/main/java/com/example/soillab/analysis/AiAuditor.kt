package com.example.soillab.analysis

import com.example.soillab.project.Borehole
import com.example.soillab.kml.KmlPlacemarkEntity
import com.example.soillab.data.AdvancedClassificationResult
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiAuditor @Inject constructor() {

    data class AuditFinding(
        val type: FindingType,
        val message: String,
        val severity: Severity = Severity.MEDIUM,
        val boreholeId: String? = null
    )

    enum class FindingType { LOCATION_MISMATCH, CLASSIFICATION_DISCREPANCY, DATA_GAPS }
    enum class Severity { LOW, MEDIUM, HIGH, CRITICAL }

    /**
     * يحقق في التقارب المكاني بين جسّات المشروع وعناصر KML المستوردة.
     */
    fun auditBoreholeLocations(
        boreholes: List<Borehole>,
        kmlPlacemarks: List<KmlPlacemarkEntity>
    ): List<AuditFinding> {
        val findings = mutableListOf<AuditFinding>()
        
        boreholes.forEach { borehole ->
            val bPos = LatLng(borehole.latitude ?: 0.0, borehole.longitude ?: 0.0)
            if (borehole.latitude == null || borehole.longitude == null) return@forEach

            // البحث عن أقرب علامة KML
            val nearest = kmlPlacemarks.filter { it.geometryType == "POINT" }
                .map { it to SphericalUtil.computeDistanceBetween(bPos, it.coordinates.first()) }
                .minByOrNull { it.second }

            if (nearest != null && nearest.second > 100) { // أكثر من 100 متر فرق
                findings.add(AuditFinding(
                    type = FindingType.LOCATION_MISMATCH,
                    message = "Borehole '${borehole.boreholeName}' is ${nearest.second.toInt()}m away from nearest KML marker '${nearest.first.name}'. Please verify coordinates.",
                    severity = Severity.HIGH,
                    boreholeId = borehole.boreholeId.toString()
                ))
            }
        }
        return findings
    }

    /**
     * يقارن بين تصنيف التربة الفني ووصف الموقع في KML (إذا وجد).
     */
    fun auditClassification(
        borehole: Borehole,
        classification: AdvancedClassificationResult,
        kmlDescription: String?
    ): List<AuditFinding> {
        val findings = mutableListOf<AuditFinding>()
        if (kmlDescription == null) return findings

        val kmlLower = kmlDescription.lowercase()
        val classSymbol = classification.basicClassification.symbol.lowercase()

        // مثال بسيط: إذا كان KML يقول "Sand" والتصنيف "CH" (Clay High Plasticity)
        if (kmlLower.contains("sand") && classSymbol.startsWith("c")) {
            findings.add(AuditFinding(
                type = FindingType.CLASSIFICATION_DISCREPANCY,
                message = "Possible discrepancy: KML description mentions 'Sand' but lab test classified it as '${classification.basicClassification.symbol}'.",
                severity = Severity.MEDIUM,
                boreholeId = borehole.boreholeId.toString()
            ))
        }

        return findings
    }
}
