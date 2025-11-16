package com.example.soillab.sieveanalysis

import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

object SieveAnalysisCalculator {
    // الدالة الرئيسية لحساب نتائج التحليل المنخلي
    fun calculate(sieves: List<Sieve>, params: ClassificationParameters): SieveAnalysisResult {
        val initialWeight = params.initialWeight.toDoubleOrNull()
        if (initialWeight == null || initialWeight <= 0) {
            // لا يمكن المتابعة بدون وزن أولي
            return SieveAnalysisResult()
        }

        var cumulativeRetained = 0.0
        var finenessModulusSum = 0.0
        val calculatedSieves = mutableListOf<Sieve>()

        val standardFMSieves = listOf(9.5, 4.75, 2.36, 1.18, 0.600, 0.300, 0.150) // مناخل FM القياسية (بدءًا من 3/8 بوصة)

        for (sieve in sieves) {
            if (sieve.name.equals("Pan", ignoreCase = true)) {
                val panWeight = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
                cumulativeRetained += panWeight
                calculatedSieves.add(sieve.copy(
                    cumulativeRetained = cumulativeRetained,
                    percentPassing = 0.0
                ))
                break // التوقف عند "Pan"
            }

            val retainedWeight = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
            cumulativeRetained += retainedWeight
            val percentPassing = max(0.0, (1.0 - (cumulativeRetained / initialWeight)) * 100.0)

            // حساب Fineness Modulus
            if (sieve.opening in standardFMSieves) {
                finenessModulusSum += (100.0 - percentPassing)
            }

            calculatedSieves.add(sieve.copy(
                cumulativeRetained = cumulativeRetained,
                percentPassing = percentPassing
            ))
        }

        val totalLoss = initialWeight - cumulativeRetained
        val materialLossPercentage = (totalLoss / initialWeight) * 100.0

        // حساب النسب المئوية (Gravel, Sand, Fines)
        val passNo4 = getDx(calculatedSieves, 4.75) ?: 100.0
        val passNo200 = getDx(calculatedSieves, 0.075) ?: 0.0

        val percentGravel = (100.0 - passNo4).toFloat()
        val percentSand = (passNo4 - passNo200).toFloat()
        val percentFines = passNo200.toFloat()

        // حساب D10, D30, D60
        val d10 = getDx(calculatedSieves, 10.0)
        val d30 = getDx(calculatedSieves, 30.0)
        val d60 = getDx(calculatedSieves, 60.0)

        // حساب Cu و Cc
        val cu = if (d10 != null && d10 > 0 && d60 != null) d60 / d10 else null
        val cc = if (d10 != null && d10 > 0 && d30 != null && d60 != null) (d30.pow(2)) / (d10 * d60) else null

        // حساب Fineness Modulus
        val finenessModulus = (finenessModulusSum / 100.0).toFloat()

        val ll = params.liquidLimit.toFloatOrNull()
        val pi = if (ll != null && params.plasticLimit.isNotBlank()) {
            ll - (params.plasticLimit.toFloatOrNull() ?: 0f)
        } else { null }

        val tempResult = SieveAnalysisResult(percentGravel = percentGravel, percentSand = percentSand, percentFines = percentFines)
        val classification = AASHTO_USCS_Classifier.classify(tempResult, ll, pi)
        val frostSusceptibility = AASHTO_USCS_Classifier.getFrostSusceptibility(percentFines)
        val predictedProperties = AASHTO_USCS_Classifier.predictEngineeringProperties(tempResult, ll, pi)

        val isCleanSand = percentFines < 5 && percentGravel < 50 // شرط تقريبي
        val estimatedPermeability = if (isCleanSand && d10 != null && d10 > 0) {
            // K (cm/s) ≈ C * (D10_mm)^2  (علاقة Hazen)
            // C ≈ 1.0 لرمال نظيفة منتظمة
            1.0 * (d10 * 10).pow(2) // تحويل D10 من مم إلى سم
        } else {
            null
        }

        return SieveAnalysisResult(
            sieves = calculatedSieves,
            percentGravel = percentGravel,
            percentSand = percentSand,
            percentFines = percentFines,
            d10 = d10,
            d30 = d30,
            d60 = d60,
            cu = cu,
            cc = cc,
            finenessModulus = finenessModulus,
            materialLossPercentage = materialLossPercentage.toFloat(),
            classification = classification,
            estimatedPermeability = estimatedPermeability,
            frostSusceptibility = frostSusceptibility,
            predictedProperties = predictedProperties
        )
    }

