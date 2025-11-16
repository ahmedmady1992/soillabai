package com.example.soillab.search

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.aggquality.LAAbrasionReport
import com.example.soillab.aggquality.ParticleShapeReport
import com.example.soillab.aggquality.SandEquivalentReport
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.*
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.ui.AppScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

// نموذج بيانات لنتيجة البحث الموحدة
data class SearchResult(
    val id: String,
    val screen: AppScreen,
    val icon: ImageVector,
    val title: String, // BH-01 / S-1
    val subtitle: String, // Atterberg Limits Report
    val matchInfo: String // "LL = 45.5"
)

// حالة واجهة البحث
data class SearchUiState(
    val searchTerm: String = "",
    val results: List<SearchResult> = emptyList(),
    val isLoading: Boolean = false
)

class SearchViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState = _uiState.asStateFlow()

    private var searchJob: Job? = null

    // يتم استدعاؤها عند كل ضغطة مفتاح
    fun onSearchTermChange(term: String) {
        _uiState.update { it.copy(searchTerm = term) }

        // إلغاء المهمة السابقة
        searchJob?.cancel()

        // إذا كان مصطلح البحث قصيراً، لا تبحث
        if (term.length < 3) {
            _uiState.update { it.copy(isLoading = false, results = emptyList()) }
            return
        }

        // بدء مهمة جديدة مع تأخير (debounce)
        searchJob = viewModelScope.launch(Dispatchers.Default) {
            delay(300L) // تأخير 300 مللي ثانية
            _uiState.update { it.copy(isLoading = true) }
            performSearch(term)
        }
    }

    // دالة البحث الفعلية
    private suspend fun performSearch(term: String) {
        val results = mutableListOf<SearchResult>()

        // 1. البحث في Atterberg
        repository.atterbergReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 2. البحث في CBR
        repository.cbrReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 3. البحث في Sieve
        repository.sieveAnalysisReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 4. البحث في Proctor
        repository.proctorReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 5. البحث في Specific Gravity
        repository.specificGravityReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 6. البحث في Sand Cone
        repository.sandConeReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 7. البحث في LA Abrasion
        repository.laAbrasionReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 8. البحث في Particle Shape
        repository.particleShapeReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 9. البحث في Soundness
        repository.soundnessReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 10. البحث في Clay Lumps
        repository.clayLumpsReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 11. البحث في Sand Equivalent
        repository.sandEquivalentReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 12. البحث في Resilient Modulus
        repository.resilientModulusReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 🟢 13. البحث في Oversize Correction (الإضافة الجديدة)
        repository.oversizeCorrectionReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 🟢 14. البحث في Direct Shear (الإضافة الجديدة)
        repository.directShearReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 🟢 15. البحث في Unconfined (الإضافة الجديدة)
        repository.unconfinedTestReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 🟢 16. البحث في Triaxial (الإضافة الجديدة)
        repository.triaxialTestReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }

        // 🟢 17. البحث في Consolidation (الإضافة الجديدة)
        repository.consolidationTestReports.first()
            .filter { it.matches(term) }
            .forEach { results.add(it.toSearchResult(term)) }


        // تحديث الواجهة بالنتائج
        _uiState.update { it.copy(isLoading = false, results = results.sortedBy { it.title }) } // (فرز أبجدي بسيط للنتائج المدمجة)
    }
}

// --- دوال مساعدة للبحث (تُضاف خارج الكلاس) ---

// Atterberg
private fun AtterbergReport.matches(term: String): Boolean {
    val result = this.calculationResult ?: return false
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            testInfo.sampleDescription.contains(term, true) ||
            result.soilClassification.contains(term, true) ||
            result.liquidLimit?.toString()?.contains(term, true) == true ||
            result.plasticityIndex?.toString()?.contains(term, true) == true
}

private fun AtterbergReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val result = calculationResult!! // آمن بسبب 'matches'
    val match = when {
        info.boreholeNo.contains(term, true) -> info.boreholeNo
        info.sampleNo.contains(term, true) -> info.sampleNo
        result.soilClassification.contains(term, true) -> "Class: ${result.soilClassification}"
        result.liquidLimit?.toString()?.contains(term, true) == true -> "LL: ${result.liquidLimit}"
        result.plasticityIndex?.toString()?.contains(term, true) == true -> "PI: ${result.plasticityIndex}"
        else -> info.sampleDescription.take(30)
    }
    return SearchResult(
        id = id,
        screen = AppScreen.ATTERBERG_LIMITS_TEST,
        icon = Icons.Default.WaterDrop,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "Atterberg Limits",
        matchInfo = match
    )
}

// CBR
private fun CBRReport.matches(term: String): Boolean {
    val info = testParameters.testInfo
    val result = this.result
    return info.boreholeNo.contains(term, true) ||
            info.sampleNo.contains(term, true) ||
            result?.finalCbrValue?.toString()?.contains(term, true) == true
}

