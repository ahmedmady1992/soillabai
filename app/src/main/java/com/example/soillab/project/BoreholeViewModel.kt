package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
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
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthReport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * حالة واجهة تفاصيل الجسّة (معلومات الجسّة نفسها).
 */
data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

/**
 * حالة تحتوي على جميع قوائم التقارير المرتبطة بالجسّة.
 */
data class BoreholeTestsState(
    // Classification
    val atterbergReports: List<AtterbergReport> = emptyList(),
    val sieveReports: List<SieveAnalysisReport> = emptyList(),
    val hydrometerReports: List<HydrometerReport> = emptyList(),
    val gsReports: List<SpecificGravityReport> = emptyList(),

    // Compaction & Density
    val proctorReports: List<ProctorReport> = emptyList(),
    val sandConeReports: List<SandConeReport> = emptyList(),
    val cbrReports: List<CBRReport> = emptyList(),
    val dcpReports: List<DcpReport> = emptyList(),
    val oversizeCorrectionReports: List<OversizeCorrectionReport> = emptyList(),

    // Strength & Geotech
    val directShearReports: List<DirectShearReport> = emptyList(),
    val unconfinedTestReports: List<UnconfinedTestReport> = emptyList(),
    val triaxialTestReports: List<TriaxialTestReport> = emptyList(),
    val consolidationTestReports: List<ConsolidationTestReport> = emptyList(),
    val permeabilityReports: List<PermeabilityReport> = emptyList(),
    val materialStrengthReports: List<MaterialStrengthReport> = emptyList(),
    val resilientModulusReports: List<ResilientModulusReport> = emptyList(),
    val fwdReports: List<FwdReport> = emptyList(),

    // Aggregate Quality
    val laaReports: List<LAAbrasionReport> = emptyList(),
    val particleShapeReports: List<ParticleShapeReport> = emptyList(),
    val soundnessReports: List<SoundnessReport> = emptyList(),
    val clayLumpsReports: List<ClayLumpsReport> = emptyList(),
    val sandEquivalentReports: List<SandEquivalentReport> = emptyList(),
    val aggregateSgReports: List<AggregateSgReport> = emptyList(),
    val unitWeightReports: List<UnitWeightReport> = emptyList()
)

// حالة مؤقتة لتجميع البيانات الجزئية
data class ClassificationState(
    val atterberg: List<AtterbergReport>,
    val sieve: List<SieveAnalysisReport>,
    val hydrometer: List<HydrometerReport>,
    val gs: List<SpecificGravityReport>
)

data class CompactionState(
    val proctor: List<ProctorReport>,
    val sandCone: List<SandConeReport>,
    val cbr: List<CBRReport>,
    val dcp: List<DcpReport>,
    val oversize: List<OversizeCorrectionReport>
)

data class GeotechState(
    val directShear: List<DirectShearReport>,
    val unconfined: List<UnconfinedTestReport>,
    val triaxial: List<TriaxialTestReport>,
    val consolidation: List<ConsolidationTestReport>,
    val permeability: List<PermeabilityReport>,
    val strength: List<MaterialStrengthReport>,
    val resilient: List<ResilientModulusReport>
)

data class AggregateState(
    val laa: List<LAAbrasionReport>,
    val shape: List<ParticleShapeReport>,
    val soundness: List<SoundnessReport>,
    val clay: List<ClayLumpsReport>,
    val sandEq: List<SandEquivalentReport>,
    val aggSg: List<AggregateSgReport>,
    val unitW: List<UnitWeightReport>,
    val fwd: List<FwdReport>
)


