package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.AtterbergReport
import com.example.soillab.data.Borehole
import com.example.soillab.data.CBRReport
import com.example.soillab.data.ClayLumpsReport
import com.example.soillab.data.ConsolidationTestReport
import com.example.soillab.data.DirectShearReport
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.LAAbrasionReport
import com.example.soillab.data.OversizeCorrectionReport
import com.example.soillab.data.ParticleShapeReport
import com.example.soillab.data.ProctorReport
import com.example.soillab.data.ResilientModulusReport
import com.example.soillab.data.SandConeReport
import com.example.soillab.data.SandEquivalentReport
import com.example.soillab.data.SieveAnalysisReport
import com.example.soillab.data.SoundnessReport
import com.example.soillab.data.SpecificGravityReport
import com.example.soillab.data.TriaxialTestReport
import com.example.soillab.data.UnconfinedTestReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel لإدارة بيانات شاشة تفاصيل الجسّة (BoreholeDetailsScreen)
 */

// حالة واجهة المستخدم لتفاصيل الجسّة
data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

// حالة واجهة المستخدم لقائمة الاختبارات المرتبطة بالجسّة
data class BoreholeTestsState(
    val atterbergReports: List<AtterbergReport> = emptyList(),
    val sieveReports: List<SieveAnalysisReport> = emptyList(),
    val cbrReports: List<CBRReport> = emptyList(),
    val proctorReports: List<ProctorReport> = emptyList(),
    val gsReports: List<SpecificGravityReport> = emptyList(),
    val sandConeReports: List<SandConeReport> = emptyList(),
    // جودة الركام
    val laaReports: List<LAAbrasionReport> = emptyList(),
    val particleShapeReports: List<ParticleShapeReport> = emptyList(),
    val soundnessReports: List<SoundnessReport> = emptyList(),
    val clayLumpsReports: List<ClayLumpsReport> = emptyList(),
    val sandEquivalentReports: List<SandEquivalentReport> = emptyList(),
    // الاختبارات المتقدمة
    val resilientModulusReports: List<ResilientModulusReport> = emptyList(),
    val oversizeCorrectionReports: List<OversizeCorrectionReport> = emptyList(),
    // --- (إضافة جديدة) ---
    val directShearReports: List<DirectShearReport> = emptyList(),
    val unconfinedTestReports: List<UnconfinedTestReport> = emptyList(),
    val triaxialTestReports: List<TriaxialTestReport> = emptyList(),
    val consolidationTestReports: List<ConsolidationTestReport> = emptyList()
)

class BoreholeViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IReportRepository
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
                // أولاً: جلب بيانات الجسّة نفسها
                val borehole = repository.getBoreholeById(boreholeId)
                if (borehole != null) {
                    _uiState.value = BoreholeDetailsUiState(borehole = borehole, isLoading = false)

                    // ثانياً: بدء جمع بيانات الاختبارات المرتبطة
                    // مجموعة الاختبارات الأساسية
                    repository.getAtterbergReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(atterbergReports = reports) } }

                    repository.getSieveAnalysisReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(sieveReports = reports) } }

                    repository.getCBRReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(cbrReports = reports) } }

                    repository.getProctorReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(proctorReports = reports) } }

                    repository.getSpecificGravityReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(gsReports = reports) } }

                    repository.getSandConeReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(sandConeReports = reports) } }

                    // مجموعة جودة الركام
                    repository.getLaAbrasionReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(laaReports = reports) } }

                    repository.getParticleShapeReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(particleShapeReports = reports) } }

                    repository.getSoundnessReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(soundnessReports = reports) } }

                    repository.getClayLumpsReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(clayLumpsReports = reports) } }

                    repository.getSandEquivalentReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(sandEquivalentReports = reports) } }

                    // مجموعة الاختبارات المتقدمة
                    repository.getResilientModulusReportsForBorehole(boreholeId)
                        .collect { reports -> _testsState.update { it.copy(resilientModulusReports = reports) } }

                    repository.getOversizeCorrectionReportsForBorehole(boreholeId)
                        .collect{ reports -> _testsState.update { it.copy(oversizeCorrectionReports = reports) }}

                    // --- (إضافة جديدة) جلب تقارير القص المباشر ---
                    repository.getDirectShearReportsForBorehole(boreholeId)
                        .collect{ reports -> _testsState.update { it.copy(directShearReports = reports) }}

                    // --- (إضافة جديدة) جلب تقارير الضغط غير المحصور ---
                    repository.getUnconfinedTestReportsForBorehole(boreholeId)
                        .collect{ reports -> _testsState.update { it.copy(unconfinedTestReports = reports) }}

                    // --- (إضافة جديدة) جلب تقارير الثلاثي المحاور ---
                    repository.getTriaxialTestReportsForBorehole(boreholeId)
                        .collect{ reports -> _testsState.update { it.copy(triaxialTestReports = reports) }}

                    // --- (إضافة جديدة) جلب تقارير الانضغاط ---
                    repository.getConsolidationTestReportsForBorehole(boreholeId)
                        .collect{ reports -> _testsState.update { it.copy(consolidationTestReports = reports) }}

                } else {
                    _uiState.value = BoreholeDetailsUiState(isLoading = false, error = "Borehole not found")
                }
            } catch (e: Exception) {
                _uiState.value = BoreholeDetailsUiState(isLoading = false, error = e.message)
            }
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
                repository.saveBorehole(updatedBorehole)
                // (اختياري) تحديث _uiState إذا كان Flow لا يلتقط التغيير فوراً
                _uiState.update { it.copy(borehole = updatedBorehole) }
            }
        }
    }

    // دالة لحذف تقرير (مثال لـ Atterberg)
    // ستحتاج إلى دوال مشابهة لباقي أنواع التقارير
    fun deleteAtterbergReport(report: AtterbergReport) {
        viewModelScope.launch {
            repository.deleteAtterbergReport(report.id)
        }
    }
    fun deleteSieveReport(report: SieveAnalysisReport) {
        viewModelScope.launch {
            repository.deleteSieveAnalysisReport(report.id)
        }
    }
    fun deleteCBRReport(report: CBRReport) {
        viewModelScope.launch {
            repository.deleteCBRReport(report.id)
        }
    }
    fun deleteProctorReport(report: ProctorReport) {
        viewModelScope.launch {
            repository.deleteProctorReport(report.id)
        }
    }
    fun deleteGsReport(report: SpecificGravityReport) {
        viewModelScope.launch {
            repository.deleteSpecificGravityReport(report.id)
        }
    }
    fun deleteSandConeReport(report: SandConeReport) {
        viewModelScope.launch {
            repository.deleteSandConeReport(report.id)
        }
    }
    // جودة الركام
    fun deleteLAAbrasionReport(report: LAAbrasionReport) {
        viewModelScope.launch { repository.deleteLAAbrasionReport(report.id) }
    }
    fun deleteParticleShapeReport(report: ParticleShapeReport) {
        viewModelScope.launch { repository.deleteParticleShapeReport(report.id) }
    }
    fun deleteSoundnessReport(report: SoundnessReport) {
        viewModelScope.launch { repository.deleteSoundnessReport(report.id) }
    }
    fun deleteClayLumpsReport(report: ClayLumpsReport) {
        viewModelScope.launch { repository.deleteClayLumpsReport(report.id) }
    }
    fun deleteSandEquivalentReport(report: SandEquivalentReport) {
        viewModelScope.launch { repository.deleteSandEquivalentReport(report.id) }
    }
    // متقدم
    fun deleteResilientModulusReport(report: ResilientModulusReport) {
        viewModelScope.launch { repository.deleteResilientModulusReport(report.id) }
    }
    fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport) {
        viewModelScope.launch { repository.deleteOversizeCorrectionReport(report.id) }
    }

    // --- (إضافة جديدة) ---
    fun deleteDirectShearReport(report: DirectShearReport) {
        viewModelScope.launch { repository.deleteDirectShearReport(report.id) }
    }
    fun deleteUnconfinedTestReport(report: UnconfinedTestReport) {
        viewModelScope.launch { repository.deleteUnconfinedTestReport(report.id) }
    }
    fun deleteTriaxialTestReport(report: TriaxialTestReport) {
        viewModelScope.launch { repository.deleteTriaxialTestReport(report.id) }
    }
    fun deleteConsolidationTestReport(report: ConsolidationTestReport) {
        viewModelScope.launch { repository.deleteConsolidationTestReport(report.id) }
    }
}