private fun CBRReport.toSearchResult(term: String): SearchResult {
    val info = testParameters.testInfo
    val result = this.result
    val match = when {
        info.boreholeNo.contains(term, true) -> info.boreholeNo
        result?.finalCbrValue?.toString()?.contains(term, true) == true -> "CBR: ${result?.finalCbrValue}"
        else -> info.sampleDescription.take(30)
    }
    return SearchResult(
        id = id,
        screen = AppScreen.CBR_TEST,
        icon = Icons.Default.Compress,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "CBR Test",
        matchInfo = match
    )
}

// Sieve
private fun SieveAnalysisReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.classification?.uscs?.groupName?.contains(term, true) == true ||
            result?.classification?.aashto?.groupName?.contains(term, true) == true
}
private fun SieveAnalysisReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val result = this.result
    val match = when {
        info.boreholeNo.contains(term, true) -> info.boreholeNo
        result?.classification?.uscs?.groupName?.contains(term, true) == true -> "USCS: ${result?.classification?.uscs?.groupName}"
        else -> "AASHTO: ${result?.classification?.aashto?.groupName}"
    }
    return SearchResult(id = id, screen = AppScreen.SIEVE_ANALYSIS, icon = Icons.Default.Grain, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Sieve Analysis", matchInfo = match)
}

// Proctor
private fun ProctorReport.matches(term: String): Boolean {
    val result = this.result
    return parameters.testInfo.boreholeNo.contains(term, true) ||
            parameters.testInfo.sampleNo.contains(term, true) ||
            result?.let {
                it.maxDryDensity.toString().contains(term, true) ||
                        it.optimumMoistureContent.toString().contains(term, true)
            } ?: false
}
private fun ProctorReport.toSearchResult(term: String): SearchResult {
    val info = parameters.testInfo
    val result = this.result
    val match = result?.let {
        when {
            it.maxDryDensity.toString().contains(term, true) -> "MDD: ${it.maxDryDensity}"
            it.optimumMoistureContent.toString().contains(term, true) -> "OMC: ${it.optimumMoistureContent}"
            info.boreholeNo.contains(term, true) -> info.boreholeNo
            else -> info.sampleDescription.take(30)
        }
    } ?: info.sampleDescription.take(30)

    return SearchResult(id = id, screen = AppScreen.PROCTOR_TEST, icon = Icons.Default.LineWeight, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Proctor Test", matchInfo = match)
}

// Specific Gravity
private fun SpecificGravityReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.specificGravity.toString().contains(term, true)
}
private fun SpecificGravityReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    return SearchResult(id = id, screen = AppScreen.SPECIFIC_GRAVITY, icon = Icons.Default.Iso, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Specific Gravity", matchInfo = "Gs: ${result?.specificGravity}")
}

// Sand Cone
private fun SandConeReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.dryDensity.toString().contains(term, true) ||
            result?.compactionPercentage?.toString()?.contains(term, true) == true
}
private fun SandConeReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = if (result?.compactionPercentage != null) "Comp: ${result?.compactionPercentage}%" else "Dry Density: ${result?.dryDensity}"
    return SearchResult(id = id, screen = AppScreen.FIELD_DENSITY, icon = Icons.Default.Grass, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Field Density", matchInfo = match)
}

// LA Abrasion
private fun LAAbrasionReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.percentLoss.toString().contains(term, true)
}
private fun LAAbrasionReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    return SearchResult(id = id, screen = AppScreen.LA_ABRASION_TEST, icon = Icons.Default.Diamond, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "L.A. Abrasion", matchInfo = "Loss: ${result?.percentLoss}%")
}

// Particle Shape
private fun ParticleShapeReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.percentExceedingRatio.toString().contains(term, true)
}
private fun ParticleShapeReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    return SearchResult(id = id, screen = AppScreen.PARTICLE_SHAPE_TEST, icon = Icons.Default.AspectRatio, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Particle Shape", matchInfo = "Exceeding: ${result?.percentExceedingRatio}%")
}

// Soundness
private fun SoundnessReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.weightedAverageLoss?.toString()?.contains(term, true) == true
}
private fun SoundnessReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = "Loss: ${result?.weightedAverageLoss}%"
    return SearchResult(id = id, screen = AppScreen.SOUNDNESS_TEST, icon = Icons.Default.AcUnit, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Soundness Test", matchInfo = match)
}

// Clay Lumps
private fun ClayLumpsReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.percentLoss?.toString()?.contains(term, true) == true
}
private fun ClayLumpsReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = "Loss: ${result?.percentLoss}%"
    return SearchResult(id = id, screen = AppScreen.CLAY_LUMPS_TEST, icon = Icons.Default.BubbleChart, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Clay Lumps", matchInfo = match)
}

