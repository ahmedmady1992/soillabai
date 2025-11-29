package com.example.soillab.sieveanalysis

import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * المحرك الهندسي لحسابات التدرج وتصنيف التربة.
 * يدعم التبديل بين الوزن التراكمي والفردي بدقة.
 */
class SieveLogic @Inject constructor() {

    fun calculate(
        originalSieves: List<Sieve>,
        params: ClassificationParameters,
        selectedSpec: SieveSpecification? = null
    ): SieveCalculationResult {

        // 1. التحقق من المدخلات الأساسية
        // الوزن الكلي الأصلي (قبل الغسيل) هو المرجع الأساسي لجميع الحسابات
        val totalOriginalMass = params.getInitialWeightDouble()
        if (totalOriginalMass <= 0.0) return SieveCalculationResult()

        // 2. حساب الفقد بالغسيل (Wash Loss)
        // الفقد = الوزن الأصلي - الوزن بعد الغسيل والتجفيف
        val dryMassAfterWash = params.dryWeightAfterWash.toDoubleOrNull() ?: totalOriginalMass
        val washLossMass = if (params.isWashed) {
            (totalOriginalMass - dryMassAfterWash).coerceAtLeast(0.0)
        } else {
            0.0
        }

        // 3. معالجة الأوزان بناءً على اختيار المستخدم (تراكمي vs فردي)
        var runningCumulativeMass = 0.0

        // استبعاد الوعاء (Pan) من القائمة للحسابات، لكن نحتفظ به لحساب نسبة الخطأ
        val panSieve = originalSieves.find { it.isPan }
        val sievesOnly = originalSieves.filter { !it.isPan }

        val processedSieves = sievesOnly.map { sieve ->
            val inputWeight = sieve.getRetainedDouble()

            val cumulativeRetained = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                // 🟢 الخيار التراكمي: المستخدم أدخل الوزن التراكمي مباشرة
                inputWeight
            } else {
                // 🟢 الخيار الفردي: نقوم نحن بجمع الأوزان تراكمياً
                runningCumulativeMass += inputWeight
                runningCumulativeMass
            }

            sieve.copy(
                retainedWeight = sieve.retainedWeight,
                cumulativeRetained = cumulativeRetained
            )
        }

        // 4. حساب النسب المئوية (Percentages)
        // معادلة المار: (الوزن الأصلي - المحجوز التراكمي) / الوزن الأصلي %
        val finalSieves = processedSieves.map { s ->
            val percentRetained = (s.cumulativeRetained / totalOriginalMass) * 100.0
            val percentPassing = (100.0 - percentRetained).coerceIn(0.0, 100.0)

            s.copy(
                percentRetained = percentRetained,
                percentPassing = percentPassing
            )
        }

        // 5. التحقق من دقة الاختبار (Mass Balance Check)
        // الوزن النهائي الذي تم نخله = (آخر وزن تراكمي للمناخل) + (وزن ما في الوعاء)
        val lastSieveCumulative = processedSieves.lastOrNull()?.cumulativeRetained ?: 0.0

