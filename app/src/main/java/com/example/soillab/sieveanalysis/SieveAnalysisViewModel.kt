package com.example.soillab.sieveanalysis

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.sieveanalysis.repo.SieveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

// حالة واجهة المستخدم
data class SieveUiState(
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = Sieve.standardSet(),
    val sampleType: SampleType = SampleType.SOIL,
    val result: SieveAnalysisResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedSpec: Specification? = null,
    val customSpecs: List<Specification> = emptyList(),
    val showingCustomSpecDialog: Boolean = false,
    val selectedBorehole: Borehole? = null,
    // 🟢 حالة الدمج (Blending)
    val isBlendingMode: Boolean = false,
    val blendingRatio: Float = 0.5f // 50% Sample A
)

@HiltViewModel
class SieveAnalysisViewModel @Inject constructor(
    private val sieveRepository: SieveRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        val reportId = savedStateHandle.get<String>("reportId")
        if (reportId != null) {
            loadReport(reportId)
        }
    }

    // --- 🟢 إدارة البيانات والحساب اللحظي ---

    fun updateSieveWeight(index: Int, weight: String) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.toMutableList()
            updatedSieves[index] = updatedSieves[index].copy(retainedWeight = weight)
            val calculatedSieves = calculatePassingRealTime(updatedSieves, state.parameters.initialWeight)
            state.copy(sieves = calculatedSieves)
        }
    }

    fun updateParameters(params: ClassificationParameters) {
        _uiState.update { state ->
            val calculatedSieves = calculatePassingRealTime(state.sieves, params.initialWeight)
            state.copy(parameters = params, sieves = calculatedSieves)
        }
    }

    // 💧 حساب الوزن الجاف من الرطوبة
    fun calculateDryWeightFromMoisture(wetWeight: Double, moistureContent: Double) {
        // المعادلة: Dry = Wet / (1 + w/100)
        val dryWeight = wetWeight / (1 + (moistureContent / 100.0))
        val dryWeightStr = String.format(Locale.US, "%.1f", dryWeight)

        // تحديث البارامترات بالوزن الجاف الجديد
        val newParams = _uiState.value.parameters.copy(initialWeight = dryWeightStr)
        updateParameters(newParams)
    }

    private fun calculatePassingRealTime(sieves: List<Sieve>, totalWeightStr: String): List<Sieve> {
        val totalWeight = totalWeightStr.toDoubleOrNull() ?: return sieves
        if (totalWeight <= 0) return sieves

        // متغير لتتبع الوزن التراكمي إذا كان الإدخال فردياً (سنفترض الإدخال تراكمي كما هو معتاد في SieveLogic)
        // ولكن للتوضيح، الكود هنا يفترض أن المستخدم يدخل "الوزن المحجوز التراكمي" مباشرة.

        return sieves.map { sieve ->
            val retained = sieve.retainedWeight.toDoubleOrNull() ?: 0.0

            if (sieve.name.equals("Pan", ignoreCase = true)) {
                // للوعاء، المحجوز هو القيمة، المار 0
                sieve.copy(percentPassing = 0.0, cumulativeRetained = retained)
            } else {
                // نسبة المحجوز = (الوزن / الكلي) * 100
                // ملاحظة: cumulativeRetained في الـ Model سنستخدمها لتخزين الوزن لغرض العرض إذا أردنا،
                // أو نستخدم حقل جديد percentRetainedInDisplay لو احتجنا.

                var passing = 0.0
                if (sieve.retainedWeight.isNotEmpty()) {
                    val percentRetained = (retained / totalWeight) * 100.0
                    passing = 100.0 - percentRetained

                    if (passing < 0) passing = 0.0
                    if (passing > 100) passing = 100.0
                }

                if (sieve.retainedWeight.isNotEmpty()) {
                    sieve.copy(
                        percentPassing = passing,
                        cumulativeRetained = retained
                    )
                } else {
                    sieve
                }
            }
        }
    }

    // --- 🟢 تحميل مثال حقيقي (Load Example) ---
    fun loadExampleData() {
        val totalWeight = 1200.0
        val exampleSieves = Sieve.standardSet().map { sieve ->
            val retained = when (sieve.name) {
                "3\"" -> "0"
                "2\"" -> "0"
                "1.5\"" -> "0"
                "1\"" -> "0"
                "3/4\"" -> "55"
                "1/2\"" -> "180"
                "3/8\"" -> "320"
                "No. 4" -> "450"
                "No. 10" -> "680"
                "No. 20" -> "850"
                "No. 40" -> "980"
                "No. 60" -> "1050"
                "No. 100" -> "1120"
                "No. 200" -> "1160"
                "Pan" -> "1200"
                else -> ""
            }
            sieve.copy(retainedWeight = retained)
        }

        val params = ClassificationParameters(
            initialWeight = totalWeight.toString(),
            liquidLimit = "35",
            plasticLimit = "22"
        )

        val calculated = calculatePassingRealTime(exampleSieves, params.initialWeight)

        _uiState.update {
            it.copy(
                sieves = calculated,
                parameters = params,
                testInfo = it.testInfo.copy(description = "Loaded Example Data (A-2-6)"),
                isLoading = false // Ensure loading is off
            )
        }

        // تفعيل الحساب فوراً
        calculate()
    }

    // --- 🟢 ربط الجسات (Borehole Linking) ---
    fun requestBoreholeLink() {
        viewModelScope.launch {
            _onRequestBoreholeLink.emit(Unit)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.name)
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "")
            )
        }
    }

    // --- بقية الدوال ---
    fun updateTestInfo(info: TestInfo) {
        val currentBorehole = _uiState.value.selectedBorehole
        if (currentBorehole != null) {
            _uiState.update { it.copy(testInfo = info.copy(boreholeNo = currentBorehole.name)) }
        } else {
            _uiState.update { it.copy(testInfo = info) }
        }
    }

    fun calculate() {
        viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val result = SieveAnalysisCalculator.calculate(
                    _uiState.value.sieves,
                    _uiState.value.parameters
                )
                _uiState.update { it.copy(result = result, isLoading = false, sieves = result.sieves) }

                if ((result.materialLossPercentage ?: 0f) > 2.0) {
                    _userMessage.emit(R.string.warning_high_material_loss)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _userMessage.emit(R.string.error_calculation_failed)
            }
        }
    }

    fun saveReport() {
        viewModelScope.launch {
            sieveRepository.saveReport(SieveAnalysisReport(
                id = _uiState.value.currentReportId ?: UUID.randomUUID().toString(),
                boreholeId = _uiState.value.selectedBorehole?.id ?: "",
                parameters = _uiState.value.parameters,
                testInfo = _uiState.value.testInfo,
                sieves = _uiState.value.sieves,
                result = _uiState.value.result
            ))
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    // دوال الدمج
    fun setBlendingMode(enabled: Boolean) {
        _uiState.update { it.copy(isBlendingMode = enabled) }
    }

    fun setBlendingRatio(ratio: Float) {
        _uiState.update { it.copy(blendingRatio = ratio) }
    }

    private fun loadReport(id: String) {
        viewModelScope.launch {
            val report = sieveRepository.getReportById(id)
            if (report != null) {
                // نحاول استرجاع الجسة المرتبطة
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update { it.copy(
                    currentReportId = report.id,
                    parameters = report.parameters,
                    testInfo = report.testInfo,
                    sieves = report.sieves,
                    result = report.result,
                    selectedBorehole = linkedBorehole
                )}
            }
        }
    }

    // Stubs
    fun updateSpec(spec: Specification?) { _uiState.update { it.copy(selectedSpec = spec) } }
    fun showCustomSpecDialog(show: Boolean) { _uiState.update { it.copy(showingCustomSpecDialog = show) } }
    fun saveCustomSpec(name: String, limits: List<SpecificationLimit>) { }
}