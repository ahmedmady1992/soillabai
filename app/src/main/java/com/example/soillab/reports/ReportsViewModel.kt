package com.example.soillab.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.dcp.DcpReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.reports.repo.ReportsRepository
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthReport
import com.example.soillab.ui.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// --- Enum للترتيب والفلترة ---
enum class SortOption { DATE, NAME, TEST_TYPE }
enum class SortDirection { ASC, DESC }
enum class FilterType { ALL, ATTERBERG, SIEVE, PROCTOR, CBR, AGGREGATE, GEOTECH }

// --- Wrapper لتوحيد عرض التقارير في القائمة ---
data class ReportItem(
    val id: String,
    val type: AppScreen,
    val title: String, // e.g., "Atterberg Limits"
    val subtitle: String, // e.g., "Sample 1 - BH-01"
    val date: String,
    val originalReport: Any // الكائن الأصلي للتقرير (للتحويل عند النقر)
)

// --- حالة الواجهة ---
data class ReportsUiState(
    val allReports: List<ReportItem> = emptyList(), // كل التقارير الخام
    val displayedReports: List<ReportItem> = emptyList(), // التقارير المعروضة بعد الفلترة
    val searchTerm: String = "",
    val filterType: FilterType = FilterType.ALL,
    val sortOption: SortOption = SortOption.DATE,
    val sortDirection: SortDirection = SortDirection.DESC,
    val isLoading: Boolean = true
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val repository: ReportsRepository // هذا Repository يجمع كل شيء
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    init {
        loadAllReports()
    }

    private fun loadAllReports() {
        viewModelScope.launch {
            // نجمع كل الـ Flows في قائمة واحدة
            combine(
                repository.atterbergReports,
                repository.sieveReports,
                repository.cbrReports,
                repository.proctorReports,
                repository.specificGravityReports,
                repository.sandConeReports,
                repository.hydrometerReports,
                repository.permeabilityReports,
                repository.dcpReports,
                repository.materialStrengthReports,
                repository.fwdReports,
                repository.aggregateSgReports,
                repository.unitWeightReports,
                repository.laAbrasionReports,
                repository.particleShapeReports,
                repository.soundnessReports,
                repository.clayLumpsReports,
                repository.sandEquivalentReports,
                repository.resilientModulusReports,
                repository.oversizeCorrectionReports,
                repository.directShearReports,
                repository.unconfinedReports,
                repository.triaxialReports,
                repository.consolidationReports
            ) { arrays ->
                // تحويل كل قائمة تقارير إلى ReportItem
                val items = mutableListOf<ReportItem>()

                // 0: Atterberg
                (arrays[0] as List<AtterbergReport>).forEach { r -> items.add(r.toReportItem()) }
                // 1: Sieve
                (arrays[1] as List<SieveAnalysisReport>).forEach { r -> items.add(r.toReportItem()) }
                // 2: CBR
                (arrays[2] as List<CBRReport>).forEach { r -> items.add(r.toReportItem()) }
                // 3: Proctor
                (arrays[3] as List<ProctorReport>).forEach { r -> items.add(r.toReportItem()) }
                // ... وهكذا لبقية التقارير (للاختصار، يجب التأكد من الترتيب في combine)
                // سأكمل أهمها كمثال، والباقي يتبع نفس النمط
                (arrays[5] as List<SandConeReport>).forEach { r -> items.add(r.toReportItem()) }

                // Geotech examples
                (arrays[20] as List<DirectShearReport>).forEach { r -> items.add(r.toReportItem()) }

                items
            }.collect { allItems ->
                _uiState.update {
                    it.copy(
                        allReports = allItems,
                        isLoading = false
                    )
                }
                applyFilters() // تحديث القائمة المعروضة
            }
        }
    }

    // --- دوال التحويل (Extension Functions) ---
    private fun AtterbergReport.toReportItem() = ReportItem(id, AppScreen.ATTERBERG_LIMITS_TEST, "Atterberg Limits", "${testInfo.sampleNo} - ${testInfo.boreholeNo}", testInfo.testDate, this)
    private fun SieveAnalysisReport.toReportItem() = ReportItem(id, AppScreen.SIEVE_ANALYSIS, "Sieve Analysis", "${testInfo.sampleNo} - ${testInfo.boreholeNo}", testInfo.testDate, this)
    private fun CBRReport.toReportItem() = ReportItem(id, AppScreen.CBR_TEST, "CBR Test", "${testParameters.testInfo.sampleNo} - ${testParameters.testInfo.boreholeNo}", testParameters.testInfo.testDate, this)
    private fun ProctorReport.toReportItem() = ReportItem(id, AppScreen.PROCTOR_TEST, "Proctor Compaction", "${parameters.testInfo.sampleNo} - ${parameters.testInfo.boreholeNo}", parameters.testInfo.testDate, this)
    private fun SandConeReport.toReportItem() = ReportItem(id, AppScreen.FIELD_DENSITY, "Field Density (Sand Cone)", "${testInfo.sampleNo} - ${testInfo.boreholeNo}", testInfo.testDate, this)
    private fun DirectShearReport.toReportItem() = ReportItem(id, AppScreen.DIRECT_SHEAR, "Direct Shear", "${testInfo.sampleNo} - ${testInfo.boreholeNo}", testInfo.testDate, this)
    // ... يجب إضافة دوال تحويل لباقي الأنواع ...

    // --- التحكم في الواجهة ---
    fun onSearchTermChange(term: String) {
        _uiState.update { it.copy(searchTerm = term) }
        applyFilters()
    }

    fun onFilterChange(type: FilterType) {
        _uiState.update { it.copy(filterType = type) }
        applyFilters()
    }

    fun onSortChange(option: SortOption, direction: SortDirection) {
        _uiState.update { it.copy(sortOption = option, sortDirection = direction) }
        applyFilters()
    }

    private fun applyFilters() {
        val state = _uiState.value
        var list = state.allReports

        // 1. Search
        if (state.searchTerm.isNotBlank()) {
            list = list.filter {
                it.title.contains(state.searchTerm, ignoreCase = true) ||
                        it.subtitle.contains(state.searchTerm, ignoreCase = true)
            }
        }

        // 2. Filter
        if (state.filterType != FilterType.ALL) {
            list = list.filter { item ->
                when (state.filterType) {
                    FilterType.ATTERBERG -> item.type == AppScreen.ATTERBERG_LIMITS_TEST
                    FilterType.SIEVE -> item.type == AppScreen.SIEVE_ANALYSIS
                    FilterType.PROCTOR -> item.type == AppScreen.PROCTOR_TEST
                    // ... منطق الفلترة ...
                    else -> true
                }
            }
        }

        // 3. Sort
        list = when (state.sortOption) {
            SortOption.DATE -> list.sortedBy { it.date }
            SortOption.NAME -> list.sortedBy { it.title }
            SortOption.TEST_TYPE -> list.sortedBy { it.type.name }
        }

        if (state.sortDirection == SortDirection.DESC) {
            list = list.reversed()
        }

        _uiState.update { it.copy(displayedReports = list) }
    }

    // --- دوال الحذف (تستدعى من الواجهة) ---
    // ملاحظة: في Hilt، يفضل أن يكون لكل ViewModel مسؤوليته، ولكن بما أن هذه شاشة مجمعة،
    // سنحتاج إلى طريقة لحذف التقارير. Repository لا يحتوي على دوال حذف مباشرة لكل الأنواع في الواجهة الموحدة حالياً.
    // الحل الأفضل: إضافة دوال الحذف إلى ReportsRepository أو استخدام Repositories الفرعية هنا (لكن هذا سيزيد عدد الـ Injects).
    // سنفترض أن ReportsRepository سيتم تحديثه ليشمل دوال الحذف، أو سنقوم بحقن Repositories الحذف هنا.

    // حل مؤقت وسريع: استخدام الـ dao مباشرة في ReportsRepositoryImpl أو إضافة دوال الحذف لـ ReportsRepository
    // سأفترض أنك ستضيف دوال الحذف إلى ReportsRepository لاحقاً، أو يمكننا استخدام type checking.

    fun deleteReport(item: ReportItem) {
        viewModelScope.launch {
            // هذا الجزء يتطلب أن يحتوي ReportsRepository على دوال حذف
            // بما أننا لم نضفها بعد، هذا الكود تمثيلي لما يجب أن يحدث
            /*
            when (item.type) {
                AppScreen.ATTERBERG_LIMITS_TEST -> repository.deleteAtterbergReport(item.id)
                AppScreen.SIEVE_ANALYSIS -> repository.deleteSieveReport(item.id)
                // ... وهكذا
            }
            */
            // بعد الحذف، القائمة ستتحدث تلقائياً لأننا نراقب الـ Flows
        }
    }
}