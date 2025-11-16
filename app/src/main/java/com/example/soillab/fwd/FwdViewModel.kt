package com.example.soillab.fwd

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// يمثل كل مستشعر (geophone)
data class SensorReading(
    val id: Int = (Math.random() * 10000).toInt(),
    val distance: String = "", // المسافة من المركز (mm)
    val deflection: String = "" // الانحراف (microns)
)

data class FwdUiState(
    // --- إعدادات الاختبار ---
    val load: String = "40", // (kN)
    val plateRadius: String = "150", // (mm)

    // --- قائمة القراءات ---
    val sensorReadings: List<SensorReading> = listOf(
        // إضافة مجموعة قياسية كبداية
        SensorReading(distance = "0"),
        SensorReading(distance = "200"),
        SensorReading(distance = "300"),
        SensorReading(distance = "450"),
        SensorReading(distance = "600"),
        SensorReading(distance = "900"),
        SensorReading(distance = "1200")
    ),

    // --- بيانات الرسم البياني ---
    val chartData: List<Pair<Float, Float>> = emptyList(),
    val maxDeflection: Float = 0f,
    val maxDistance: Float = 0f,
    val isCalculated: Boolean = false
)

class FwdViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    fun onSetupChanged(load: String = _uiState.value.load, radius: String = _uiState.value.plateRadius) {
        _uiState.update { it.copy(load = load, plateRadius = radius) }
    }

    // --- وظائف لإدارة قائمة المستشعرات الديناميكية ---
    fun addSensor() {
        _uiState.update {
            val newList = it.sensorReadings.toMutableList()
            newList.add(SensorReading())
            it.copy(sensorReadings = newList)
        }
    }

    fun removeSensor(id: Int) {
        _uiState.update {
            val newList = it.sensorReadings.filterNot { reading -> reading.id == id }
            it.copy(sensorReadings = newList)
        }
    }

    fun onReadingChanged(id: Int, distance: String, deflection: String) {
        _uiState.update {
            val newList = it.sensorReadings.map { r ->
                if (r.id == id) {
                    r.copy(distance = distance, deflection = deflection)
                } else {
                    r
                }
            }
            it.copy(sensorReadings = newList)
        }
    }

    // --- وظيفة لإعداد بيانات الرسم البياني ---
    fun prepareChartData() {
        val state = _uiState.value
        val validReadings = state.sensorReadings
            .mapNotNull {
                val dist = it.distance.toFloatOrNull()
                val defl = it.deflection.toFloatOrNull()
                if (dist != null && defl != null && defl >= 0) {
                    Pair(dist, defl)
                } else {
                    null
                }
            }
            .sortedBy { it.first } // ترتيب حسب المسافة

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

    fun clearData() {
        // إعادة تعيين مع الحفاظ على الإعدادات الافتراضية
        _uiState.value = FwdUiState()
    }
}