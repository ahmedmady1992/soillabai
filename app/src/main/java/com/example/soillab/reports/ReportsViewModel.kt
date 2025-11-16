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
enum class FilterType { ALL, ATTERBERG, CBR, SIEVE, PROCTOR, GS, FIELD_DENSITY, AGG_QUALITY, RESILIENT_MODULUS }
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
                repository.resilientModulusReports, // 🟢 (إضافة)
                _searchTerm,
                _filterType,
                _sortState
            ) { values ->
                // 🟢 (تصحيح) إضافة تحويل نوع (Cast) صريح لحل خطأ List<Any>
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

                // استخراج قيم البحث/التصفية/الفرز
                val term = values[12] as String
                val filter = values[13] as FilterType
                val sort = values[14] as SortState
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
    fun deleteResilientModulusReport(reportId: String) { viewModelScope.launch { repository.deleteResilientModulusReport(reportId) } } // 🟢 (إضافة)
}
