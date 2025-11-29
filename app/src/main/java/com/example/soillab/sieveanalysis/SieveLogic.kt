package com.example.soillab.sieveanalysis

import com.example.soillab.R
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

class SieveLogic @Inject constructor() {

    fun calculate(
        originalSieves: List<Sieve>,
        params: ClassificationParameters,
        selectedSpec: SieveSpecification? = null
    ): SieveCalculationResult {

        val totalSampleWeight = params.getInitialWeightDouble()
        if (totalSampleWeight <= 0.0) return SieveCalculationResult()

        // 1. Weight Calculations
        var currentCumulative = 0.0

        val washLoss = if (params.isWashed) {
            val afterWash = params.dryWeightAfterWash.toDoubleOrNull() ?: totalSampleWeight
            (totalSampleWeight - afterWash).coerceAtLeast(0.0)
        } else 0.0

        val calculatedSieves = originalSieves.map { sieve ->
            val weightInput = sieve.getRetainedDouble()

            val cumulativeRetained = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                weightInput
            } else {
                currentCumulative += weightInput
                currentCumulative
            }

            val percentRetained = if (totalSampleWeight > 0) (cumulativeRetained / totalSampleWeight) * 100.0 else 0.0
            val percentPassing = (100.0 - percentRetained).coerceIn(0.0, 100.0)

            sieve.copy(
                cumulativeRetained = cumulativeRetained,
                percentRetained = percentRetained,
                percentPassing = percentPassing
            )
        }

