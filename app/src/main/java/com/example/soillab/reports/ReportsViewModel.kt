package com.example.soillab.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

// --- تعدادات للفرز والتصفية ---
// 🟢 (تعديل) إضافة OVERSIZE_CORRECTION و SHEAR_STRENGTH و SETTLEMENT
enum class FilterType {
    ALL, ATTERBERG, CBR, SIEVE, PROCTOR, GS, FIELD_DENSITY, AGG_QUALITY, RESILIENT_MODULUS, OVERSIZE_CORRECTION,
    SHEAR_STRENGTH, SETTLEMENT
}
enum class SortOption { DATE, BOREHOLE }
enum class SortDirection { DESC, ASC }

// حالة الفرز الحالية
data class SortState(val option: SortOption = SortOption.DATE, val direction: SortDirection = SortDirection.DESC)

// حالة واجهة مركز التقارير
data class ReportsUiState(
    val atterbergReports: List<AtterbergReportSummary> = emptyList(),
    val cbrReports: List<CBRReport> = emptyList(),
    val sieveReports: List<SieveAnalysisReport> = emptyList(),
    val proctorReports: List<ProctorReport> = emptyList(),
    val gsReports: List<SpecificGravityReport> = emptyList(),
    val sandConeReports: List<SandConeReport> = emptyList(),
    // --- جودة الركام ---
    val laAbrasionReports: List<LAAbrasionReport> = emptyList(),
    val particleShapeReports: List<ParticleShapeReport> = emptyList(),
    val soundnessTestReports: List<SoundnessReport> = emptyList(),
    val clayLumpsReports: List<ClayLumpsReport> = emptyList(),
    val sandEquivalentReports: List<SandEquivalentReport> = emptyList(),
    // --- معامل المرونة ---
    val resilientModulusReports: List<ResilientModulusReport> = emptyList(),
    // 🟢 (إضافة جديدة)
    val oversizeCorrectionReports: List<OversizeCorrectionReport> = emptyList(),
    // 🟢 (إضافة 4 قوائم جديدة)
    val directShearReports: List<DirectShearReport> = emptyList(),
    val unconfinedTestReports: List<UnconfinedTestReport> = emptyList(),
    val triaxialTestReports: List<TriaxialTestReport> = emptyList(),
    val consolidationTestReports: List<ConsolidationTestReport> = emptyList(),

    val isLoading: Boolean = true,
    val searchTerm: String = "",
    val filterType: FilterType = FilterType.ALL,
    val sortState: SortState = SortState()
)