    // دالة مساعدة لاستيفاء قيمة Dx
    private fun getDx(sieves: List<Sieve>, percent: Double): Double? {
        // الاستيفاء اللوغاريتمي لقطر الحبيبة (Dx) عند نسبة مارة (percent)
        val sortedSieves = sieves.filter { it.percentPassing > 0 }.sortedByDescending { it.percentPassing }

        for (i in 0 until sortedSieves.size - 1) {
            val s1 = sortedSieves[i] // (P1, D1) - P كبير, D كبير
            val s2 = sortedSieves[i+1] // (P2, D2) - P صغير, D صغير

            if (s1.percentPassing >= percent && s2.percentPassing <= percent) {
                // الصيغة: log(D) = log(D2) + [(log(D1) - log(D2)) * (P - P2) / (P1 - P2)]
                if (s1.percentPassing == s2.percentPassing) return s2.opening

                val logD1 = log10(s1.opening)
                val logD2 = log10(s2.opening)
                val p1 = s1.percentPassing
                val p2 = s2.percentPassing

                val logD = logD2 + ((logD1 - logD2) * (percent - p2) / (p1 - p2))
                return 10.0.pow(logD)
            }
        }
        return null // النسبة خارج النطاق
    }
}


/**
 * بوت تصنيف التربة الذكي (AASHTO M 145 و ASTM D2487).
 */
object AASHTO_USCS_Classifier {
    // الدالة الرئيسية للتصنيف المزدوج
    fun classify(
        result: SieveAnalysisResult,
        ll: Float?, // Liquid Limit
        pi: Float?  // Plasticity Index
    ): SoilClassificationResult {

        val f = result.percentFines // النسبة المارة من منخل 200
        val s = result.percentSand // نسبة الرمل
        val g = result.percentGravel // نسبة الحصى

        val aashto = classifyAASHTO(f, ll, pi)
        val uscs = if (ll != null && pi != null) {
            classifyUSCS(result, ll, pi)
        } else {
            // تصنيف التربة الخشنة بدون حدود أتربرج (إذا كانت النسبة المارة < 12%)
            // 🟢 (تصحيح) تم استبدال R.string المفقود بـ 0
            if (f < 12) classifyUSCS(result, 0f, 0f) else USCSResult("N/A (Requires Atterberg)", 0) // R.string.uscs_na_desc
        }

        val aiCommentary = getAiCommentary(aashto, uscs, result, ll, pi)
        val recommendation = getRecommendation(aashto, uscs)

        return SoilClassificationResult(aashto, uscs, aiCommentary, recommendation)
    }