        val finalCumulativeWeight = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
            calculatedSieves.lastOrNull()?.cumulativeRetained ?: 0.0
        } else {
            calculatedSieves.sumOf { if (it.isPan) 0.0 else it.getRetainedDouble() }
        }

        val totalRecovered = finalCumulativeWeight + washLoss
        val errorPercent = if (totalSampleWeight > 0) abs(totalSampleWeight - totalRecovered) / totalSampleWeight * 100.0 else 0.0

        // 2. Fractions Calculation
        val p4 = findPercentPassing(calculatedSieves, 4.75)
        val p200 = findPercentPassing(calculatedSieves, 0.075)

        val percentGravel = 100.0 - p4
        val percentFines = p200
        val percentSand = p4 - p200

        // 3. Coefficients
        val validPoints = calculatedSieves.filter { !it.isPan && it.sizeMm > 0 }
        val d10 = findDiameter(validPoints, 10.0)
        val d30 = findDiameter(validPoints, 30.0)
        val d60 = findDiameter(validPoints, 60.0)

        var cu: Double? = null
        var cc: Double? = null

        if (d10 != null && d60 != null && d10 > 0) {
            cu = d60 / d10
            if (d30 != null) {
                cc = (d30.pow(2)) / (d10 * d60)
            }
        }

        // 4. Fineness Modulus
        val stdSieves = listOf(150.0, 75.0, 37.5, 19.0, 9.5, 4.75, 2.36, 1.18, 0.60, 0.30, 0.15)
        var sumCumulativeRetainedPercents = 0.0
        stdSieves.forEach { stdSize ->
            val match = calculatedSieves.minByOrNull { abs(it.sizeMm - stdSize) }
            if (match != null && abs(match.sizeMm - stdSize) < 0.05 * stdSize) {
                sumCumulativeRetainedPercents += match.percentRetained
            }
        }
        val fm = sumCumulativeRetainedPercents / 100.0

        // 5. Classification (Only if SOIL)
        var classification: SoilClassificationResult? = null
        if (params.sampleType == SampleType.SOIL) {
            val classifier = SoilClassifier()
            classification = classifier.classify(
                p200 = percentFines,
                p4 = p4,
                d10 = d10, d30 = d30, d60 = d60,
                ll = params.getLL(),
                pi = params.getPI()
            )
        }

        // 6. Specification Check (For Aggregate)
        var specCheck: SpecificationCheckResult? = null
        if (selectedSpec != null) {
            specCheck = checkSpecification(calculatedSieves, selectedSpec)
        }

        val warnings = mutableListOf<String>()
        if (errorPercent > 1.0) warnings.add("High Mass Balance Error: ${"%.2f".format(errorPercent)}%")
        if (params.sampleType == SampleType.SOIL && params.getPI() == 0.0 && percentFines > 12) warnings.add("Check Atterberg Limits (Non-Plastic Fines?)")

        return SieveCalculationResult(
            totalWeightOriginal = totalSampleWeight,
            totalWeightRetained = totalRecovered,
            washLoss = washLoss,
            errorPercent = errorPercent,
            sieves = calculatedSieves,
            percentGravel = percentGravel,
            percentSand = percentSand,
            percentFines = percentFines,
            d10 = d10, d30 = d30, d60 = d60,
            cu = cu, cc = cc,
            finenessModulus = fm,
            classification = classification,
            specCheck = specCheck,
            validationWarnings = warnings,
            isPassingQualityControl = errorPercent <= 1.0
        )
    }

    private fun checkSpecification(sieves: List<Sieve>, spec: SieveSpecification): SpecificationCheckResult {
        val failedSieves = mutableListOf<String>()
        var isPassing = true

        spec.limits.forEach { limit ->
            val matchedSieve = sieves.find { abs(it.sizeMm - limit.sizeMm) < 0.01 }

            if (matchedSieve != null) {
                if (matchedSieve.percentPassing < limit.minPassing || matchedSieve.percentPassing > limit.maxPassing) {
                    isPassing = false
                    failedSieves.add("${matchedSieve.name} (${"%.1f".format(matchedSieve.percentPassing)}%) vs [${limit.minPassing}-${limit.maxPassing}]")
                }
            }
        }

        return SpecificationCheckResult(isPassing, failedSieves)
    }

    private fun findPercentPassing(sieves: List<Sieve>, targetSize: Double): Double {
        val exact = sieves.find { abs(it.sizeMm - targetSize) < 0.001 }
        if (exact != null) return exact.percentPassing

        val sorted = sieves.filter { !it.isPan && it.sizeMm > 0 }.sortedByDescending { it.sizeMm }
        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]
            if (targetSize < s1.sizeMm && targetSize > s2.sizeMm) {
                val logTarget = log10(targetSize)
                val logS1 = log10(s1.sizeMm)
                val logS2 = log10(s2.sizeMm)
                return s1.percentPassing + (s2.percentPassing - s1.percentPassing) * ((logTarget - logS1) / (logS2 - logS1))
            }
        }

        if (sorted.isNotEmpty()) {
            if (targetSize > sorted.first().sizeMm) return 100.0
            if (targetSize < sorted.last().sizeMm) return sorted.last().percentPassing
        }
        return 0.0
    }

    private fun findDiameter(sieves: List<Sieve>, percentPassingTarget: Double): Double? {
        val sorted = sieves.sortedByDescending { it.sizeMm }
        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]

            if (s1.percentPassing >= percentPassingTarget && s2.percentPassing <= percentPassingTarget) {
                if (s1.percentPassing == s2.percentPassing) return s1.sizeMm

                val logD1 = log10(s1.sizeMm)
                val logD2 = log10(s2.sizeMm)
                val p1 = s1.percentPassing
                val p2 = s2.percentPassing
                val logD = logD1 + (logD2 - logD1) * (percentPassingTarget - p1) / (p2 - p1)
                return 10.0.pow(logD)
            }
        }
        return null
    }

    fun getSievesForType(type: SampleType): List<Sieve> {
        return when(type) {
            SampleType.SOIL -> listOf(
                Sieve(name = "1 1/2\"", sizeMm = 37.5),
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "No. 4", sizeMm = 4.75),
                Sieve(name = "No. 10", sizeMm = 2.00),
                Sieve(name = "No. 40", sizeMm = 0.425),
                Sieve(name = "No. 200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
            SampleType.AGGREGATE -> listOf(
                Sieve(name = "2\"", sizeMm = 50.0),
                Sieve(name = "1 1/2\"", sizeMm = 37.5),
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "1/2\"", sizeMm = 12.5),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "No. 4", sizeMm = 4.75),
                Sieve(name = "No. 8", sizeMm = 2.36),
                Sieve(name = "No. 16", sizeMm = 1.18),
                Sieve(name = "No. 30", sizeMm = 0.60),
                Sieve(name = "No. 50", sizeMm = 0.30),
                Sieve(name = "No. 100", sizeMm = 0.15),
                Sieve(name = "No. 200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
        }
    }

    fun getStandardSpecifications(): List<SieveSpecification> {
        return listOf(
            SieveSpecification("ASTM C33 Fine", "ASTM C33 Fine Agg (Concrete Sand)", listOf(
                SpecLimit(9.5, 100.0, 100.0),
                SpecLimit(4.75, 95.0, 100.0),
                SpecLimit(2.36, 80.0, 100.0),
                SpecLimit(1.18, 50.0, 85.0),
                SpecLimit(0.60, 25.0, 60.0),
                SpecLimit(0.30, 5.0, 30.0),
                SpecLimit(0.15, 0.0, 10.0)
            ), category = "ASTM"),

            SieveSpecification("ASTM C33 Size 57", "ASTM C33 Size 57 (Coarse Agg)", listOf(
                SpecLimit(37.5, 100.0, 100.0),
                SpecLimit(25.0, 95.0, 100.0),
                SpecLimit(12.5, 25.0, 60.0),
                SpecLimit(4.75, 0.0, 10.0),
                SpecLimit(2.36, 0.0, 5.0)
            ), category = "ASTM"),

            SieveSpecification("Base Course Class A", "Road Base Course Class A", listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(25.0, 70.0, 95.0),
                SpecLimit(9.5, 40.0, 65.0),
                SpecLimit(4.75, 30.0, 55.0),
                SpecLimit(0.425, 15.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            ), category = "AASHTO/Roads"),

            SieveSpecification("Subbase Class B", "Subbase Class B", listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(25.0, 55.0, 85.0),
                SpecLimit(4.75, 35.0, 60.0),
                SpecLimit(0.425, 10.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            ), category = "AASHTO/Roads")
        )
    }
}

