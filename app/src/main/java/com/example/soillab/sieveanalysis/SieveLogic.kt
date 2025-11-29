package com.example.soillab.sieveanalysis

import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

// 🧠 الآلة الحاسبة الرئيسية
object SieveAnalysisCalculator {

    fun calculate(sieves: List<Sieve>, params: ClassificationParameters): SieveAnalysisResult {
        val initialWeight = params.initialWeight.toDoubleOrNull() ?: return SieveAnalysisResult()
        if (initialWeight <= 0.0) return SieveAnalysisResult()

        var finenessModulusSum = 0.0
        val calculatedSieves = mutableListOf<Sieve>()

        // المناخل القياسية لحساب معامل النعومة (FM)
        val standardFMSieves = listOf(9.5, 4.75, 2.36, 1.18, 0.600, 0.300, 0.150)

        // 1. حساب النسب (بناءً على الإدخال التراكمي)
        for (sieve in sieves) {
            val cumulativeRetained = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
            var percentPassing = 0.0

            if (!sieve.name.equals("Pan", ignoreCase = true)) {
                // المعادلة: % المار = (الوزن الكلي - المحجوز التراكمي) / الوزن الكلي * 100
                percentPassing = ((initialWeight - cumulativeRetained) / initialWeight) * 100.0
                if (percentPassing < 0) percentPassing = 0.0
                if (percentPassing > 100) percentPassing = 100.0
            } else {
                percentPassing = 0.0
            }

            // حساب معامل النعومة
            if (standardFMSieves.any { abs(it - sieve.opening) < 0.01 }) {
                finenessModulusSum += (100.0 - percentPassing)
            }

            calculatedSieves.add(sieve.copy(
                cumulativeRetained = cumulativeRetained,
                percentPassing = percentPassing
            ))
        }

        // 2. حساب الفقد
        val finalWeight = calculatedSieves.find { it.name.equals("Pan", true) }?.cumulativeRetained
            ?: calculatedSieves.maxOfOrNull { it.cumulativeRetained } ?: 0.0

        val loss = ((initialWeight - finalWeight) / initialWeight) * 100.0

        // 3. استخراج النسب المكونة
        // استخدام internal functions
        val pass4 = getInterpolatedPassing(calculatedSieves, 4.75) ?: 100.0
        val pass200 = getInterpolatedPassing(calculatedSieves, 0.075) ?: 0.0

        val gravel = max(0.0, 100.0 - pass4)
        val fines = max(0.0, pass200)
        val sand = max(0.0, 100.0 - gravel - fines)

        // 4. المعاملات الهندسية
        val d10 = getDx(calculatedSieves, 10.0)
        val d30 = getDx(calculatedSieves, 30.0)
        val d60 = getDx(calculatedSieves, 60.0)

        var cu: Double? = null
        var cc: Double? = null
        if (d10 != null && d60 != null && d10 > 0) cu = d60 / d10
        if (d10 != null && d30 != null && d60 != null && d10 > 0 && d60 > 0) cc = (d30*d30)/(d10*d60)

        return SieveAnalysisResult(
            sieves = calculatedSieves,
            percentGravel = gravel.toFloat(),
            percentSand = sand.toFloat(),
            percentFines = fines.toFloat(),
            d10 = d10, d30 = d30, d60 = d60,
            cu = cu, cc = cc,
            finenessModulus = (finenessModulusSum / 100.0).toFloat(),
            materialLossPercentage = loss.toFloat()
        )
    }

    // دوال مساعدة للاستيفاء (internal لتكون مرئية لـ AashtoClassifier)
    internal fun getInterpolatedPassing(sieves: List<Sieve>, size: Double): Double? {
        val sorted = sieves.filter { it.opening > 0 }.sortedByDescending { it.opening }

        val exact = sorted.find { abs(it.opening - size) < 0.001 }
        if (exact != null) return exact.percentPassing

        for(i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]
            if(s1.opening > size && s2.opening < size) {
                val logD = log10(size)
                val logD1 = log10(s1.opening)
                val logD2 = log10(s2.opening)
                if (abs(logD2 - logD1) < 1e-6) return s1.percentPassing
                return s1.percentPassing + (s2.percentPassing - s1.percentPassing) * (logD - logD1) / (logD2 - logD1)
            }
        }
        if (sorted.isNotEmpty()) {
            if (size > sorted.first().opening) return 100.0
            if (size < sorted.last().opening) return sorted.last().percentPassing
        }
        return null
    }

    internal fun getDx(sieves: List<Sieve>, p: Double): Double? {
        val sorted = sieves.filter { it.opening > 0 }.sortedByDescending { it.opening }
        for(i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]
            if(s1.percentPassing >= p && s2.percentPassing <= p) {
                if (abs(s1.percentPassing - s2.percentPassing) < 1e-6) return s1.opening
                val f = (p - s1.percentPassing) / (s2.percentPassing - s1.percentPassing)
                val logD = log10(s1.opening) + f * (log10(s2.opening) - log10(s1.opening))
                return 10.0.pow(logD)
            }
        }
        return null
    }
}