// --- ViewModel لمركز التقارير ---
class ReportsViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState = _uiState.asStateFlow()

    private val _searchTerm = MutableStateFlow("")
    private val _filterType = MutableStateFlow(FilterType.ALL)
    private val _sortState = MutableStateFlow(SortState())

    init {
        viewModelScope.launch {
            combine(
                repository.atterbergReports,
                repository.cbrReports,
                repository.sieveAnalysisReports,
                repository.proctorReports,
                repository.specificGravityReports,
                repository.sandConeReports,
                repository.laAbrasionReports,
                repository.particleShapeReports,
                repository.soundnessReports,
                repository.clayLumpsReports,
                repository.sandEquivalentReports,
                repository.resilientModulusReports,
                repository.oversizeCorrectionReports, // 🟢 (إضافة جديدة)
                // 🟢 (إضافة 4 flows جديدة)
                repository.directShearReports,
                repository.unconfinedTestReports,
                repository.triaxialTestReports,
                repository.consolidationTestReports,
                _searchTerm,
                _filterType,
                _sortState
            ) { values ->
                @Suppress("UNCHECKED_CAST") val atterbergList = values[0] as List<AtterbergReport>
                @Suppress("UNCHECKED_CAST") val cbrList = values[1] as List<CBRReport>
                @Suppress("UNCHECKED_CAST") val sieveList = values[2] as List<SieveAnalysisReport>
                @Suppress("UNCHECKED_CAST") val proctorList = values[3] as List<ProctorReport>
                @Suppress("UNCHECKED_CAST") val gsList = values[4] as List<SpecificGravityReport>
                @Suppress("UNCHECKED_CAST") val sandConeList = values[5] as List<SandConeReport>
                @Suppress("UNCHECKED_CAST") val laAbrasionList = values[6] as List<LAAbrasionReport>
                @Suppress("UNCHECKED_CAST") val particleShapeList = values[7] as List<ParticleShapeReport>
                @Suppress("UNCHECKED_CAST") val soundnessList = values[8] as List<SoundnessReport>
                @Suppress("UNCHECKED_CAST") val clayLumpsList = values[9] as List<ClayLumpsReport>
                @Suppress("UNCHECKED_CAST") val sandEquivalentList = values[10] as List<SandEquivalentReport>
                @Suppress("UNCHECKED_CAST") val resilientModulusList = values[11] as List<ResilientModulusReport>
                @Suppress("UNCHECKED_CAST") val oversizeCorrectionList = values[12] as List<OversizeCorrectionReport>
                // 🟢 (إضافة 4 lists جديدة)
                @Suppress("UNCHECKED_CAST") val directShearList = values[13] as List<DirectShearReport>
                @Suppress("UNCHECKED_CAST") val unconfinedTestList = values[14] as List<UnconfinedTestReport>
                @Suppress("UNCHECKED_CAST") val triaxialTestList = values[15] as List<TriaxialTestReport>
                @Suppress("UNCHECKED_CAST") val consolidationTestList = values[16] as List<ConsolidationTestReport>

                // استخراج قيم البحث/التصفية/الفرز
                val term = values[17] as String // 🟢 (تحديث الفهرس)
                val filter = values[18] as FilterType // 🟢 (تحديث الفهرس)
                val sort = values[19] as SortState // 🟢 (تحديث الفهرس)
                val atterbergSummaries = atterbergList.map { it.summary }

                // التصفية
                val filteredAtterberg = if (filter == FilterType.ALL || filter == FilterType.ATTERBERG) atterbergSummaries else emptyList()
                val filteredCbr = if (filter == FilterType.ALL || filter == FilterType.CBR) cbrList else emptyList()
                val filteredSieve = if (filter == FilterType.ALL || filter == FilterType.SIEVE) sieveList else emptyList()
                val filteredProctor = if (filter == FilterType.ALL || filter == FilterType.PROCTOR) proctorList else emptyList()
                val filteredGs = if (filter == FilterType.ALL || filter == FilterType.GS) gsList else emptyList()
                val filteredSandCone = if (filter == FilterType.ALL || filter == FilterType.FIELD_DENSITY) sandConeList else emptyList()

                val filteredLaAbrasion = if (filter == FilterType.ALL || filter == FilterType.AGG_QUALITY) laAbrasionList else emptyList()
                val filteredParticleShape = if (filter == FilterType.ALL || filter == FilterType.AGG_QUALITY) particleShapeList else emptyList()
                val filteredSoundness = if (filter == FilterType.ALL || filter == FilterType.AGG_QUALITY) soundnessList else emptyList()
                val filteredClayLumps = if (filter == FilterType.ALL || filter == FilterType.AGG_QUALITY) clayLumpsList else emptyList()
                val filteredSandEquivalent = if (filter == FilterType.ALL || filter == FilterType.AGG_QUALITY) sandEquivalentList else emptyList()
                val filteredResilientModulus = if (filter == FilterType.ALL || filter == FilterType.RESILIENT_MODULUS) resilientModulusList else emptyList()
                val filteredOversizeCorrection = if (filter == FilterType.ALL || filter == FilterType.OVERSIZE_CORRECTION) oversizeCorrectionList else emptyList()
                // 🟢 (إضافة فلاتر جديدة)
                val filteredDirectShear = if (filter == FilterType.ALL || filter == FilterType.SHEAR_STRENGTH) directShearList else emptyList()
                val filteredUnconfined = if (filter == FilterType.ALL || filter == FilterType.SHEAR_STRENGTH) unconfinedTestList else emptyList()
                val filteredTriaxial = if (filter == FilterType.ALL || filter == FilterType.SHEAR_STRENGTH) triaxialTestList else emptyList()
                val filteredConsolidation = if (filter == FilterType.ALL || filter == FilterType.SETTLEMENT) consolidationTestList else emptyList()


                // البحث
                val searchedAtterberg = filteredAtterberg.filter { it.boreholeNo.contains(term, true) || it.sampleNo.contains(term, true) }
                val searchedCbr = filteredCbr.filter { it.testParameters.testInfo.boreholeNo.contains(term, true) }
                val searchedSieve = filteredSieve.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedProctor = filteredProctor.filter { it.parameters.testInfo.boreholeNo.contains(term, true) }
                val searchedGs = filteredGs.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedSandCone = filteredSandCone.filter { it.testInfo.boreholeNo.contains(term, true) }

                val searchedLaAbrasion = filteredLaAbrasion.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedParticleShape = filteredParticleShape.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedSoundness = filteredSoundness.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedClayLumps = filteredClayLumps.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedSandEquivalent = filteredSandEquivalent.filter { it.testInfo.boreholeNo.contains(term, true) }

                val searchedResilientModulus = filteredResilientModulus.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedOversizeCorrection = filteredOversizeCorrection.filter { it.testInfo.boreholeNo.contains(term, true) }
                // 🟢 (إضافة بحث جديد)
                val searchedDirectShear = filteredDirectShear.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedUnconfined = filteredUnconfined.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedTriaxial = filteredTriaxial.filter { it.testInfo.boreholeNo.contains(term, true) }
                val searchedConsolidation = filteredConsolidation.filter { it.testInfo.boreholeNo.contains(term, true) }


                // الفرز
                ReportsUiState(
                    atterbergReports = sortAtterberg(searchedAtterberg, sort),
                    cbrReports = sortCbr(searchedCbr, sort),
                    sieveReports = sortSieve(searchedSieve, sort),
                    proctorReports = sortProctor(searchedProctor, sort),
                    gsReports = sortGs(searchedGs, sort),
                    sandConeReports = sortSandCone(searchedSandCone, sort),
                    laAbrasionReports = sortLaAbrasion(searchedLaAbrasion, sort),
                    particleShapeReports = sortParticleShape(searchedParticleShape, sort),
                    soundnessTestReports = sortSoundness(searchedSoundness, sort),
                    clayLumpsReports = sortClayLumps(searchedClayLumps, sort),
                    sandEquivalentReports = sortSandEquivalent(searchedSandEquivalent, sort),
                    resilientModulusReports = sortResilientModulus(searchedResilientModulus, sort),
                    oversizeCorrectionReports = sortOversizeCorrection(searchedOversizeCorrection, sort),
                    // 🟢 (إضافة 4 قوائم جديدة)
                    directShearReports = sortDirectShear(searchedDirectShear, sort),
                    unconfinedTestReports = sortUnconfinedTest(searchedUnconfined, sort),
                    triaxialTestReports = sortTriaxialTest(searchedTriaxial, sort),
                    consolidationTestReports = sortConsolidationTest(searchedConsolidation, sort),
                    isLoading = false,
                    searchTerm = term,
                    filterType = filter,
                    sortState = sort
                )
            }.collect { combinedState -> _uiState.value = combinedState }
        }
    }

    // --- دوال الفرز (مفصلة للتوضيح) ---
    private fun sortAtterberg(list: List<AtterbergReportSummary>, sort: SortState): List<AtterbergReportSummary> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testDate } else list.sortedBy { it.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.boreholeNo } else list.sortedBy { it.boreholeNo }
        }
    }

    private fun sortCbr(list: List<CBRReport>, sort: SortState): List<CBRReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testParameters.testInfo.testDate } else list.sortedBy { it.testParameters.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testParameters.testInfo.boreholeNo } else list.sortedBy { it.testParameters.testInfo.boreholeNo }
        }
    }

    // 🟢 (إضافة جديدة) دالة فرز لـ Oversize Correction
    private fun sortOversizeCorrection(list: List<OversizeCorrectionReport>, sort: SortState): List<OversizeCorrectionReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortSieve(list: List<SieveAnalysisReport>, sort: SortState): List<SieveAnalysisReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortProctor(list: List<ProctorReport>, sort: SortState): List<ProctorReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.parameters.testInfo.testDate } else list.sortedBy { it.parameters.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.parameters.testInfo.boreholeNo } else list.sortedBy { it.parameters.testInfo.boreholeNo }
        }
    }

    private fun sortGs(list: List<SpecificGravityReport>, sort: SortState): List<SpecificGravityReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortSandCone(list: List<SandConeReport>, sort: SortState): List<SandConeReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortLaAbrasion(list: List<LAAbrasionReport>, sort: SortState): List<LAAbrasionReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortParticleShape(list: List<ParticleShapeReport>, sort: SortState): List<ParticleShapeReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortSoundness(list: List<SoundnessReport>, sort: SortState): List<SoundnessReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortClayLumps(list: List<ClayLumpsReport>, sort: SortState): List<ClayLumpsReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortSandEquivalent(list: List<SandEquivalentReport>, sort: SortState): List<SandEquivalentReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortResilientModulus(list: List<ResilientModulusReport>, sort: SortState): List<ResilientModulusReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    // 🟢 (إضافة 4 دوال فرز جديدة)
    private fun sortDirectShear(list: List<DirectShearReport>, sort: SortState): List<DirectShearReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortUnconfinedTest(list: List<UnconfinedTestReport>, sort: SortState): List<UnconfinedTestReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortTriaxialTest(list: List<TriaxialTestReport>, sort: SortState): List<TriaxialTestReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    private fun sortConsolidationTest(list: List<ConsolidationTestReport>, sort: SortState): List<ConsolidationTestReport> {
        return when (sort.option) {
            SortOption.DATE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.testDate } else list.sortedBy { it.testInfo.testDate }
            SortOption.BOREHOLE -> if (sort.direction == SortDirection.DESC) list.sortedByDescending { it.testInfo.boreholeNo } else list.sortedBy { it.testInfo.boreholeNo }
        }
    }

    // دوال التحديث والحذف
    fun onSearchTermChange(term: String) { _searchTerm.value = term }
    fun onFilterChange(filter: FilterType) { _filterType.value = filter }
    fun onSortChange(sort: SortState) { _sortState.value = sort }

    fun deleteAtterbergReport(reportId: String) { viewModelScope.launch { repository.deleteAtterbergReport(reportId) } }
    fun deleteCBRReport(reportId: String) { viewModelScope.launch { repository.deleteCBRReport(reportId) } }
    fun deleteSieveAnalysisReport(reportId: String) { viewModelScope.launch { repository.deleteSieveAnalysisReport(reportId) } }
    fun deleteProctorReport(reportId: String) { viewModelScope.launch { repository.deleteProctorReport(reportId) } }
    fun deleteSpecificGravityReport(reportId: String) { viewModelScope.launch { repository.deleteSpecificGravityReport(reportId) } }
    fun deleteSandConeReport(reportId: String) { viewModelScope.launch { repository.deleteSandConeReport(reportId) } }
    fun deleteLAAbrasionReport(reportId: String) { viewModelScope.launch { repository.deleteLAAbrasionReport(reportId) } }
    fun deleteParticleShapeReport(reportId: String) { viewModelScope.launch { repository.deleteParticleShapeReport(reportId) } }
    fun deleteSoundnessReport(reportId: String) { viewModelScope.launch { repository.deleteSoundnessReport(reportId) } }
    fun deleteClayLumpsReport(reportId: String) { viewModelScope.launch { repository.deleteClayLumpsReport(reportId) } }
    fun deleteSandEquivalentReport(reportId: String) { viewModelScope.launch { repository.deleteSandEquivalentReport(reportId) } }
    fun deleteResilientModulusReport(reportId: String) { viewModelScope.launch { repository.deleteResilientModulusReport(reportId) } }
    fun deleteOversizeCorrectionReport(reportId: String) { viewModelScope.launch { repository.deleteOversizeCorrectionReport(reportId) } } // 🟢 (إضافة جديدة)

    // 🟢 (إضافة 4 دوال حذف جديدة)
    fun deleteDirectShearReport(reportId: String) { viewModelScope.launch { repository.deleteDirectShearReport(reportId) } }
    fun deleteUnconfinedTestReport(reportId: String) { viewModelScope.launch { repository.deleteUnconfinedTestReport(reportId) } }
    fun deleteTriaxialTestReport(reportId: String) { viewModelScope.launch { repository.deleteTriaxialTestReport(reportId) } }
    fun deleteConsolidationTestReport(reportId: String) { viewModelScope.launch { repository.deleteConsolidationTestReport(reportId) } }
}