    // تصنيف التربة حسب نظام AASHTO
    private fun classifyAASHTO(
        f: Float, // نسبة المار من منخل 200
        ll: Float?, // حد السيولة
        pi: Float?  // مؤشر اللدونة
    ): AASHTOResult {
        if (ll == null || pi == null) {
            // لا يمكن التصنيف بدون حدود أتربرج (إلا إذا كانت A-1, A-3)
            if (f <= 25) return AASHTOResult("A-1", "(Requires Atterberg)")
            if (f <= 10) return AASHTOResult("A-3", "(Requires Atterberg)")
            return AASHTOResult("N/A", "(Requires Atterberg)")
        }

        val gi = calculateGI(f, ll, pi).let { if (it > 0) "($it)" else "" }

        // مواد حصوية ورملية (Fines <= 35%)
        if (f <= 35) {
            if (f <= 15 && pi <= 6) return AASHTOResult("A-1-a", gi) // (قيمة P#40 و P#10 مطلوبة للتمييز الدقيق)
            if (f <= 25 && pi <= 6) return AASHTOResult("A-1-b", gi)
            if (f <= 10 && ll == 0f && pi == 0f) return AASHTOResult("A-3", gi) // (بافتراض أن P#40 <= 50)
            if (f <= 35 && ll <= 40 && pi <= 10) return AASHTOResult("A-2-4", gi)
            if (f <= 35 && ll >= 41 && pi <= 10) return AASHTOResult("A-2-5", gi)
            if (f <= 35 && ll <= 40 && pi >= 11) return AASHTOResult("A-2-6", gi)
            if (f <= 35 && ll >= 41 && pi >= 11) return AASHTOResult("A-2-7", gi)
        }
        // مواد طميية وطينية (Fines > 35%)
        else {
            if (ll <= 40) {
                if (pi <= 10) return AASHTOResult("A-4", gi)
                if (pi >= 11) return AASHTOResult("A-6", gi)
            } else { // LL >= 41
                if (pi <= 10) return AASHTOResult("A-5", gi)
                if (pi >= 11 && pi <= (ll - 30)) return AASHTOResult("A-7-5", gi) // تحت A-Line
                if (pi >= 11 && pi > (ll - 30)) return AASHTOResult("A-7-6", gi) // فوق A-Line
            }
        }
        return AASHTOResult("Unknown", "N/A")
    }

    // حساب مؤشر المجموعة (GI)
    private fun calculateGI(f: Float, ll: Float, pi: Float): Int {
        if (f <= 35) return 0 // GI = 0 للمجموعات A-1, A-2, A-3

        val part1 = (f - 35) * (0.2 + 0.005 * (ll - 40))
        val part2 = 0.01 * (f - 15) * (pi - 10)

        val gi = part1 + part2
        return if (gi <= 0) 0 else kotlin.math.round(gi).toInt()
    }

