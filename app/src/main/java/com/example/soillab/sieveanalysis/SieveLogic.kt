package com.example.soillab.sieveanalysis

import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 🧠 المحرك الهندسي الشامل (The Core Engineering Engine)
 * يحتوي على:
 * 1. SieveAnalysisCalculator: الحسابات الرياضية الأساسية.
 * 2. AashtoClassifier: تصنيف التربة حسب كود الطرق الأمريكي.
 * 3. UscsClassifier: تصنيف التربة الموحد (الجيوتقني).
 */
object SieveAnalysisCalculator {

    fun calculate(sieves: List<Sieve>, params: ClassificationParameters): SieveAnalysisResult {
        // 1. التحقق من المدخلات الأساسية
        val initialWeight = params.initialWeight.toDoubleOrNull() ?: return SieveAnalysisResult()
        if (initialWeight <= 0.0) return SieveAnalysisResult()

        // 2. معالجة المناخل وحساب النسب
        val calculatedSieves = processSieves(sieves, initialWeight)

        // 3. حساب الفقد (Loss)
        val finalRetainedSum = calculatedSieves.find { it.name.equals("Pan", true) }?.cumulativeRetained
            ?: calculatedSieves.maxOfOrNull { it.cumulativeRetained } ?: 0.0
        val lossPct = ((initialWeight - finalRetainedSum) / initialWeight) * 100.0

        // 4. استخراج النسب المكونة (Gravel, Sand, Fines) بدقة الاستيفاء
        val p4 = getInterpolatedPassing(calculatedSieves, 4.75) ?: 100.0
        val p200 = getInterpolatedPassing(calculatedSieves, 0.075) ?: 0.0

        val gravel = max(0.0, 100.0 - p4)
        val fines = max(0.0, p200)
        val sand = max(0.0, 100.0 - gravel - fines)

        // 5. المعاملات الهندسية (D-Values & Coefficients)
        val d10 = getDx(calculatedSieves, 10.0)
        val d30 = getDx(calculatedSieves, 30.0)
        val d60 = getDx(calculatedSieves, 60.0)

        var cu: Double? = null
        var cc: Double? = null
        if (d10 != null && d60 != null && d10 > 0) cu = d60 / d10
        if (d10 != null && d30 != null && d60 != null && d10 > 0 && d60 > 0) cc = (d30 * d30) / (d10 * d60)

        // 6. حساب معامل النعومة (Fineness Modulus) للركام
        val finenessModulus = calculateFinenessModulus(calculatedSieves)

        // 7. إجراء التصنيفات (AASHTO & USCS)
        val ll = params.liquidLimit.toDoubleOrNull() ?: 0.0
        val pl = params.plasticLimit.toDoubleOrNull() ?: 0.0
        val pi = if (ll > 0 && pl > 0) max(0.0, ll - pl) else 0.0

        // AASHTO
        val aashtoData = AashtoClassifier.classify(calculatedSieves, ll, pi)
        val aashtoResult = AASHTOResult(
            group = aashtoData.group,
            groupIndex = aashtoData.groupIndex,
            description = "" // الوصف يتم جلبه في الـ UI من الموارد (aashtoData.materialDescRes)
        )

        // USCS (Unified Soil Classification System) - 🔥 ميزة متطورة
        val uscsData = UscsClassifier.classify(p4, p200, d10, d30, d60, cu, cc, ll, pi)
        val uscsResult = USCSResult(
            groupSymbol = uscsData.symbol,
            groupName = uscsData.name
        )

        return SieveAnalysisResult(
            sieves = calculatedSieves,
            percentGravel = gravel.toFloat(),
            percentSand = sand.toFloat(),
            percentFines = fines.toFloat(),
            d10 = d10, d30 = d30, d60 = d60,
            cu = cu, cc = cc,
            finenessModulus = finenessModulus.toFloat(),
            materialLossPercentage = lossPct.toFloat(),
            classification = SoilClassificationResult(
                aashto = aashtoResult,
                uscs = uscsResult,
                aiCommentaryResId = determineCommentary(aashtoResult, uscsResult) // تعليق ذكي
            )
        )
    }

    // --- Helper Logic ---

    private fun processSieves(sieves: List<Sieve>, initialWeight: Double): List<Sieve> {
        val processed = mutableListOf<Sieve>()

        // التأكد من وجود Pan للحسابات
        val hasPan = sieves.any { it.name.equals("Pan", true) }

        for (sieve in sieves) {
            val retained = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
            var passing = 0.0

            if (!sieve.name.equals("Pan", ignoreCase = true)) {
                passing = ((initialWeight - retained) / initialWeight) * 100.0
                passing = passing.coerceIn(0.0, 100.0)
            }

            processed.add(sieve.copy(
                cumulativeRetained = retained,
                percentPassing = passing
            ))
        }
        return processed
    }