// Sand Equivalent
private fun SandEquivalentReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.averageResult?.toString()?.contains(term, true) == true
}
private fun SandEquivalentReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = "SE: ${result?.averageResult}%"
    return SearchResult(id = id, screen = AppScreen.SAND_EQUIVALENT_TEST, icon = Icons.Default.Science, title = "${info.boreholeNo} / ${info.sampleNo}", subtitle = "Sand Equivalent", matchInfo = match)
}

// Resilient Modulus
private fun ResilientModulusReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.k1?.toString()?.contains(term, true) == true ||
            result?.k2?.toString()?.contains(term, true) == true
}

private fun ResilientModulusReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = result?.let { "K1: ${it.k1}, K2: ${it.k2}" } ?: "N/A"
    return SearchResult(
        id = id,
        screen = AppScreen.RESILIENT_MODULUS,
        icon = Icons.Default.Analytics,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "Resilient Modulus (Mr)",
        matchInfo = match
    )
}

// 🟢 --- (الإضافة الجديدة) Oversize Correction ---
private fun OversizeCorrectionReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.correctedDryDensity?.toString()?.contains(term, true) == true ||
            result?.correctedWaterContent?.toString()?.contains(term, true) == true
}

private fun OversizeCorrectionReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = result?.let { "γd,T: ${String.format(Locale.US, "%.3f", it.correctedDryDensity)}, wT: ${String.format(Locale.US, "%.1f", it.correctedWaterContent)}%" } ?: "N/A"
    return SearchResult(
        id = id,
        screen = AppScreen.OVERSIZE_CORRECTION,
        icon = Icons.Default.Calculate,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "Oversize Correction", // 🟢 يمكنك استخدام R.string.oversize_correction_title
        matchInfo = match
    )
}

// 🟢 --- (إضافة جديدة) Direct Shear ---
private fun DirectShearReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.peakCohesion?.toString()?.contains(term, true) == true ||
            result?.peakFrictionAngle?.toString()?.contains(term, true) == true
}

private fun DirectShearReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = result?.let { "c: ${String.format(Locale.US, "%.1f", it.peakCohesion)}, φ: ${String.format(Locale.US, "%.1f", it.peakFrictionAngle)}°" } ?: "N/A"
    return SearchResult(
        id = id,
        screen = AppScreen.DIRECT_SHEAR,
        icon = Icons.Default.ContentCut,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "Direct Shear Test",
        matchInfo = match
    )
}

// 🟢 --- (إضافة جديدة) Unconfined Compression ---
private fun UnconfinedTestReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.unconfinedCompressiveStrength?.toString()?.contains(term, true) == true
}

private fun UnconfinedTestReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = result?.let { "Qu: ${String.format(Locale.US, "%.1f", it.unconfinedCompressiveStrength)} kPa" } ?: "N/A"
    return SearchResult(
        id = id,
        screen = AppScreen.UNCONFINED_TEST,
        icon = Icons.Default.VerticalAlignCenter,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "Unconfined Compression",
        matchInfo = match
    )
}

// 🟢 --- (إضافة جديدة) Triaxial Test ---
private fun TriaxialTestReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.cohesion?.toString()?.contains(term, true) == true ||
            result?.frictionAngle?.toString()?.contains(term, true) == true
}

private fun TriaxialTestReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = result?.let { "c: ${String.format(Locale.US, "%.1f", it.cohesion)}, φ: ${String.format(Locale.US, "%.1f", it.frictionAngle)}°" } ?: "N/A"
    return SearchResult(
        id = id,
        screen = AppScreen.TRIAXIAL_TEST,
        icon = Icons.Default.DonutLarge,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "UU Triaxial Test",
        matchInfo = match
    )
}

// 🟢 --- (إضافة جديدة) Consolidation Test ---
private fun ConsolidationTestReport.matches(term: String): Boolean {
    return testInfo.boreholeNo.contains(term, true) ||
            testInfo.sampleNo.contains(term, true) ||
            result?.compressionIndex?.toString()?.contains(term, true) == true ||
            result?.preconsolidationPressure?.toString()?.contains(term, true) == true
}

private fun ConsolidationTestReport.toSearchResult(term: String): SearchResult {
    val info = testInfo
    val match = result?.let { "Cc: ${String.format(Locale.US, "%.3f", it.compressionIndex)}, Pc: ${String.format(Locale.US, "%.1f", it.preconsolidationPressure)}" } ?: "N/A"
    return SearchResult(
        id = id,
        screen = AppScreen.CONSOLIDATION_TEST,
        icon = Icons.Default.ArrowDownward,
        title = "${info.boreholeNo} / ${info.sampleNo}",
        subtitle = "Consolidation Test",
        matchInfo = match
    )
}