        val panWeight = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
            // في التراكمي، إذا أدخل المستخدم وزناً للوعاء، غالباً ما يكون هو الوزن الكلي النهائي
            // نطرح منه آخر منخل لنعرف وزن الوعاء الصافي (لأغراض التدقيق)
            val panInput = panSieve?.getRetainedDouble() ?: 0.0
            if (panInput > lastSieveCumulative) panInput - lastSieveCumulative else 0.0
        } else {
            // في الفردي، وزن الوعاء هو الوزن الصافي الموجود فيه
            panSieve?.getRetainedDouble() ?: 0.0
        }

        // الوزن المسترجع الكلي = آخر تراكمي + وزن الوعاء + الفقد بالغسيل
        val totalRecoveredMass = lastSieveCumulative + panWeight + washLossMass
        val errorPercentage = abs(totalOriginalMass - totalRecoveredMass) / totalOriginalMass * 100.0

        // إعادة الوعاء للقائمة النهائية (للعرض في الجدول)
        val allSievesList = finalSieves + (panSieve?.copy(
            cumulativeRetained = totalRecoveredMass - washLossMass, // ما في المناخل + الوعاء
            percentRetained = ((totalRecoveredMass - washLossMass)/totalOriginalMass)*100.0,
            percentPassing = 0.0
        ) ?: Sieve(name = "Pan", isPan = true))

        // 6. الاستكمال اللوغاريتمي وحساب المكونات
        val p4 = findPercentPassing(finalSieves, 4.75)      // No.4
        val p10 = findPercentPassing(finalSieves, 2.00)     // No.10
        val p40 = findPercentPassing(finalSieves, 0.425)    // No.40
        val p200 = findPercentPassing(finalSieves, 0.075)   // No.200

        val gravel = (100.0 - p4).coerceAtLeast(0.0)
        val fines = p200 // المار من 200 يشمل الفقد بالغسيل تلقائياً عبر معادلة النسب
        val sand = (100.0 - gravel - fines).coerceAtLeast(0.0)

        // 7. المعاملات الهندسية (D10, D30, D60)
        val d10 = findDiameter(finalSieves, 10.0)
        val d30 = findDiameter(finalSieves, 30.0)
        val d60 = findDiameter(finalSieves, 60.0)

        var cu: Double? = null
        var cc: Double? = null
        if (d10 != null && d60 != null && d10 > 0) {
            cu = d60 / d10
            if (d30 != null) cc = (d30.pow(2)) / (d10 * d60)
        }

        val fm = calculateFM(finalSieves)

        // 8. التصنيف (Classification)
        var classification: SoilClassificationResult? = null
        if (params.sampleType == SampleType.SOIL) {
            classification = SoilClassifier().classify(
                fines, p4, p10, p40, d10, d30, d60, params.getLL(), params.getPI()
            )
        }

        // 9. التحقق من المواصفة
        var specCheck: SpecificationCheckResult? = null
        if (selectedSpec != null) {
            specCheck = checkSpec(finalSieves, selectedSpec)
        }

        return SieveCalculationResult(
            totalWeightOriginal = totalOriginalMass,
            totalWeightRetained = totalRecoveredMass,
            washLoss = washLossMass,
            errorPercent = errorPercentage,
            sieves = allSievesList.filter { !it.isPan },
            percentGravel = gravel,
            percentSand = sand,
            percentFines = fines,
            d10 = d10, d30 = d30, d60 = d60,
            cu = cu, cc = cc, finenessModulus = fm,
            classification = classification,
            specCheck = specCheck,
            isPassingQualityControl = errorPercentage <= 1.0
        )
    }

    private fun findPercentPassing(sieves: List<Sieve>, size: Double): Double {
        val exact = sieves.find { abs(it.sizeMm - size) < 0.001 }
        if (exact != null) return exact.percentPassing
        val sorted = sieves.filter { !it.isPan && it.sizeMm > 0 }.sortedByDescending { it.sizeMm }
        for (i in 0 until sorted.size - 1) {
            if (size < sorted[i].sizeMm && size > sorted[i+1].sizeMm) {
                val logT = log10(size); val logU = log10(sorted[i].sizeMm); val logL = log10(sorted[i+1].sizeMm)
                return sorted[i].percentPassing + (sorted[i+1].percentPassing - sorted[i].percentPassing) * ((logT - logU) / (logL - logU))
            }
        }
        if (sorted.isNotEmpty()) {
            if (size >= sorted.first().sizeMm) return 100.0
            if (size <= sorted.last().sizeMm) return sorted.last().percentPassing
        }
        return 0.0
    }

    private fun findDiameter(sieves: List<Sieve>, pct: Double): Double? {
        val sorted = sieves.sortedByDescending { it.sizeMm }
        for (i in 0 until sorted.size - 1) {
            if (sorted[i].percentPassing >= pct && sorted[i+1].percentPassing <= pct) {
                val logU = log10(sorted[i].sizeMm); val logL = log10(sorted[i+1].sizeMm)
                return 10.0.pow(logU + (logL - logU) * (pct - sorted[i].percentPassing) / (sorted[i+1].percentPassing - sorted[i].percentPassing))
            }
        }
        return null
    }

    private fun calculateFM(sieves: List<Sieve>): Double {
        val std = setOf(150.0, 75.0, 37.5, 19.0, 9.5, 4.75, 2.36, 1.18, 0.6, 0.3, 0.15)
        var sum = 0.0
        std.forEach { s -> sieves.minByOrNull { abs(it.sizeMm - s) }?.let { if(abs(it.sizeMm - s) < 0.1) sum += it.percentRetained } }
        return sum / 100.0
    }

    private fun checkSpec(sieves: List<Sieve>, spec: SieveSpecification): SpecificationCheckResult {
        val fails = mutableListOf<String>()
        var pass = true
        spec.limits.forEach { l ->
            sieves.find { abs(it.sizeMm - l.sizeMm) < 0.1 }?.let {
                if (it.percentPassing < l.minPassing || it.percentPassing > l.maxPassing) {
                    pass = false
                    fails.add("${it.name}: ${"%.1f".format(Locale.US, it.percentPassing)}% (Limit: ${l.minPassing.toInt()}-${l.maxPassing.toInt()})")
                }
            }
        }
        return SpecificationCheckResult(pass, fails)
    }

    fun getStandardSpecifications(): List<SieveSpecification> {
        return listOf(
            SieveSpecification(
                name = "ASTM C33 Fine", description = "Concrete Sand",
                limits = listOf(
                    SpecLimit(9.5, 100.0, 100.0), SpecLimit(4.75, 95.0, 100.0), SpecLimit(2.36, 80.0, 100.0),
                    SpecLimit(1.18, 50.0, 85.0), SpecLimit(0.60, 25.0, 60.0), SpecLimit(0.30, 5.0, 30.0), SpecLimit(0.15, 0.0, 10.0)
                )
            ),
            SieveSpecification(
                name = "Subbase Class B", description = "Road Base",
                limits = listOf(
                    SpecLimit(50.0, 100.0, 100.0), SpecLimit(25.0, 55.0, 85.0), SpecLimit(4.75, 35.0, 60.0),
                    SpecLimit(0.425, 10.0, 30.0), SpecLimit(0.075, 5.0, 15.0)
                )
            )
        )
    }

    fun getSievesForType(type: SampleType): List<Sieve> {
        return if (type == SampleType.SOIL) listOf(
            Sieve(name="3\"", sizeMm=75.0), Sieve(name="2\"", sizeMm=50.0), Sieve(name="1\"", sizeMm=25.0),
            Sieve(name="3/4\"", sizeMm=19.0), Sieve(name="3/8\"", sizeMm=9.5), Sieve(name="No. 4", sizeMm=4.75),
            Sieve(name="No. 10", sizeMm=2.00), Sieve(name="No. 40", sizeMm=0.425), Sieve(name="No. 200", sizeMm=0.075),
            Sieve(name="Pan", sizeMm=0.0, isPan=true)
        ) else listOf(
            Sieve(name="2\"", sizeMm=50.0), Sieve(name="1\"", sizeMm=25.0), Sieve(name="3/4\"", sizeMm=19.0),
            Sieve(name="1/2\"", sizeMm=12.5), Sieve(name="3/8\"", sizeMm=9.5), Sieve(name="No. 4", sizeMm=4.75),
            Sieve(name="No. 8", sizeMm=2.36), Sieve(name="No. 16", sizeMm=1.18), Sieve(name="No. 30", sizeMm=0.60),
            Sieve(name="No. 50", sizeMm=0.30), Sieve(name="No. 100", sizeMm=0.15), Sieve(name="No. 200", sizeMm=0.075),
            Sieve(name="Pan", sizeMm=0.0, isPan=true)
        )
    }
}