    private fun calculateFinenessModulus(sieves: List<Sieve>): Double {
        val standardSieves = listOf(0.150, 0.300, 0.600, 1.18, 2.36, 4.75, 9.5, 19.0, 37.5, 75.0, 150.0)
        var sumCumRetainedPct = 0.0

        for (stdSize in standardSieves) {
            // نبحث عن أقرب منخل للمقاس القياسي (تسامح 5%)
            val match = sieves.find { abs(it.opening - stdSize) < (stdSize * 0.05) }
            if (match != null) {
                sumCumRetainedPct += (100.0 - match.percentPassing)
            } else {
                // إذا لم يوجد المنخل القياسي، نحاول الاستيفاء (Interpolation) لزيادة الدقة
                val interpolatedPassing = getInterpolatedPassing(sieves, stdSize)
                if (interpolatedPassing != null) {
                    sumCumRetainedPct += (100.0 - interpolatedPassing)
                }
            }
        }
        return sumCumRetainedPct / 100.0
    }

    // --- Interpolation Functions (Log-Linear) ---
    // هذه الدوال internal لكي تستخدمها الكلاسيفايرز
    internal fun getInterpolatedPassing(sieves: List<Sieve>, size: Double): Double? {
        val sorted = sieves.filter { it.opening > 0 }.sortedByDescending { it.opening }

        // Exact match
        val exact = sorted.find { abs(it.opening - size) < 0.001 }
        if (exact != null) return exact.percentPassing

        // Out of range checks
        if (sorted.isEmpty()) return null
        if (size > sorted.first().opening) return 100.0
        if (size < sorted.last().opening) return sorted.last().percentPassing

        // Interpolation
        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i + 1]
            if (s1.opening > size && s2.opening < size) {
                val logD = log10(size)
                val logD1 = log10(s1.opening)
                val logD2 = log10(s2.opening)

                if (abs(logD2 - logD1) < 1e-6) return s1.percentPassing
                return s1.percentPassing + (s2.percentPassing - s1.percentPassing) * (logD - logD1) / (logD2 - logD1)
            }
        }
        return null
    }

    internal fun getDx(sieves: List<Sieve>, percent: Double): Double? {
        val sorted = sieves.filter { it.opening > 0 }.sortedByDescending { it.opening }
        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i + 1]
            if (s1.percentPassing >= percent && s2.percentPassing <= percent) {
                if (abs(s1.percentPassing - s2.percentPassing) < 1e-6) return s1.opening
                val fraction = (percent - s1.percentPassing) / (s2.percentPassing - s1.percentPassing)
                val logD = log10(s1.opening) + fraction * (log10(s2.opening) - log10(s1.opening))
                return 10.0.pow(logD)
            }
        }
        return null
    }

    private fun determineCommentary(aashto: AASHTOResult, uscs: USCSResult): Int {
        // منطق بسيط لاقتراح تعليق بناءً على الجودة
        return if (aashto.group.startsWith("A-1") || uscs.groupSymbol.startsWith("GW")) {
            R.string.commentary_excellent_base // تحتاج لإضافة هذا المورد
        } else if (aashto.group.startsWith("A-2") || uscs.groupSymbol.startsWith("SW")) {
            R.string.commentary_good_subbase
        } else if (aashto.group.startsWith("A-6") || aashto.group.startsWith("A-7")) {
            R.string.commentary_poor_subgrade
        } else {
            0
        }
    }
}

/**
 * 🛣️ تصنيف AASHTO (الطرق)
 */
object AashtoClassifier {
    data class AashtoData(val group: String, val groupIndex: Int, val descRes: Int)