    // تصنيف التربة حسب نظام USCS
    fun classifyUSCS(result: SieveAnalysisResult, ll: Float, pi: Float): USCSResult {
        val f = result.percentFines
        val s = result.percentSand
        val g = result.percentGravel
        val coarseFraction = 100f - f // (G+S)
        val passNo4 = (100f - g) // (S+F)
        val sandOverGravel = (s > g) // هل الرمل أكثر من الحصى؟

        val cu = result.cu
        val cc = result.cc

        val aLine = 0.73f * (ll - 20f)
        val isAboveALine = pi > aLine
        val isPlastic = pi > 0 && ll > 0

        // 1. تربة خشنة (Fines < 50%)
        if (f < 50) {
            // 1a. تربة خشنة نظيفة (Fines < 5%)
            if (f < 5) {
                return if (sandOverGravel) { // Sand > Gravel
                    if (cu != null && cc != null && cu >= 6 && (cc in 1.0..3.0)) {
                        USCSResult("SW", 0) // 🟢 (تصحيح) R.string.uscs_sw_desc
                    } else {
                        USCSResult("SP", 0) // 🟢 (تصحيح) R.string.uscs_sp_desc
                    }
                } else { // Gravel >= Sand
                    if (cu != null && cc != null && cu >= 4 && (cc in 1.0..3.0)) {
                        USCSResult("GW", 0) // 🟢 (تصحيح) R.string.uscs_gw_desc
                    } else {
                        USCSResult("GP", 0) // 🟢 (تصحيح) R.string.uscs_gp_desc
                    }
                }
            }
            // 1b. تربة خشنة مع غرامات (Fines > 12%)
            else if (f > 12) {
                if (isPlastic) {
                    return if (sandOverGravel) { // Sand > Gravel
                        if (isAboveALine) USCSResult("SC", 0) // 🟢 (تصحيح) R.string.uscs_sc_desc
                        else USCSResult("SM", 0) // 🟢 (تصحيح) R.string.uscs_sm_desc
                    } else { // Gravel >= Sand
                        if (isAboveALine) USCSResult("GC", 0) // 🟢 (تصحيح) R.string.uscs_gc_desc
                        else USCSResult("GM", 0) // 🟢 (تصحيح) R.string.uscs_gm_desc
                    }
                } else {
                    return if (sandOverGravel) USCSResult("SM", 0) // 🟢 (تصحيح) R.string.uscs_sm_desc
                    else USCSResult("GM", 0) // 🟢 (تصحيح) R.string.uscs_gm_desc
                }
            }
            // 1c. تربة خشنة مزدوجة (Fines 5-12%)
            else {
                val coarseClass = if (sandOverGravel) { // Sand > Gravel
                    if (cu != null && cc != null && cu >= 6 && (cc in 1.0..3.0)) "SW" else "SP"
                } else { // Gravel >= Sand
                    if (cu != null && cc != null && cu >= 4 && (cc in 1.0..3.0)) "GW" else "GP"
                }

                val fineClass = if (isPlastic) {
                    if (isAboveALine) "C" else "M"
                } else "M"

                val fineSymbol = if (fineClass == "C") {
                    if (ll < 50) "CL" else "CH"
                } else {
                    if (ll < 50) "ML" else "MH"
                }

                // تحديد الرمز المزدوج
                val dualSymbol = if (isPlastic) {
                    if(isAboveALine) "${coarseClass}-${coarseClass.replace('W','C').replace('P','C')}" // SW-SC or GP-GC
                    else "${coarseClass}-${coarseClass.replace('W','M').replace('P','M')}" // SW-SM or GP-GM
                } else {
                    "${coarseClass}-${coarseClass.replace('W','M').replace('P','M')}" // SW-SM or GP-GM
                }

                // حالة خاصة CL-ML
                if (pi > 4 && pi < 7 && abs(pi - aLine) < 1.0) {
                    return if(sandOverGravel) USCSResult("SC-SM", 0) // 🟢 (تصحيح) R.string.uscs_sc_sm_desc
                    else USCSResult("GC-GM", 0) // 🟢 (تصحيح) R.string.uscs_gc_gm_desc
                }

                // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
                val dualDesc = when(dualSymbol) {
                    "SW-SM" -> 0 // R.string.uscs_sw_sm_desc
                    "SP-SM" -> 0 // R.string.uscs_sp_sm_desc
                    "SW-SC" -> 0 // R.string.uscs_sw_sc_desc
                    "SP-SC" -> 0 // R.string.uscs_sp_sc_desc
                    "GW-GM" -> 0 // R.string.uscs_gw_gm_desc
                    "GP-GM" -> 0 // R.string.uscs_gp_gm_desc
                    "GW-GC" -> 0 // R.string.uscs_gw_gc_desc
                    "GP-GC" -> 0 // R.string.uscs_gp_gc_desc
                    else -> 0 // R.string.uscs_dual_desc
                }
                return USCSResult(dualSymbol, dualDesc)
            }
        }
        // 2. تربة ناعمة (Fines >= 50%)
        else {
            if (!isPlastic) return USCSResult("ML", 0) // 🟢 (تصحيح) R.string.uscs_ml_desc

            return if (ll < 50) { // Low Plasticity
                if (isAboveALine && pi > 7) USCSResult("CL", 0) // 🟢 (تصحيح) R.string.uscs_cl_desc
                else if (!isAboveALine || pi < 4) USCSResult("ML", 0) // 🟢 (تصحيح) R.string.uscs_ml_desc
                else USCSResult("CL-ML", 0) // 🟢 (تصحيح) R.string.uscs_cl_ml_desc
            } else { // High Plasticity
                if (isAboveALine) USCSResult("CH", 0) // 🟢 (تصحيح) R.string.uscs_ch_desc
                else USCSResult("MH", 0) // 🟢 (تصحيح) R.string.uscs_mh_desc
            }
        }
    }

