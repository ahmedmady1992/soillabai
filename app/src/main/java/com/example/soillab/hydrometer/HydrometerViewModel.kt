package com.example.soillab.hydrometer

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.soillab.data.SoilLogic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.log10
import kotlin.math.sqrt

// حالة واجهة المستخدم لاختبار الهيدروميتر
data class HydrometerUiState(
    // مدخلات الإعداد الأولي
    val hydrometerType: HydrometerType = HydrometerType.H152,
    val soilWeight: String = "", // Ws
    val specificGravity: String = "2.65", // Gs
    val hygroscopicMoisture: String = "0.0", // w
    val dispersingAgentCorrection: String = "0.0", // Cd (أو a)
    val meniscusCorrection: String = "0.0", // Cm
    val zeroCorrection: String = "0.0", // Cz
    val testTemperature: String = "20.0", // درجة حرارة المعايرة

    val readings: List<HydrometerReading> = emptyList(),
    val results: List<HydrometerResult> = emptyList(),
    val isCalculated: Boolean = false
)

// نوع الهيدروميتر (يؤثر على الحسابات)
enum class HydrometerType { H151, H152 }

// كل قراءة يتم تسجيلها
data class HydrometerReading(
    val id: Int = (Math.random() * 10000).toInt(),
    val elapsedTime: String = "", // t (in minutes)
    val hydrometerReading: String = "", // R
    val temperature: String = "" // T (°C)
)

// النتائج المحسوبة لكل قراءة
data class HydrometerResult(
    val reading: HydrometerReading,
    val correctedReading: Double, // Rc
    val effectiveDepth: Double, // L
    val particleDiameter: Double, // D (mm)
    val percentFiner: Double, // P (%)
    val viscosity: Double, // إتا (لحساب K)
    val K: Double // ثابت (لحساب D)
)

class HydrometerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HydrometerUiState())
    val uiState: StateFlow<HydrometerUiState> = _uiState.asStateFlow()

    // --- وظائف لتحديث المدخلات الأساسية ---

    fun onSoilWeightChange(value: String) {
        _uiState.update { it.copy(soilWeight = value) }
    }

    fun onSpecificGravityChange(value: String) {
        _uiState.update { it.copy(specificGravity = value) }
    }

    fun onMeniscusCorrectionChange(value: String) {
        _uiState.update { it.copy(meniscusCorrection = value) }
    }

    fun onZeroCorrectionChange(value: String) {
        _uiState.update { it.copy(zeroCorrection = value) }
    }

    fun onDispersingAgentCorrectionChange(value: String) {
        _uiState.update { it.copy(dispersingAgentCorrection = value) }
    }

    // --- وظائف لإدارة قائمة القراءات الديناميكية ---

    fun addReading() {
        _uiState.update {
            val newList = it.readings.toMutableList()
            newList.add(HydrometerReading())
            it.copy(readings = newList)
        }
    }

    fun removeReading(id: Int) {
        _uiState.update {
            val newList = it.readings.filterNot { reading -> reading.id == id }
            it.copy(readings = newList)
        }
    }

    fun onReadingChanged(id: Int, time: String, reading: String, temp: String) {
        _uiState.update {
            val newList = it.readings.map { r ->
                if (r.id == id) {
                    r.copy(elapsedTime = time, hydrometerReading = reading, temperature = temp)
                } else {
                    r
                }
            }
            it.copy(readings = newList)
        }
    }

    // --- الوظيفة الأساسية للحساب ---

    fun calculateResults() {
        val state = _uiState.value
        val gs = state.specificGravity.toDoubleOrNull() ?: 2.65
        val ws = state.soilWeight.toDoubleOrNull() ?: 0.0
        val cm = state.meniscusCorrection.toDoubleOrNull() ?: 0.0
        val cz = state.zeroCorrection.toDoubleOrNull() ?: 0.0

        if (ws == 0.0) {
            // يمكنك إظهار رسالة خطأ هنا
            return
        }

        val resultsList = mutableListOf<HydrometerResult>()

        // (a) - معامل التصحيح لـ Gs
        // a = (Gs * 1.65) / ((Gs - 1) * 2.65)
        val a = SoilLogic.getGsCorrectionFactor(gs)

        for (reading in state.readings) {
            val t = reading.elapsedTime.toDoubleOrNull()
            val R = reading.hydrometerReading.toDoubleOrNull()
            val T = reading.temperature.toDoubleOrNull()

            if (t == null || R == null || T == null) continue

            // 1. تصحيح درجة الحرارة (Ct) - هذا جدول قياسي
            // سنستخدم تقديراً خطياً بسيطاً كمثال هنا
            val ct = SoilLogic.getTemperatureCorrection(T)

            // 2. القراءة المصححة (Rc)
            // Rc = R + Cm - Cz + Ct
            val rc = R + cm - cz + ct

            // 3. النسبة المئوية المارة (Percent Finer)
            // P = (Rc * a / Ws) * 100
            val percentFiner = (rc * a / ws) * 100

            // 4. العمق الفعال (L) - يعتمد على نوع الهيدروميتر (152H)
            // L = 16.29 - (0.164 * R) [كمثال لـ 152H، بالـ cm]
            val L = SoilLogic.getEffectiveDepth(R, HydrometerType.H152) // بالـ cm

            // 5. لزوجة الماء (Viscosity - η) - تعتمد على الحرارة T
            val viscosity = SoilLogic.getWaterViscosity(T) // (Pa·s)
            val unitWeightWater = SoilLogic.getWaterUnitWeight(T) // (g/cm³)

            // 6. ثابت K (لحساب D)
            // K = sqrt( (30 * η) / (980 * (Gs - G_water)) )
            // يجب توحيد الوحدات
            val K = SoilLogic.getKFactor(gs, T)

            // 7. قطر الحبيبة (D)
            // D = K * sqrt(L / t)
            val particleDiameter = K * sqrt(L / t) // D in mm, L in cm, t in min

            resultsList.add(
                HydrometerResult(
                    reading = reading,
                    correctedReading = rc,
                    effectiveDepth = L,
                    particleDiameter = particleDiameter,
                    percentFiner = percentFiner,
                    viscosity = viscosity,
                    K = K
                )
            )
        }

        _uiState.update { it.copy(results = resultsList, isCalculated = true) }
    }

    fun clearData() {
        _uiState.value = HydrometerUiState() // إعادة تعيين للحالة الأولية
    }
}