class SoilClassifier {
    fun classify(p200: Double, p4: Double, p10: Double, p40: Double, d10: Double?, d30: Double?, d60: Double?, ll: Double, pi: Double): SoilClassificationResult {
        val uscs = classifyUSCS(p200, p4, d10, d30, d60, ll, pi)
        val aashto = classifyAASHTO(p200, p10, p40, ll, pi)

        val desc = String.format(Locale.US,
            "USCS: %s (%s)\nAASHTO: %s (%s)\nComponents: Gravel %.1f%% | Sand %.1f%% | Fines %.1f%%",
            uscs.groupSymbol, uscs.groupNameFallback,
            aashto.groupName, aashto.descriptionFallback,
            (100 - p4).coerceAtLeast(0.0), (p4 - p200).coerceAtLeast(0.0), p200
        )
        return SoilClassificationResult(uscs, aashto, desc)
    }

    private fun classifyAASHTO(p200: Double, p10: Double, p40: Double, ll: Double, pi: Double): AASHTOResult {
        var grp = "A-X"; var gi = 0.0; var desc = "Unclassified"
        val f = p200
        val gi1 = (f-35).coerceAtLeast(0.0)*(0.2+0.005*(ll-40))
        val gi2 = 0.01*(f-15).coerceAtLeast(0.0)*(pi-10).coerceAtLeast(0.0)
        gi = gi1 + gi2

        if (p200 <= 35) {
            if (p10<=50 && p40<=30 && p200<=15 && pi<=6) { grp="A-1-a"; desc="Stone fragments, gravel and sand"; gi=0.0 }
            else if (p40<=50 && p200<=25 && pi<=6) { grp="A-1-b"; desc="Stone fragments, gravel and sand"; gi=0.0 }
            else if (p40>=51 && p200<=10 && pi==0.0) { grp="A-3"; desc="Fine sand"; gi=0.0 }
            else {
                if (ll<=40) { if (pi<=10) { grp="A-2-4"; desc="Silty gravel/sand"; gi=0.0 } else { grp="A-2-6"; desc="Clayey gravel/sand"; gi=gi2 } }
                else { if (pi<=10) { grp="A-2-5"; desc="Silty gravel/sand"; gi=0.0 } else { grp="A-2-7"; desc="Clayey gravel/sand"; gi=gi2 } }
            }
        } else {
            if (ll<=40) { if (pi<=10) { grp="A-4"; desc="Silty soils" } else { grp="A-6"; desc="Clayey soils" } }
            else { if (pi<=10) { grp="A-5"; desc="Silty soils" } else { if (pi<=(ll-30)) { grp="A-7-5"; desc="Clayey soils" } else { grp="A-7-6"; desc="Clayey soils" } } }
        }
        return AASHTOResult(grp, gi, 0, desc)
    }