@HiltViewModel
class BoreholeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reportDao: ReportDao
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    private val _uiState = MutableStateFlow(BoreholeDetailsUiState(isLoading = true))
    val uiState: StateFlow<BoreholeDetailsUiState> = _uiState.asStateFlow()

    private val _testsState = MutableStateFlow(BoreholeTestsState())
    val testsState: StateFlow<BoreholeTestsState> = _testsState.asStateFlow()

    init {
        loadBoreholeData()
    }

    private fun loadBoreholeData() {
        viewModelScope.launch {
            try {
                val borehole = reportDao.getBoreholeById(boreholeId)
                if (borehole != null) {
                    _uiState.value = BoreholeDetailsUiState(borehole = borehole, isLoading = false)
                    observeReports(boreholeId, borehole.projectId)
                } else {
                    _uiState.value = BoreholeDetailsUiState(isLoading = false, error = "Borehole not found")
                }
            } catch (e: Exception) {
                _uiState.value = BoreholeDetailsUiState(isLoading = false, error = e.message)
            }
        }
    }

    private suspend fun observeReports(boreholeId: String, projectId: String) {
        // 1. Classification Group
        val classificationFlow = combine(
            reportDao.getAtterbergReportsForBorehole(boreholeId),
            reportDao.getSieveAnalysisReportsForBorehole(boreholeId),
            reportDao.getHydrometerReportsForBorehole(boreholeId),
            reportDao.getSpecificGravityReportsForBorehole(boreholeId)
        ) { att, sieve, hydro, gs ->
            ClassificationState(att, sieve, hydro, gs)
        }

        // 2. Compaction Group (Split to avoid >5 args issue)
        // We combine 4, then combine with the 5th
        val compactionFlow = combine(
            reportDao.getProctorReportsForBorehole(boreholeId),
            reportDao.getSandConeReportsForBorehole(boreholeId),
            reportDao.getCBRReportsForBorehole(boreholeId),
            reportDao.getDcpReportsForBorehole(boreholeId)
        ) { proctor, sand, cbr, dcp ->
            CompactionState(proctor, sand, cbr, dcp, emptyList()) // Temporary placeholder
        }.combine(
            reportDao.getOversizeCorrectionReportsForBorehole(boreholeId)
        ) { partialState, oversize ->
            partialState.copy(oversize = oversize)
        }

        // 3. Geotech Group (Split strategy)
        val geotechFlowPart1 = combine(
            reportDao.getDirectShearReportsForBorehole(boreholeId),
            reportDao.getUnconfinedTestReportsForBorehole(boreholeId),
            reportDao.getTriaxialTestReportsForBorehole(boreholeId),
            reportDao.getConsolidationTestReportsForBorehole(boreholeId)
        ) { ds, uc, tri, cons ->
            GeotechState(ds, uc, tri, cons, emptyList(), emptyList(), emptyList())
        }

        val geotechFlowPart2 = combine(
            reportDao.getPermeabilityReportsForBorehole(boreholeId),
            reportDao.getMaterialStrengthReportsForBorehole(boreholeId),
            reportDao.getResilientModulusReportsForBorehole(boreholeId)
        ) { perm, strength, res ->
            Triple(perm, strength, res)
        }

        val geotechFlow = geotechFlowPart1.combine(geotechFlowPart2) { s1, s2 ->
            s1.copy(permeability = s2.first, strength = s2.second, resilient = s2.third)
        }


        // 4. Aggregate Group (Split strategy)
        val aggFlowPart1 = combine(
            reportDao.getLaAbrasionReportsForBorehole(boreholeId),
            reportDao.getParticleShapeReportsForBorehole(boreholeId),
            reportDao.getSoundnessReportsForBorehole(boreholeId),
            reportDao.getClayLumpsReportsForBorehole(boreholeId)
        ) { la, shape, sound, clay ->
            AggregateState(la, shape, sound, clay, emptyList(), emptyList(), emptyList(), emptyList())
        }

        val aggFlowPart2 = combine(
            reportDao.getSandEquivalentReportsForBorehole(boreholeId),
            reportDao.getAggregateSgReportsForBorehole(boreholeId),
            reportDao.getUnitWeightReportsForBorehole(boreholeId),
            reportDao.getFwdReportsForProject(projectId)
        ) { se, sg, uw, fwd ->
            Quadruple(se, sg, uw, fwd)
        }

        val aggregateFlow = aggFlowPart1.combine(aggFlowPart2) { s1, s2 ->
            s1.copy(sandEq = s2.first, aggSg = s2.second, unitW = s2.third, fwd = s2.fourth)
        }

        // 5. Final Merge
        combine(
            classificationFlow,
            compactionFlow,
            geotechFlow,
            aggregateFlow
        ) { cls, cmp, geo, agg ->
            BoreholeTestsState(
                // Classification
                atterbergReports = cls.atterberg,
                sieveReports = cls.sieve,
                hydrometerReports = cls.hydrometer,
                gsReports = cls.gs,

                // Compaction
                proctorReports = cmp.proctor,
                sandConeReports = cmp.sandCone,
                cbrReports = cmp.cbr,
                dcpReports = cmp.dcp,
                oversizeCorrectionReports = cmp.oversize,

                // Geotech
                directShearReports = geo.directShear,
                unconfinedTestReports = geo.unconfined,
                triaxialTestReports = geo.triaxial,
                consolidationTestReports = geo.consolidation,
                permeabilityReports = geo.permeability,
                materialStrengthReports = geo.strength,
                resilientModulusReports = geo.resilient,

                // Aggregate
                laaReports = agg.laa,
                particleShapeReports = agg.shape,
                soundnessReports = agg.soundness,
                clayLumpsReports = agg.clay,
                sandEquivalentReports = agg.sandEq,
                aggregateSgReports = agg.aggSg,
                unitWeightReports = agg.unitW,
                fwdReports = agg.fwd
            )
        }.collect { newState ->
            _testsState.value = newState
        }
    }

    fun updateBorehole(name: String, depth: String, lat: String, lon: String) {
        _uiState.value.borehole?.let {
            val updatedBorehole = it.copy(
                name = name,
                depth = depth.toDoubleOrNull() ?: it.depth,
                latitude = lat.toDoubleOrNull() ?: it.latitude,
                longitude = lon.toDoubleOrNull() ?: it.longitude
            )
            viewModelScope.launch {
                reportDao.updateBorehole(updatedBorehole)
                _uiState.update { s -> s.copy(borehole = updatedBorehole) }
            }
        }
    }

    // --- Delete Functions ---
    fun deleteAtterbergReport(report: AtterbergReport) = viewModelScope.launch { reportDao.deleteAtterbergReport(report) }
    fun deleteSieveReport(report: SieveAnalysisReport) = viewModelScope.launch { reportDao.deleteSieveAnalysisReport(report) }
    fun deleteHydrometerReport(report: HydrometerReport) = viewModelScope.launch { reportDao.deleteHydrometerReport(report) }
    fun deleteGsReport(report: SpecificGravityReport) = viewModelScope.launch { reportDao.deleteSpecificGravityReport(report) }
    fun deleteProctorReport(report: ProctorReport) = viewModelScope.launch { reportDao.deleteProctorReport(report) }
    fun deleteSandConeReport(report: SandConeReport) = viewModelScope.launch { reportDao.deleteSandConeReport(report) }
    fun deleteCBRReport(report: CBRReport) = viewModelScope.launch { reportDao.deleteCbrReport(report) }
    fun deleteDcpReport(report: DcpReport) = viewModelScope.launch { reportDao.deleteDcpReport(report) }
    fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport) = viewModelScope.launch { reportDao.deleteOversizeCorrectionReport(report) }
    fun deleteDirectShearReport(report: DirectShearReport) = viewModelScope.launch { reportDao.deleteDirectShearReport(report) }
    fun deleteUnconfinedTestReport(report: UnconfinedTestReport) = viewModelScope.launch { reportDao.deleteUnconfinedTestReport(report) }
    fun deleteTriaxialTestReport(report: TriaxialTestReport) = viewModelScope.launch { reportDao.deleteTriaxialTestReport(report) }
    fun deleteConsolidationTestReport(report: ConsolidationTestReport) = viewModelScope.launch { reportDao.deleteConsolidationTestReport(report) }
    fun deletePermeabilityReport(report: PermeabilityReport) = viewModelScope.launch { reportDao.deletePermeabilityReport(report) }
    fun deleteMaterialStrengthReport(report: MaterialStrengthReport) = viewModelScope.launch { reportDao.deleteMaterialStrengthReport(report) }
    fun deleteResilientModulusReport(report: ResilientModulusReport) = viewModelScope.launch { reportDao.deleteResilientModulusReport(report) }
    fun deleteLAAbrasionReport(report: LAAbrasionReport) = viewModelScope.launch { reportDao.deleteLAAbrasionReport(report) }
    fun deleteParticleShapeReport(report: ParticleShapeReport) = viewModelScope.launch { reportDao.deleteParticleShapeReport(report) }
    fun deleteSoundnessReport(report: SoundnessReport) = viewModelScope.launch { reportDao.deleteSoundnessReport(report) }
    fun deleteClayLumpsReport(report: ClayLumpsReport) = viewModelScope.launch { reportDao.deleteClayLumpsReport(report) }
    fun deleteSandEquivalentReport(report: SandEquivalentReport) = viewModelScope.launch { reportDao.deleteSandEquivalentReport(report) }
    fun deleteAggregateSgReport(report: AggregateSgReport) = viewModelScope.launch { reportDao.deleteAggregateSgReport(report) }
    fun deleteUnitWeightReport(report: UnitWeightReport) = viewModelScope.launch { reportDao.deleteUnitWeightReport(report) }
    fun deleteFwdReport(report: FwdReport) = viewModelScope.launch { reportDao.deleteFwdReport(report) }

    // Helper Data Class
    data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}