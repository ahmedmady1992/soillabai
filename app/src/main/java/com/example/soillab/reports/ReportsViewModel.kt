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
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SortOption { DATE, NAME, TEST_TYPE }
enum class SortDirection { ASC, DESC }
enum class FilterType { ALL, ATTERBERG, SIEVE, PROCTOR, CBR, AGGREGATE, GEOTECH }

data class ReportItem(
    val id: String,
    val type: AppScreen,
    val title: String,
    val subtitle: String,
    val date: String
)

data class ReportsUiState(
    val allReports: List<ReportItem> = emptyList(),
    val displayedReports: List<ReportItem> = emptyList(),
    val searchTerm: String = "",
    val filterType: FilterType = FilterType.ALL,
    val sortOption: SortOption = SortOption.DATE,
    val sortDirection: SortDirection = SortDirection.DESC,
    val isLoading: Boolean = true
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val repository: ReportsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    init {
        loadAllReports()
    }

    private fun loadAllReports() {
        viewModelScope.launch {
            // 1. Classification Group
            val classificationFlow = combine(
                repository.atterbergReports,
                repository.sieveReports,
                repository.hydrometerReports,
                repository.specificGravityReports
            ) { att, sieve, hydro, gs ->
                val list = mutableListOf<ReportItem>()
                att.forEach { list.add(ReportItem(it.id, AppScreen.ATTERBERG_LIMITS_TEST, "Atterberg Limits", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                sieve.forEach { list.add(ReportItem(it.id, AppScreen.SIEVE_ANALYSIS, "Sieve Analysis", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                hydro.forEach { list.add(ReportItem(it.id, AppScreen.HYDROMETER, "Hydrometer", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                gs.forEach { list.add(ReportItem(it.id, AppScreen.SPECIFIC_GRAVITY, "Specific Gravity", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                list
            }

            // 2. Compaction Group
            val compactionFlow = combine(
                repository.proctorReports,
                repository.sandConeReports,
                repository.cbrReports,
                repository.dcpReports
            ) { proctor, sand, cbr, dcp ->
                val list = mutableListOf<ReportItem>()
                proctor.forEach { list.add(ReportItem(it.id, AppScreen.PROCTOR_TEST, "Proctor", formatSample(it.parameters.testInfo.sampleNo, it.parameters.testInfo.boreholeNo), it.parameters.testInfo.testDate)) }
                sand.forEach { list.add(ReportItem(it.id, AppScreen.FIELD_DENSITY, "Sand Cone", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                cbr.forEach { list.add(ReportItem(it.id, AppScreen.CBR_TEST, "CBR", formatSample(it.testParameters.testInfo.sampleNo, it.testParameters.testInfo.boreholeNo), it.testParameters.testInfo.testDate)) }
                dcp.forEach { list.add(ReportItem(it.id, AppScreen.DCP, "DCP", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                list
            }

            // 3. Geotech Group
            val geotechFlow = combine(
                repository.directShearReports,
                repository.unconfinedReports,
                repository.triaxialReports,
                repository.consolidationReports,
                repository.permeabilityReports
            ) { shear, unconf, tri, cons, perm ->
                val list = mutableListOf<ReportItem>()
                shear.forEach { list.add(ReportItem(it.id, AppScreen.DIRECT_SHEAR, "Direct Shear", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                unconf.forEach { list.add(ReportItem(it.id, AppScreen.UNCONFINED_TEST, "Unconfined Comp.", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                tri.forEach { list.add(ReportItem(it.id, AppScreen.TRIAXIAL_TEST, "Triaxial", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                cons.forEach { list.add(ReportItem(it.id, AppScreen.CONSOLIDATION_TEST, "Consolidation", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                perm.forEach { list.add(ReportItem(it.id, AppScreen.PERMEABILITY, "Permeability", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                list
            }

            // 4. Aggregate Group
            val aggregateFlow = combine(
                repository.aggregateSgReports,
                repository.unitWeightReports,
                repository.laAbrasionReports,
                repository.particleShapeReports,
                repository.soundnessReports
            ) { sg, uw, laa, shape, sound ->
                val list = mutableListOf<ReportItem>()
                sg.forEach { list.add(ReportItem(it.id, AppScreen.AGGREGATE_SG, "Agg. Specific Gravity", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                uw.forEach { list.add(ReportItem(it.id, AppScreen.AGGREGATE_UNIT_WEIGHT, "Agg. Unit Weight", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                laa.forEach { list.add(ReportItem(it.id, AppScreen.LA_ABRASION_TEST, "LA Abrasion", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                shape.forEach { list.add(ReportItem(it.id, AppScreen.PARTICLE_SHAPE_TEST, "Particle Shape", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                sound.forEach { list.add(ReportItem(it.id, AppScreen.SOUNDNESS_TEST, "Soundness", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                list
            }

            // 5. Other Group
            val otherFlow = combine(
                repository.clayLumpsReports,
                repository.sandEquivalentReports,
                repository.resilientModulusReports,
                repository.oversizeCorrectionReports,
                repository.materialStrengthReports
            ) { clay, sandEq, res, over, mat ->
                val list = mutableListOf<ReportItem>()
                clay.forEach { list.add(ReportItem(it.id, AppScreen.CLAY_LUMPS_TEST, "Clay Lumps", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                sandEq.forEach { list.add(ReportItem(it.id, AppScreen.SAND_EQUIVALENT_TEST, "Sand Equivalent", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                res.forEach { list.add(ReportItem(it.id, AppScreen.RESILIENT_MODULUS, "Resilient Modulus", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                over.forEach { list.add(ReportItem(it.id, AppScreen.OVERSIZE_CORRECTION, "Oversize Correction", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                mat.forEach { list.add(ReportItem(it.id, AppScreen.MATERIAL_STRENGTH, "Material Strength", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)) }
                list
            }

            val fwdFlow = repository.fwdReports.map { fwdList ->
                fwdList.map {
                    ReportItem(it.id, AppScreen.FWD, "FWD", formatSample(it.testInfo.sampleNo, it.testInfo.boreholeNo), it.testInfo.testDate)
                }
            }

            // 🟢 التصحيح هنا: استخدام المعاملات الصريحة لضمان النوع
            combine(
                classificationFlow,
                compactionFlow,
                geotechFlow,
                aggregateFlow,
                otherFlow
            ) { list1, list2, list3, list4, list5 ->
                list1 + list2 + list3 + list4 + list5
            }.combine(fwdFlow) { mainList, fwdList ->
                mainList + fwdList
            }.collect { allItems ->
                _uiState.update {
                    it.copy(
                        allReports = allItems,
                        isLoading = false
                    )
                }
                applyFilters()
            }
        }
    }

    private fun formatSample(sample: String, borehole: String): String {
        return if (borehole.isNotBlank()) "$sample - $borehole" else sample
    }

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

        if (state.searchTerm.isNotBlank()) {
            list = list.filter {
                it.title.contains(state.searchTerm, ignoreCase = true) ||
                        it.subtitle.contains(state.searchTerm, ignoreCase = true)
            }
        }

        list = when (state.filterType) {
            FilterType.ALL -> list
            FilterType.ATTERBERG -> list.filter { it.type == AppScreen.ATTERBERG_LIMITS_TEST }
            FilterType.SIEVE -> list.filter { it.type == AppScreen.SIEVE_ANALYSIS }
            FilterType.PROCTOR -> list.filter { it.type == AppScreen.PROCTOR_TEST }
            FilterType.CBR -> list.filter { it.type == AppScreen.CBR_TEST }
            FilterType.AGGREGATE -> list.filter {
                it.type in listOf(AppScreen.AGGREGATE_SG, AppScreen.AGGREGATE_UNIT_WEIGHT, AppScreen.LA_ABRASION_TEST)
            }
            FilterType.GEOTECH -> list.filter {
                it.type in listOf(AppScreen.DIRECT_SHEAR, AppScreen.TRIAXIAL_TEST, AppScreen.CONSOLIDATION_TEST)
            }
        }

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

    fun deleteReport(item: ReportItem) {
        viewModelScope.launch {
            when (item.type) {
                AppScreen.ATTERBERG_LIMITS_TEST -> repository.deleteAtterbergReport(item.id)
                AppScreen.SIEVE_ANALYSIS -> repository.deleteSieveReport(item.id)
                AppScreen.CBR_TEST -> repository.deleteCbrReport(item.id)
                AppScreen.PROCTOR_TEST -> repository.deleteProctorReport(item.id)
                AppScreen.SPECIFIC_GRAVITY -> repository.deleteSpecificGravityReport(item.id)
                AppScreen.FIELD_DENSITY -> repository.deleteSandConeReport(item.id)
                AppScreen.HYDROMETER -> repository.deleteHydrometerReport(item.id)
                AppScreen.PERMEABILITY -> repository.deletePermeabilityReport(item.id)
                AppScreen.DCP -> repository.deleteDcpReport(item.id)
                AppScreen.MATERIAL_STRENGTH -> repository.deleteMaterialStrengthReport(item.id)
                AppScreen.FWD -> repository.deleteFwdReport(item.id)
                AppScreen.AGGREGATE_SG -> repository.deleteAggregateSgReport(item.id)
                AppScreen.AGGREGATE_UNIT_WEIGHT -> repository.deleteUnitWeightReport(item.id)
                AppScreen.LA_ABRASION_TEST -> repository.deleteLaAbrasionReport(item.id)
                AppScreen.PARTICLE_SHAPE_TEST -> repository.deleteParticleShapeReport(item.id)
                AppScreen.SOUNDNESS_TEST -> repository.deleteSoundnessReport(item.id)
                AppScreen.CLAY_LUMPS_TEST -> repository.deleteClayLumpsReport(item.id)
                AppScreen.SAND_EQUIVALENT_TEST -> repository.deleteSandEquivalentReport(item.id)
                AppScreen.RESILIENT_MODULUS -> repository.deleteResilientModulusReport(item.id)
                AppScreen.OVERSIZE_CORRECTION -> repository.deleteOversizeCorrectionReport(item.id)
                AppScreen.DIRECT_SHEAR -> repository.deleteDirectShearReport(item.id)
                AppScreen.UNCONFINED_TEST -> repository.deleteUnconfinedReport(item.id)
                AppScreen.TRIAXIAL_TEST -> repository.deleteTriaxialReport(item.id)
                AppScreen.CONSOLIDATION_TEST -> repository.deleteConsolidationReport(item.id)
                else -> {}
            }
        }
    }
}