class SoilClassifier {

    fun classify(
        p200: Double,
        p4: Double,
        d10: Double?,
        d30: Double?,
        d60: Double?,
        ll: Double,
        pi: Double
    ): SoilClassificationResult {

        val uscs = classifyUSCS(p200, p4, d10, d30, d60, ll, pi)
        val aashto = classifyAASHTO(p200, ll, pi, p4)

        val isArabic = Locale.getDefault().language == "ar"

        val customCommentary = if (isArabic) {
            generateArabicEngineeringCommentary(uscs, aashto, p200, p4, ll, pi)
        } else {
            generateEnglishEngineeringCommentary(uscs, aashto, p200, p4, ll, pi)
        }

        // 🟢 FIX: Using named arguments to prevent mismatch error
        return SoilClassificationResult(
            uscs = uscs,
            aashto = aashto,
            customCommentary = customCommentary
        )
    }

    private fun classifyUSCS(p200: Double, p4: Double, d10: Double?, d30: Double?, d60: Double?, ll: Double, pi: Double): USCSResult {
        val cu = if (d10 != null && d60 != null && d10 > 0) d60 / d10 else 0.0
        val cc = if (d10 != null && d30 != null && d60 != null && d10 > 0) (d30.pow(2)) / (d10 * d60) else 0.0
        val aLinePI = 0.73 * (ll - 20)

        var symbol = ""
        var nameResId = 0
        var nameFallback = ""

        if (p200 >= 50.0) {
            if (ll < 50) {
                if (pi > 7 && pi >= aLinePI) {
                    symbol = "CL"
                    nameResId = R.string.uscs_cl
                    nameFallback = "Lean Clay"
                } else if (pi < 4 || pi < aLinePI) {
                    symbol = "ML"
                    nameResId = R.string.uscs_ml
                    nameFallback = "Silt"
                } else {
                    symbol = "CL-ML"
                    nameResId = R.string.uscs_cl_ml
                    nameFallback = "Silty Clay"
                }
            } else {
                if (pi >= aLinePI) {
                    symbol = "CH"
                    nameResId = R.string.uscs_ch
                    nameFallback = "Fat Clay"
                } else {
                    symbol = "MH"
                    nameResId = R.string.uscs_mh
                    nameFallback = "Elastic Silt"
                }
            }
        } else {
            val coarseFraction = 100.0 - p200
            val gravelFraction = 100.0 - p4
            val gravelPctOfCoarse = if (coarseFraction > 0) (gravelFraction / coarseFraction) * 100.0 else 0.0

            if (gravelPctOfCoarse > 50.0) {
                if (p200 < 5.0) {
                    if (cu >= 4.0 && cc >= 1.0 && cc <= 3.0) {
                        symbol = "GW"
                        nameResId = R.string.uscs_gw
                        nameFallback = "Well-graded gravel"
                    } else {
                        symbol = "GP"
                        nameResId = R.string.uscs_gp
                        nameFallback = "Poorly graded gravel"
                    }
                } else if (p200 > 12.0) {
                    val isClayey = pi >= aLinePI
                    if (isClayey) {
                        symbol = "GC"
                        nameResId = R.string.uscs_gc
                        nameFallback = "Clayey gravel"
                    } else {
                        symbol = "GM"
                        nameResId = R.string.uscs_gm
                        nameFallback = "Silty gravel"
                    }
                } else {
                    symbol = "GW-GM / GP-GC"
                    nameResId = R.string.uscs_dual_gravel
                    nameFallback = "Gravel with fines"
                }
            } else {
                if (p200 < 5.0) {
                    if (cu >= 6.0 && cc >= 1.0 && cc <= 3.0) {
                        symbol = "SW"
                        nameResId = R.string.uscs_sw
                        nameFallback = "Well-graded sand"
                    } else {
                        symbol = "SP"
                        nameResId = R.string.uscs_sp
                        nameFallback = "Poorly graded sand"
                    }
                } else if (p200 > 12.0) {
                    val isClayey = pi >= aLinePI
                    if (isClayey) {
                        symbol = "SC"
                        nameResId = R.string.uscs_sc
                        nameFallback = "Clayey sand"
                    } else {
                        symbol = "SM"
                        nameResId = R.string.uscs_sm
                        nameFallback = "Silty sand"
                    }
                } else {
                    symbol = "SW-SM / SP-SC"
                    nameResId = R.string.uscs_dual_sand
                    nameFallback = "Sand with fines"
                }
            }
        }
        return USCSResult(symbol, nameResId, nameFallback)
    }