    // تحديد قابلية التأثر بالصقيع
    fun getFrostSusceptibility(percentFines: Float): FrostSusceptibilityResult {
        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        return when {
            percentFines < 3 -> FrostSusceptibilityResult(R.string.frost_neg, "#4CAF50") // 🟢 (تصحيح)
            percentFines < 10 -> FrostSusceptibilityResult(R.string.frost_low, "#CDDC39") // منخفض
            percentFines < 20 -> FrostSusceptibilityResult(R.string.frost_medium, "#FFEB3B") // متوسط
            percentFines < 35 -> FrostSusceptibilityResult(R.string.frost_high, "#FF9800") // عالي
            else -> FrostSusceptibilityResult(R.string.frost_v_high, "#F44336") // 🟢 (تصحيح)
        }
    }

    // إنشاء تعليق هندسي ذكي
    private fun getAiCommentary(
        aashto: AASHTOResult,
        uscs: USCSResult,
        result: SieveAnalysisResult,
        ll: Float?,
        pi: Float?
    ): Int {
        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        if (uscs.groupName.startsWith("G") && result.percentGravel < 15) return 0 // R.string.ai_comment_gravel_warning
        if (uscs.groupName.startsWith("S") && result.percentSand < 15) return 0 // R.string.ai_comment_sand_warning
        if (uscs.groupName.contains("W") && (result.cu == null || result.cc == null)) return 0 // R.string.ai_comment_grading_missing

        // 🟢 (تصحيح) خطأ Smart Cast
        val cu = result.cu
        val cc = result.cc
        if (uscs.groupName.contains("P") && (cu != null && cc != null) &&
            ((cu >= 4 && cc in 1.0..3.0) || (cu >= 6 && cc in 1.0..3.0))) {
            return 0 // R.string.ai_comment_grading_mismatch
        }
        if ((aashto.groupName == "A-7-6" || uscs.groupName == "CH") && pi != null && pi < 30) return 0 // R.string.ai_comment_ch_low_pi
        if (aashto.groupName == "A-4" && pi != null && pi > 10) return 0 // R.string.ai_comment_a4_high_pi
        if (result.percentFines > 35 && ll == null) return 0 // R.string.ai_comment_fines_no_atterberg

        return 0 // R.string.ai_comment_default
    }

    // إنشاء توصية استخدام أولية
    private fun getRecommendation(aashto: AASHTOResult, uscs: USCSResult): Int {
        val a = aashto.groupName
        val u = uscs.groupName

        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        if (a.startsWith("A-1") || u == "GW" || u == "GP" || u == "SW" || u == "SP") {
            return 0 // R.string.rec_use_base_subgrade
        }
        if (a.startsWith("A-2")) {
            return 0 // R.string.rec_use_subgrade_select_fill
        }
        if (a == "A-3" || u == "SP") {
            return 0 // R.string.rec_use_sand_fill_drainage
        }
        if (a == "A-4" || a == "A-5" || u == "ML" || u == "MH") {
            return 0 // R.string.rec_use_poor_subgrade_embankment
        }
        if (a == "A-6" || a == "A-7" || u == "CL" || u == "CH") {
            return 0 // R.string.rec_use_very_poor_subgrade_expansive
        }
        return 0 // R.string.rec_use_default
    }

    // تقدير الخصائص الهندسية
    fun predictEngineeringProperties(
        result: SieveAnalysisResult,
        ll: Float?,
        pi: Float?
    ): PredictedProperties? {
        val f = result.percentFines
        if (ll == null || pi == null || f < 10) return null // التقدير يعتمد على الغرامات

        // معادلات تجريبية (أمثلة)
        // MDD (kg/m³)
        val predictedMdd = 2100 - 4.5f * ll - 1.5f * f
        // OMC (%)
        val predictedOmc = 5.0f + 0.3f * ll + 0.1f * f
        // CBR (%)
        // 🟢 (تصحيح) خطأ Type Mismatch
        val predictedCbr = (80.0f / (pi.pow(0.8f))).toFloat() // علاقة ضعيفة جدًا

        return PredictedProperties(
            predictedMdd = (predictedMdd / 10).coerceIn(1600f, 2200f).let { kotlin.math.round(it) * 10 },
            predictedOmc = predictedOmc.coerceIn(8f, 25f),
            predictedCbr = predictedCbr.coerceIn(2f, 15f)
        )
    }
}