package com.example.soillab.fwd

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.fwd.repo.FwdRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

// حالة واجهة FWD
data class FwdUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    // بيانات الرسم البياني (محسوبة من القراءات)
    val chartData: List<Pair<Float, Float>> = emptyList(),
    val maxDeflection: Float = 0f,
    val maxDistance: Float = 0f,
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // FWD قد يرتبط بمشروع عبر الجسّة
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val fwdRepository: FwdRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 Event لطلب فتح نافذة اختيار الجسّة (أو المشروع)
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            // محاولة جلب بيانات الجسة لتعبئة الهيدر
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null

            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    ),
                    // تهيئة قراءات افتراضية إذا كانت القائمة فارغة
                    data = if (it.data.sensorReadings.isEmpty()) {
                        FwdData(sensorReadings = createDefaultSensors())
                    } else it.data
                )
            }
        }
    }

    private fun createDefaultSensors(): List<FwdSensorReading> {
        return listOf(
            FwdSensorReading(distance = "0"),
            FwdSensorReading(distance = "200"),
            FwdSensorReading(distance = "300"),
            FwdSensorReading(distance = "450"),
            FwdSensorReading(distance = "600"),
            FwdSensorReading(distance = "900"),
            FwdSensorReading(distance = "1200")
        )
    }

    fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = fwdRepository.getReportById(reportId)
            if (report != null) {
                // FWD يرتبط بالمشروع مباشرة (projectId)، لكننا سنحاول إيجاد جسّة للعرض إذا أمكن
                // أو نكتفي بعرض اسم المشروع. هنا سنفترض وجود boreholeId للمحاذاة مع باقي التطبيق
                // (ملاحظة: النموذج FwdReport يستخدم projectId، لكن قد نكون مررنا عبر جسّة)

                // منطق العرض:
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        currentReportId = report.id,
                        isLoading = false
                    )
                }
                prepareChartData() // تحديث الرسم البياني
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- تحديث البيانات ---

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onSetupChanged(load: String, radius: String) {
        _uiState.update { it.copy(data = it.data.copy(load = load, plateRadius = radius)) }
    }

    // --- إدارة المستشعرات ---

    fun addSensor() {
        _uiState.update { state ->
            val currentSensors = state.data.sensorReadings.toMutableList()
            currentSensors.add(FwdSensorReading())
            state.copy(data = state.data.copy(sensorReadings = currentSensors))
        }
    }

    fun removeSensor(id: Int) {
        _uiState.update { state ->
            val currentSensors = state.data.sensorReadings.filterNot { it.id == id }
            state.copy(data = state.data.copy(sensorReadings = currentSensors))
        }
    }

    fun onReadingChanged(id: Int, distance: String, deflection: String) {
        _uiState.update { state ->
            val updatedSensors = state.data.sensorReadings.map { r ->
                if (r.id == id) r.copy(distance = distance, deflection = deflection) else r
            }
            state.copy(data = state.data.copy(sensorReadings = updatedSensors))
        }
    }

    // --- الحساب والرسم البياني ---

    fun prepareChartData() {
        val state = _uiState.value
        val validReadings = state.data.sensorReadings
            .mapNotNull {
                val dist = it.distance.toFloatOrNull()
                val defl = it.deflection.toFloatOrNull()
                if (dist != null && defl != null && defl >= 0) {
                    Pair(dist, defl)
                } else {
                    null
                }
            }
            .sortedBy { it.first }

        if (validReadings.isEmpty()) return

        val maxDist = validReadings.maxByOrNull { it.first }?.first ?: 0f
        val maxDefl = validReadings.maxByOrNull { it.second }?.second ?: 0f

        _uiState.update {
            it.copy(
                chartData = validReadings,
                maxDistance = maxDist,
                maxDeflection = maxDefl,
                isCalculated = true
            )
        }
    }

    // --- الحفظ ---

    fun saveReport() {
        val state = _uiState.value

        // التحقق من البيانات الأساسية (على الأقل قراءة واحدة)
        if (state.data.sensorReadings.none { it.distance.isNotBlank() && it.deflection.isNotBlank() }) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        // التحقق من الربط (بالنسبة لـ FWD، نربطه بالمشروع عبر الجسّة أو projectId)
        // هنا سنستخدم منطق الجسّة للتبسيط والتوحيد
        if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        // الحصول على projectId (الذي يطلبه FwdReport)
        val targetProjectId = state.selectedBorehole?.projectId
            ?: "" // في حالة عدم وجود جسّة، يمكن محاولة جلبه بطريقة أخرى أو تركه فارغاً (غير مستحسن)

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = FwdReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    projectId = targetProjectId, // FWD يستخدم projectId
                    testInfo = state.testInfo,
                    data = state.data
                )
                fwdRepository.saveReport(report)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("FwdViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun clearData() {
        _uiState.update {
            it.copy(
                data = FwdData(sensorReadings = createDefaultSensors()),
                chartData = emptyList(),
                isCalculated = false,
                currentReportId = null
            )
        }
    }

    // --- إدارة الربط ---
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
}