    private fun classifyAASHTO(p200: Double, ll: Double, pi: Double, p4: Double): AASHTOResult {
        val f = p200
        val part1 = (f - 35).coerceAtLeast(0.0) * (0.2 + 0.005 * (ll - 40))
        val part2 = 0.01 * (f - 15).coerceAtLeast(0.0) * (pi - 10).coerceAtLeast(0.0)
        val gi = part1 + part2

        var group = "A-X"
        var descResId = 0
        var descFallback = ""

        if (p200 <= 35.0) {
            if (pi < 6 && p200 < 15) { group = "A-1"; descResId = R.string.aashto_a1; descFallback = "Stone fragments, gravel and sand" }
            else if (pi == 0.0 && p200 < 10) { group = "A-3"; descResId = R.string.aashto_a3; descFallback = "Fine sand" }
            else {
                if (ll <= 40) {
                    group = if (pi <= 10) "A-2-4" else "A-2-6"
                } else {
                    group = if (pi <= 10) "A-2-5" else "A-2-7"
                }
                descResId = R.string.aashto_a2; descFallback = "Silty or clayey gravel and sand"
            }
        } else {
            if (ll <= 40) {
                group = if (pi <= 10) "A-4" else "A-6"
                descResId = if(group == "A-4") R.string.aashto_a4 else R.string.aashto_a6
            } else {
                if (pi <= 10) {
                    group = "A-5"
                    descResId = R.string.aashto_a5
                } else {
                    val comparisonVal = ll - 30
                    group = if (pi <= comparisonVal) "A-7-5" else "A-7-6"
                    descResId = R.string.aashto_a7
                }
            }
            if (descResId == 0) { descResId = R.string.aashto_silt_clay; descFallback = "Silty or clayey soils" }
        }

        return AASHTOResult(group, gi, descResId, descFallback)
    }