    fun classify(sieves: List<Sieve>, ll: Double, pi: Double): AashtoData {
        val p10 = SieveAnalysisCalculator.getInterpolatedPassing(sieves, 2.00) ?: 0.0
        val p40 = SieveAnalysisCalculator.getInterpolatedPassing(sieves, 0.425) ?: 0.0
        val p200 = SieveAnalysisCalculator.getInterpolatedPassing(sieves, 0.075) ?: 0.0

        // 1. حساب Group Index
        var gi = 0.0
        if (p200 > 35) {
            gi = (p200 - 35) * (0.2 + 0.005 * (ll - 40)) + 0.01 * (p200 - 15) * (pi - 10)
        } else {
            // A-2-6 and A-2-7 partial GI
            if ((ll >= 41 || pi >= 11) && (p200 <= 35 && p200 > 15)) {
                gi = 0.01 * (p200 - 15) * (pi - 10)
            }
        }
        val groupIndex = max(0, gi.roundToInt())

        // 2. التصنيف
        var group = "Unknown"
        var desc = 0 // R.string.xxx

        if (p200 <= 35) {
            // Granular
            if (p10 <= 50 && p40 <= 30 && p200 <= 15 && pi <= 6) group = "A-1-a"
            else if (p40 <= 50 && p200 <= 25 && pi <= 6) group = "A-1-b"
            else if (p40 >= 51 && p200 <= 10 && pi == 0.0) group = "A-3"
            else if (ll <= 40 && pi <= 10) group = "A-2-4"
            else if (ll >= 41 && pi <= 10) group = "A-2-5"
            else if (ll <= 40 && pi >= 11) group = "A-2-6"
            else if (ll >= 41 && pi >= 11) group = "A-2-7"
        } else {
            // Silt-Clay
            if (ll <= 40 && pi <= 10) group = "A-4"
            else if (ll >= 41 && pi <= 10) group = "A-5"
            else if (ll <= 40 && pi >= 11) group = "A-6"
            else if (ll >= 41 && pi >= 11) {
                if (pi <= ll - 30) group = "A-7-5"
                else group = "A-7-6"
            }
        }
        return AashtoData(group, groupIndex, desc)
    }
}

/**
 * 🏗️ تصنيف USCS (الجيوتقني) - ASTM D2487
 */
object UscsClassifier {
    data class UscsData(val symbol: String, val name: String)

    fun classify(
        p4: Double, p200: Double,
        d10: Double?, d30: Double?, d60: Double?,
        cu: Double?, cc: Double?,
        ll: Double, pi: Double
    ): UscsData {

        // Coarse or Fine?
        if (p200 < 50) {
            // Coarse-grained
            // Gravel or Sand?
            // %Gravel = 100 - p4, %Sand = p4 - p200.
            // If %Gravel > %Sand -> Gravel (More than half of coarse fraction is gravel)
            // Mathematically: if p4 < 50% ?? No.
            // Coarse Fraction = 100 - p200.
            // Gravel Fraction = 100 - p4.
            // Sand Fraction = p4 - p200.
            // Is Gravel > Sand? => (100 - p4) > (p4 - p200)

            val isGravel = (100.0 - p4) > (p4 - p200)

            if (isGravel) {
                // Gravels (GW, GP, GM, GC)
                if (p200 < 5) {
                    return if (isWellGraded(cu, cc, true)) UscsData("GW", "Well-graded gravel")
                    else UscsData("GP", "Poorly graded gravel")
                } else if (p200 > 12) {
                    return if (isSilty(ll, pi)) UscsData("GM", "Silty gravel")
                    else UscsData("GC", "Clayey gravel")
                } else {
                    // Dual symbols (5-12% fines)
                    val first = if (isWellGraded(cu, cc, true)) "GW" else "GP"
                    val second = if (isSilty(ll, pi)) "GM" else "GC"
                    return UscsData("$first-$second", "Gravel with fines")
                }
            } else {
                // Sands (SW, SP, SM, SC)
                if (p200 < 5) {
                    return if (isWellGraded(cu, cc, false)) UscsData("SW", "Well-graded sand")
                    else UscsData("SP", "Poorly graded sand")
                } else if (p200 > 12) {
                    return if (isSilty(ll, pi)) UscsData("SM", "Silty sand")
                    else UscsData("SC", "Clayey sand")
                } else {
                    // Dual symbols
                    val first = if (isWellGraded(cu, cc, false)) "SW" else "SP"
                    val second = if (isSilty(ll, pi)) "SM" else "SC"
                    return UscsData("$first-$second", "Sand with fines")
                }
            }
        } else {
            // Fine-grained (Silt/Clay)
            // A-line equation: PI = 0.73 * (LL - 20)
            if (ll < 50) {
                // Low plasticity (CL, ML, OL)
                return if (pi > 7 && pi > 0.73 * (ll - 20)) UscsData("CL", "Lean clay")
                else if (pi < 4 || pi < 0.73 * (ll - 20)) UscsData("ML", "Silt")
                else UscsData("CL-ML", "Silty clay") // Dual zone
            } else {
                // High plasticity (CH, MH, OH)
                return if (pi > 0.73 * (ll - 20)) UscsData("CH", "Fat clay")
                else UscsData("MH", "Elastic silt")
            }
        }
    }

    private fun isWellGraded(cu: Double?, cc: Double?, isGravel: Boolean): Boolean {
        if (cu == null || cc == null) return false
        return if (isGravel) (cu >= 4 && cc in 1.0..3.0) else (cu >= 6 && cc in 1.0..3.0)
    }

    private fun isSilty(ll: Double, pi: Double): Boolean {
        // Below A-line or PI < 4 -> Silty behavior
        return pi < 4 || pi < 0.73 * (ll - 20)
    }
}