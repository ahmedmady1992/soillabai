package com.example.soillab.dcp

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.pow

// يمثل كل صف إدخال
data class DcpReading(
    val id: Int = (Math.random() * 10000).toInt(),
    val cumulativeBlows: String = "",
    val cumulativePenetration: String = "" // (mm)
)

// يمثل النتائج المحسوبة لكل طبقة
data class DcpResult(
    val startDepth: Double,
    val endDepth: Double,
    val dcpIndex: Double, // (mm/blow)
    val estimatedCbr: Double // (%)
)

data class DcpUiState(
    val readings: List<DcpReading> = listOf(DcpReading(cumulativeBlows = "0", cumulativePenetration = "0")), // ابدأ دائماً بالصفر
    val results: List<DcpResult> = emptyList(),
    val isCalculated: Boolean = false
)

class DcpViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DcpUiState())
    val uiState: StateFlow<DcpUiState> = _uiState.asStateFlow()

    fun addReading() {
        _uiState.update {
            val newList = it.readings.toMutableList()
            newList.add(DcpReading())
            it.copy(readings = newList)
        }
    }

    fun removeReading(id: Int) {
        // لا تسمح بإزالة القراءة الأولى (0,0)
        if (_uiState.value.readings.any { it.id == id && it.cumulativeBlows == "0" }) {
            return
        }
        _uiState.update {
            val newList = it.readings.filterNot { reading -> reading.id == id }
            it.copy(readings = newList)
        }
    }

    fun onReadingChanged(id: Int, blows: String, penetration: String) {
        _uiState.update {
            val newList = it.readings.map { r ->
                if (r.id == id) {
                    r.copy(cumulativeBlows = blows, cumulativePenetration = penetration)
                } else {
                    r
                }
            }
            it.copy(readings = newList)
        }
    }

    fun calculateDcpResults() {
        val state = _uiState.value
        val validReadings = state.readings
            .mapNotNull {
                val blows = it.cumulativeBlows.toDoubleOrNull()
                val penetration = it.cumulativePenetration.toDoubleOrNull()
                if (blows != null && penetration != null) {
                    Pair(blows, penetration)
                } else {
                    null
                }
            }
            .sortedBy { it.second } // تأكد من الترتيب حسب العمق

        if (validReadings.size < 2) {
            // تحتاج إلى نقطتين على الأقل (نقطة البداية ونقطة واحدة أخرى)
            return
        }

        val resultsList = mutableListOf<DcpResult>()

        for (i in 1 until validReadings.size) {
            val (prevBlows, prevPen) = validReadings[i - 1]
            val (currBlows, currPen) = validReadings[i]

            val blowsInLayer = currBlows - prevBlows
            val penetrationInLayer = currPen - prevPen

            if (blowsInLayer > 0 && penetrationInLayer > 0) {
                // 1. حساب مؤشر DCP
                val dcpIndex = penetrationInLayer / blowsInLayer // (mm/blow)

                // 2. تقدير CBR (معادلة شائعة لجميع أنواع التربة)
                // CBR = 292 / (DCP_Index_mm_blow ^ 1.12)
                val estimatedCbr = 292.0 / (dcpIndex.pow(1.12))

                resultsList.add(
                    DcpResult(
                        startDepth = prevPen,
                        endDepth = currPen,
                        dcpIndex = dcpIndex,
                        estimatedCbr = estimatedCbr
                    )
                )
            }
        }

        _uiState.update { it.copy(results = resultsList, isCalculated = true) }
    }

    fun clearData() {
        // أعد التعيين إلى الحالة الأولية مع نقطة الصفر
        _uiState.value = DcpUiState(
            readings = listOf(DcpReading(cumulativeBlows = "0", cumulativePenetration = "0"))
        )
    }
}