    private fun generateArabicEngineeringCommentary(
        uscs: USCSResult,
        aashto: AASHTOResult,
        p200: Double,
        p4: Double,
        ll: Double,
        pi: Double
    ): String {
        val sb = StringBuilder()

        sb.append("📋 **ملخص التصنيف:**\n")
        sb.append("• **نظام USCS:** ${uscs.groupSymbol}\n")
        sb.append("• **نظام AASHTO:** ${aashto.groupName}\n\n")

        val sand = (p4 - p200).coerceAtLeast(0.0)
        val gravel = (100 - p4).coerceAtLeast(0.0)

        sb.append("📊 **توزيع المكونات:**\n")
        sb.append("• **الحصى:** ${"%.1f".format(gravel)}%\n")
        sb.append("• **الرمل:** ${"%.1f".format(sand)}%\n")
        sb.append("• **المواد الناعمة (طمي/طين):** ${"%.1f".format(p200)}%\n\n")

        sb.append("🏗️ **السلوك الهندسي المتوقع:**\n")
        if (p200 > 50) {
            sb.append("هذه تربة ناعمة الحبيبات (Fine-grained Soil)، وخواصها محكومة باللدونة:\n")
            if (ll > 50) {
                sb.append("⚠️ **قابلية عالية للانتفاخ:** حد السيولة ($ll) يشير إلى احتمالية عالية للتغير الحجمي والانتفاخ عند التعرض للرطوبة. تتطلب هذه التربة إدارة حذرة للمياه.\n")
            } else {
                sb.append("✅ **لدونة منخفضة/متوسطة:** تعتبر مستقرة نسبياً عند استخدامها في الردميات، بشرط التحكم الجيد في الدمك ونسبة الرطوبة.\n")
            }

            if (aashto.group.startsWith("A-7")) {
                sb.append("⛔ **تحذير:** تصنيف A-7 يشير عادةً إلى تربة ضعيفة جداً كطبقة تأسيس (Poor Subgrade) وعرضة لمشاكل الانتفاخ والانكماش.\n")
            }
        } else {
            sb.append("هذه تربة حبيبية خشنة (Coarse-grained Soil)، تعتمد قوتها على الاحتكاك الداخلي:\n")

            if (p200 < 5) {
                sb.append("✅ **صرف ممتاز:** نسبة المواد الناعمة المنخفضة (<5%) تضمن نفاذية عالية وعدم التأثر بالصقيع.\n")
                if (uscs.groupSymbol.startsWith("GW") || uscs.groupSymbol.startsWith("SW")) {
                    sb.append("💎 **تدرج مثالي:** التوزيع الجيد للحبيبات يوفر كثافة عالية وقدرة تحمل ممتازة.\n")
                } else {
                    sb.append("ℹ️ **تدرج فقير:** قد تواجه صعوبة في الدمك بسبب نقص بعض المقاسات، لكنها ممتازة كطبقة ترشيح.\n")
                }
            } else if (p200 > 12) {
                if (uscs.groupSymbol.endsWith("C")) {
                    sb.append("💧 **نفاذية منخفضة:** وجود الطين يقلل النفاذية بشكل كبير.\n")
                } else {
                    sb.append("⚠️ **حساسية للرطوبة:** الطمي يجعل التربة حساسة جداً للتغير في المحتوى المائي أثناء الدمك، وقد يحدث لها (Pumping) عند التشبع.\n")
                }
            }
        }
        sb.append("\n")

        sb.append("✅ **الاستخدامات المقترحة:**\n")
        when {
            uscs.groupSymbol == "GW" || uscs.groupSymbol == "SW" ->
                sb.append("• طبقة أساس (Base Course) للطرق.\n• ردم إنشائي (Structural Fill) خلف الجدران الاستنادية.\n• طبقة تأسيس ممتازة.")
            uscs.groupSymbol == "GP" || uscs.groupSymbol == "SP" ->
                sb.append("• طبقات الصرف والفلترة (Drainage Layers).\n• يمكن استخدامها في الردميات مع العناية بالدمك.")
            uscs.groupSymbol == "GC" || uscs.groupSymbol == "SC" ->
                sb.append("• قلب السدود الترابية (Core) لمانعيتها للماء.\n• طبقة سطحية للطرق غير المعبدة (Binder).")
            uscs.groupSymbol == "GM" || uscs.groupSymbol == "SM" ->
                sb.append("• طبقة تأسيس (Subgrade) مقبولة إلى جيدة.\n• تتطلب حماية من المياه والصقيع.")
            uscs.groupSymbol == "CH" || uscs.groupSymbol == "MH" ->
                sb.append("⛔ **تربة إشكالية:** يفضل استبدالها أو معالجتها (تثبيت بالجير/الأسمنت) قبل استخدامها كطبقة تأسيس.\n• لا تصلح للردم الإنشائي.")
            uscs.groupSymbol == "CL" || uscs.groupSymbol == "ML" ->
                sb.append("• مقبولة في الردميات العادية (Embankments) مع ضبط الرطوبة.\n• غير مفضلة في المناطق الرطبة جداً.")
            else -> sb.append("• يرجى إجراء اختبارات CBR و Proctor لتحديد الصلاحية بدقة.")
        }

        return sb.toString()
    }