    private fun classifyUSCS(p200: Double, p4: Double, d10: Double?, d30: Double?, d60: Double?, ll: Double, pi: Double): USCSResult {
        var sym = "N/A"; var name = "Unclassified"
        val cu = if(d10!=null && d60!=null && d10>0) d60/d10 else 0.0
        val cc = if(d10!=null && d30!=null && d60!=null && d10>0) d30.pow(2)/(d10*d60) else 0.0
        if (p200 >= 50) {
            if (ll < 50) { if (pi > 7) { sym="CL"; name="Lean Clay" } else if (pi<4) { sym="ML"; name="Silt" } else { sym="CL-ML"; name="Silty Clay" } }
            else { if (pi >= 0.73*(ll-20)) { sym="CH"; name="Fat Clay" } else { sym="MH"; name="Elastic Silt" } }
        } else {
            val sand = p4-p200; val grav = 100-p4
            if (grav > sand) {
                if (p200<5) { if (cu>=4 && cc in 1.0..3.0) { sym="GW"; name="Well-graded Gravel" } else { sym="GP"; name="Poorly graded Gravel" } }
                else if (p200>12) { if (pi>=0.73*(ll-20)) { sym="GC"; name="Clayey Gravel" } else { sym="GM"; name="Silty Gravel" } }
                else { sym="GW-GM / GP-GC"; name="Gravel with fines" }
            } else {
                if (p200<5) { if (cu>=6 && cc in 1.0..3.0) { sym="SW"; name="Well-graded Sand" } else { sym="SP"; name="Poorly graded Sand" } }
                else if (p200>12) { if (pi>=0.73*(ll-20)) { sym="SC"; name="Clayey Sand" } else { sym="SM"; name="Silty Sand" } }
                else { sym="SW-SM / SP-SC"; name="Sand with fines" }
            }
        }
        return USCSResult(sym, 0, name)
    }
}