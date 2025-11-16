package com.example.soillab.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

// 🟢 --- (جديد) نسخ تعدادات الفرز والتصفية من ReportsViewModel ---
enum class BoreholeFilterType { ALL, ATTERBERG, CBR, SIEVE, PROCTOR, GS, FIELD_DENSITY, AGG_QUALITY, RESILIENT_MODULUS }
enum class BoreholeSortOption { DATE, BOREHOLE }
enum class BoreholeSortDirection { DESC, ASC }
data class BoreholeSortState(val option: BoreholeSortOption = BoreholeSortOption.DATE, val direction: BoreholeSortDirection = BoreholeSortDirection.DESC)
// --- نهاية النسخ ---


/**
 * 🟢 (جديد) حالة الواجهة الجديدة لـ BoreholeDetailsScreen.
 * هذه الحالة خاصة بجسّة واحدة فقط وتقاريرها.
 */
data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val isLoading: Boolean = true,
    val searchTerm: String = "",
    val filterType: BoreholeFilterType = BoreholeFilterType.ALL,
    val sortState: BoreholeSortState = BoreholeSortState(),

    // قوائم لجميع أنواع التقارير الـ 12
    val atterbergReports: List<AtterbergReport> = emptyList(),
    val cbrReports: List<CBRReport> = emptyList(),
    val sieveReports: List<SieveAnalysisReport> = emptyList(),
    val proctorReports: List<ProctorReport> = emptyList(),
    val gsReports: List<SpecificGravityReport> = emptyList(),
    val sandConeReports: List<SandConeReport> = emptyList(),
    val laAbrasionReports: List<LAAbrasionReport> = emptyList(),
    val particleShapeReports: List<ParticleShapeReport> = emptyList(),
    val soundnessReports: List<SoundnessReport> = emptyList(),
    val clayLumpsReports: List<ClayLumpsReport> = emptyList(),
    val sandEquivalentReports: List<SandEquivalentReport> = emptyList(),
    val resilientModulusReports: List<ResilientModulusReport> = emptyList()
)

/**
 * 🟢 (معدل) ViewModel لإدارة "تفاصيل جسّة واحدة" (Borehole Details)
 * يجلب الجسّة نفسها وجميع تقاريرها المرتبطة.
 */
class BoreholeViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(BoreholeDetailsUiState())
    val uiState = _uiState.asStateFlow()

    private var currentBoreholeId: String? = null

    // Flows داخلية للتحكم بالفلترة
    private val _searchTerm = MutableStateFlow("")
    private val _filterType = MutableStateFlow(BoreholeFilterType.ALL)
    private val _sortState = MutableStateFlow(BoreholeSortState())

    /**
     * 🟢 (جديد) الدالة الرئيسية الجديدة لجلب جميع تفاصيل الجسّة.
     */
    fun loadBoreholeDetails(boreholeId: String) {
        if (boreholeId == currentBoreholeId && !_uiState.value.isLoading) return // تم التحميل مسبقاً
        currentBoreholeId = boreholeId

        viewModelScope.launch {
            // 1. جلب معلومات الجسّة نفسها (مرة واحدة)
            val borehole = repository.getBoreholeById(boreholeId)
            _uiState.update { it.copy(borehole = borehole, isLoading = true) }

            // 2. دمج (Combine) جميع تدفقات (Flows) التقارير الـ 12 المرتبطة بهذه الجسّة
            combine(
                repository.getAtterbergReportsForBorehole(boreholeId),
                repository.getCBRReportsForBorehole(boreholeId),
                repository.getSieveAnalysisReportsForBorehole(boreholeId),
                repository.getProctorReportsForBorehole(boreholeId),
                repository.getSpecificGravityReportsForBorehole(boreholeId),
                repository.getSandConeReportsForBorehole(boreholeId),
                repository.getLaAbrasionReportsForBorehole(boreholeId),
                repository.getParticleShapeReportsForBorehole(boreholeId),
                repository.getSoundnessReportsForBorehole(boreholeId),
                repository.getClayLumpsReportsForBorehole(boreholeId),
                repository.getSandEquivalentReportsForBorehole(boreholeId),
                repository.getResilientModulusReportsForBorehole(boreholeId),
                _searchTerm,
                _filterType,
                _sortState
            ) { reports ->
                @Suppress("UNCHECKED_CAST")
                val atterbergList = reports[0] as List<AtterbergReport>
                @Suppress("UNCHECKED_CAST")
                val cbrList = reports[1] as List<CBRReport>
                @Suppress("UNCHECKED_CAST")
                val sieveList = reports[2] as List<SieveAnalysisReport>
                @Suppress("UNCHECKED_CAST")
                val proctorList = reports[3] as List<ProctorReport>
                @Suppress("UNCHECKED_CAST")
                val gsList = reports[4] as List<SpecificGravityReport>
                @Suppress("UNCHECKED_CAST")
                val sandConeList = reports[5] as List<SandConeReport>
                @Suppress("UNCHECKED_CAST")
                val laList = reports[6] as List<LAAbrasionReport>
                @Suppress("UNCHECKED_CAST")
                val shapeList = reports[7] as List<ParticleShapeReport>
                @Suppress("UNCHECKED_CAST")
                val soundnessList = reports[8] as List<SoundnessReport>
                @Suppress("UNCHECKED_CAST")
                val clayList = reports[9] as List<ClayLumpsReport>
                @Suppress("UNCHECKED_CAST")
                val sandEqList = reports[10] as List<SandEquivalentReport>
                @Suppress("UNCHECKED_CAST")
                val mrList = reports[11] as List<ResilientModulusReport>

                val term = reports[12] as String
                val filter = reports[13] as BoreholeFilterType
                val sort = reports[14] as BoreholeSortState

                // تطبيق التصفية والبحث (مثال بسيط للبحث بالوصف)
                // (يمكن توسيع منطق البحث لاحقاً ليشمل كل تقرير)
                val filterPredicate: (TestInfo) -> Boolean = {
                    it.sampleDescription.contains(term, true) ||
                            it.sampleNo.contains(term, true) ||
                            it.boreholeNo.contains(term, true)
                }

                _uiState.value.copy(
                    borehole = borehole,
                    isLoading = false,
                    searchTerm = term,
                    filterType = filter,
                    sortState = sort,

                    atterbergReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.ATTERBERG) atterbergList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    cbrReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.CBR) cbrList.filter { filterPredicate(it.testParameters.testInfo) } else emptyList(),
                    sieveReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.SIEVE) sieveList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    proctorReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.PROCTOR) proctorList.filter { filterPredicate(it.parameters.testInfo) } else emptyList(),
                    gsReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.GS) gsList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    sandConeReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.FIELD_DENSITY) sandConeList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    laAbrasionReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.AGG_QUALITY) laList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    particleShapeReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.AGG_QUALITY) shapeList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    soundnessReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.AGG_QUALITY) soundnessList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    clayLumpsReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.AGG_QUALITY) clayList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    sandEquivalentReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.AGG_QUALITY) sandEqList.filter { filterPredicate(it.testInfo) } else emptyList(),
                    resilientModulusReports = if (filter == BoreholeFilterType.ALL || filter == BoreholeFilterType.RESILIENT_MODULUS) mrList.filter { filterPredicate(it.testInfo) } else emptyList()

                    // (ملاحظة: لم يتم تطبيق الفرز Sort بعد، يمكن إضافته هنا بنفس منطق ReportsViewModel)
                )
            }.collect {
                _uiState.value = it
            }
        }
    }

    // --- دوال التحكم بالفلترة ---
    fun onSearchTermChange(term: String) { _searchTerm.value = term }
    fun onFilterChange(filter: BoreholeFilterType) { _filterType.value = filter }
    fun onSortChange(sort: BoreholeSortState) { _sortState.value = sort }

    // --- دوال الحذف (لكل نوع تقرير) ---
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
}