// 📐 كائن منطق تصنيف AASHTO
object AashtoClassifier {
    data class AashtoData(
        val group: String,
        val groupIndex: Int,
        val materialTypeRes: Int,
        val ratingRes: Int,
        val materialDescRes: Int
    )

    fun classify(sieves: List<Sieve>, ll: Double, pl: Double): AashtoData {
        // استخدام الدالة internal
        val p10 = SieveAnalysisCalculator.getInterpolatedPassing(sieves, 2.0) ?: 0.0
        val p40 = SieveAnalysisCalculator.getInterpolatedPassing(sieves, 0.425) ?: 0.0
        val p200 = SieveAnalysisCalculator.getInterpolatedPassing(sieves, 0.075) ?: 0.0

        val pi = if (pl > 0 && ll > 0) ll - pl else 0.0

        var gi = 0.0
        if (p200 > 35) {
            val term1 = (p200 - 35) * (0.2 + 0.005 * (ll - 40))
            val term2 = 0.01 * (p200 - 15) * (pi - 10)
            gi = term1 + term2
        } else {
            if ((ll >= 41 || pi >= 11) && (p200 <= 35 && p200 > 15)) {
                gi = 0.01 * (p200 - 15) * (pi - 10)
            }
        }
        var groupIndex = if (gi < 0) 0 else gi.roundToInt()

        var group = "Unknown"
        var typeRes = R.string.mat_granular
        var ratingRes = R.string.rate_excellent_good
        var descRes = 0

        if (p200 <= 35) {
            typeRes = R.string.mat_granular
            ratingRes = R.string.rate_excellent_good

            if (p10 <= 50 && p40 <= 30 && p200 <= 15 && pi <= 6) {
                group = "A-1-a"; groupIndex = 0; descRes = R.string.desc_stone_fragments
            } else if (p40 <= 50 && p200 <= 25 && pi <= 6) {
                group = "A-1-b"; groupIndex = 0; descRes = R.string.desc_stone_fragments
            } else if (p40 >= 51 && p200 <= 10 && pi == 0.0) {
                group = "A-3"; groupIndex = 0; descRes = R.string.desc_fine_sand
            } else {
                if (ll <= 40 && pi <= 10) { group = "A-2-4"; groupIndex = 0; descRes = R.string.desc_silty_clayey_gravel }
                else if (ll >= 41 && pi <= 10) { group = "A-2-5"; groupIndex = 0; descRes = R.string.desc_silty_clayey_gravel }
                else if (ll <= 40 && pi >= 11) { group = "A-2-6"; descRes = R.string.desc_silty_clayey_gravel }
                else if (ll >= 41 && pi >= 11) { group = "A-2-7"; descRes = R.string.desc_silty_clayey_gravel }
            }
        } else {
            typeRes = R.string.mat_silt_clay
            ratingRes = R.string.rate_fair_poor

            if (ll <= 40 && pi <= 10) { group = "A-4"; descRes = R.string.desc_silty_soils }
            else if (ll >= 41 && pi <= 10) { group = "A-5"; descRes = R.string.desc_silty_soils }
            else if (ll <= 40 && pi >= 11) { group = "A-6"; descRes = R.string.desc_clayey_soils }
            else if (ll >= 41 && pi >= 11) {
                if (pi <= ll - 30) { group = "A-7-5"; descRes = R.string.desc_clayey_soils }
                else { group = "A-7-6"; descRes = R.string.desc_clayey_high_plasticity }
            }
        }
        return AashtoData(group, groupIndex, typeRes, ratingRes, descRes)
    }
}