    private fun generateEnglishEngineeringCommentary(
        uscs: USCSResult,
        aashto: AASHTOResult,
        p200: Double,
        p4: Double,
        ll: Double,
        pi: Double
    ): String {
        val sb = StringBuilder()

        sb.append("📋 **Classification Summary:**\n")
        sb.append("• **USCS:** ${uscs.groupSymbol}\n")
        sb.append("• **AASHTO:** ${aashto.groupName}\n\n")

        val sand = (p4 - p200).coerceAtLeast(0.0)
        val gravel = (100 - p4).coerceAtLeast(0.0)

        sb.append("📊 **Constituents Breakdown:**\n")
        sb.append("• **Gravel:** ${"%.1f".format(gravel)}%\n")
        sb.append("• **Sand:** ${"%.1f".format(sand)}%\n")
        sb.append("• **Fines (Silt/Clay):** ${"%.1f".format(p200)}%\n\n")

        sb.append("🏗️ **Engineering Behavior:**\n")
        if (p200 > 50) {
            sb.append("This is a fine-grained soil governed by plasticity:\n")
            if (ll > 50) {
                sb.append("⚠️ **High Swell Potential:** High Liquid Limit ($ll) indicates significant volume change potential upon wetting. Requires strict moisture control.\n")
            } else {
                sb.append("✅ **Low/Medium Plasticity:** Generally stable for embankments if properly compacted and moisture-controlled.\n")
            }
            if (aashto.group.startsWith("A-7")) {
                sb.append("⛔ **Warning:** A-7 soils are typically poor subgrade materials susceptible to high volume changes.\n")
            }
        } else {
            sb.append("This is a coarse-grained granular soil relying on inter-particle friction:\n")
            if (p200 < 5) {
                sb.append("✅ **Excellent Drainage:** Low fines content (<5%) ensures high permeability and non-frost susceptibility.\n")
                if (uscs.groupSymbol.startsWith("GW") || uscs.groupSymbol.startsWith("SW")) {
                    sb.append("💎 **Ideal Gradation:** Well-graded distribution offers high density and bearing capacity.\n")
                } else {
                    sb.append("ℹ️ **Poor Gradation:** May be difficult to compact but serves excellently as a drainage layer.\n")
                }
            } else if (p200 > 12) {
                if (uscs.groupSymbol.endsWith("C")) {
                    sb.append("💧 **Reduced Permeability:** Clayey fines significantly reduce drainage capabilities.\n")
                } else {
                    sb.append("⚠️ **Moisture Sensitive:** Silty fines make the soil sensitive to moisture during compaction (risk of pumping).\n")
                }
            }
        }
        sb.append("\n")

        sb.append("✅ **Potential Applications:**\n")
        when {
            uscs.groupSymbol == "GW" || uscs.groupSymbol == "SW" ->
                sb.append("• Base course for pavements.\n• Structural fill.\n• Excellent subgrade.")
            uscs.groupSymbol == "GP" || uscs.groupSymbol == "SP" ->
                sb.append("• Drainage blankets/filters.\n• General fill (care required during compaction).")
            uscs.groupSymbol == "GC" || uscs.groupSymbol == "SC" ->
                sb.append("• Impervious embankment cores.\n• Binder for unpaved roads.")
            uscs.groupSymbol == "GM" || uscs.groupSymbol == "SM" ->
                sb.append("• Fair to good subgrade.\n• Prote" +
                        "ct from saturation and frost action.")
            uscs.groupSymbol == "CH" || uscs.groupSymbol == "MH" ->
                sb.append("⛔ **Problematic Soil:** High swelling potential. Avoid as subgrade or treat with stabilization (lime/cement).\n• Not suitable for structural fill.")
            uscs.groupSymbol == "CL" || uscs.groupSymbol == "ML" ->
                sb.append("• Acceptable for common embankments with moisture control.\n• Not recommended in very wet conditions.")
            else -> sb.append("• Suitability depends on further testing (CBR, Proctor).")
        }
        return sb.toString()
    }
}