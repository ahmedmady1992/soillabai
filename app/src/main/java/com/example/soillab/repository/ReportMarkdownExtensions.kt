package com.example.soillab.repository

import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.*
import com.example.soillab.cbr.*
import com.example.soillab.consolidation.*
import com.example.soillab.correction.*
import com.example.soillab.data.*
import com.example.soillab.dcp.*
import com.example.soillab.directshear.*
import com.example.soillab.fielddensity.*
import com.example.soillab.fwd.*
import com.example.soillab.hydrometer.*
import com.example.soillab.liquidlimittest.*
import com.example.soillab.permeability.*
import com.example.soillab.proctor.*
import com.example.soillab.relativesandtest.*
import com.example.soillab.resilientmodulus.*
import com.example.soillab.sieveanalysis.*
import com.example.soillab.specificgravity.*
import com.example.soillab.strength.*
import com.example.soillab.triaxial.*
import com.example.soillab.unconfined.*
import java.util.Locale

// --- Atterberg ---
fun AtterbergTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Atterberg Data: No results computed yet."
    return """
        ### اختبار حدود أتربرج (Atterberg Limits)
        - **حد السيولة (LL):** ${res.liquidLimit}%
        - **حد اللدونة (PL):** ${res.plasticLimit}%
        - **مؤشر اللدونة (PI):** ${res.plasticityIndex}%
        - **الحالة:** ${if (res.isNonPlastic) "غير لدن (NP)" else "لدن"}
    """.trimIndent()
}

// --- Sieve ---
fun SieveTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Sieve Analysis Data: No results computed yet."
    val sieveTable = sieves.joinToString("\n") { "| ${it.name} | ${it.sizeMm} | ${it.retainedWeight} | ${it.percentPassing}% |" }
    return """
        ### اختبار التحليل المنخلي (Sieve Analysis)
        - **المكونات الرئيسية:** حصى (${res.percentGravel}%)، رمل (${res.percentSand}%)، نواعم (${res.percentFines}%)
        - **معاملات التدرج:** Cu (${res.cu})، Cc (${res.cc})
        - **تصنيف AASHTO:** ${res.classification?.aashto?.groupName}
        
        | المنخل | الفتحة (مم) | الوزن المحتجز (جم) | النسبة المارة |
        |---|---|---|---|
        $sieveTable
    """.trimIndent()
}

// --- Proctor ---
fun ProctorTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Proctor Data: No results computed yet."
    return """
        ### اختبار بروكتور (Proctor Test)
        - **نوع الاختبار:** ${test.testType}
        - **أقصى كثافة جافة (MDD):** ${res.maxDryDensity} g/cm³
        - **المحتوى المائي الأمثل (OMC):** ${res.optimumMoistureContent}%
    """.trimIndent()
}

// --- CBR ---
fun CbrTestWithDetails.toMarkdown(): String {
    val res = result ?: return "CBR Data: No results computed yet."
    return """
        ### اختبار CBR
        - **قيمة CBR النهائية:** ${res.finalCbrValue}%
        - **قيمة CBR عند 2.5 مم:** ${res.cbrAt2_5}%
        - **قيمة CBR عند 5.0 مم:** ${res.cbrAt5_0}%
        - **ملاحظات:** ${res.insights.joinToString(", ")}
    """.trimIndent()
}

// --- Sand Cone (Field Density) ---
fun SandConeTest.toMarkdown(): String {
    val res = result ?: return "Sand Cone Data: No results computed yet."
    return """
        ### اختبار الكثافة الحقلية (Sand Cone)
        - **الكثافة الجافة الحقلية:** ${res.dryDensity} g/cm³
        - **أقصى كثافة جافة (مختبر):** ${res.proctorMDD} g/cm³
        - **نسبة الرص:** ${res.compactionPercentage}%
    """.trimIndent()
}

// --- Specific Gravity ---
fun SpecificGravityTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Specific Gravity Data: No results computed yet."
    return """
        ### اختبار الوزن النوعي (Gs)
        - **الوزن النوعي عند 20 درجة:** ${res.specificGravityAt20C}
    """.trimIndent()
}

// --- Hydrometer ---
fun HydrometerTestDetails.toMarkdown(): String {
    val res = result ?: return "Hydrometer Data: No results computed yet."
    val points = res.resultPoints.joinToString("\n") { "| ${String.format(Locale.US, "%.4f", it.particleDiameter)} | ${it.percentFiner}% |" }
    return """
        ### اختبار الهيدرومتر (Hydrometer Analysis)
        
        | قطر الحبيبات (مم) | نسبة الأنعم |
        |---|---|
        $points
    """.trimIndent()
}

// --- Aggregate Quality ---
fun ClayLumpsTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Clay Lumps Data: No results computed yet."
    return """
        ### اختبار الكتل الطينية والمواد القابلة للتفتت
        - **نسبة الفقد الموزونة الكلية:** ${res.totalWeightedLossPercent}%
        - **الحالة:** ${if(res.isPassing) "PASS" else "FAIL"}
    """.trimIndent()
}

fun LaAbrasionTest.toMarkdown(): String {
    val res = result ?: return "LA Abrasion Data: No results computed yet."
    return """
        ### اختبار لوس أنجلوس للبري (LA Abrasion)
        - **التدرج:** ${data.grading}
        - **نسبة التآكل:** ${res.percentLoss}%
        - **النتيجة:** ${if (res.isPassing) "مطابق" else "غير مطابق"}
    """.trimIndent()
}

fun ParticleShapeTest.toMarkdown(): String {
    val res = result ?: return "Particle Shape Data: No results computed yet."
    return """
        ### اختبار شكل الحبيبات
        - **النسبة المختبرة:** ${data.ratio}
        - **نسبة الحبيبات (Flaky/Elongated):** ${res.percentExceedingRatio}%
    """.trimIndent()
}

fun SandEquivalentTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Sand Equivalent Data: No results computed yet."
    return """
        ### اختبار المكافئ الرملي (SE)
        - **متوسط القيمة:** ${res.averageResult}%
    """.trimIndent()
}

fun SoundnessTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Soundness Data: No results computed yet."
    return """
        ### اختبار الأصالة (Soundness)
        - **متوسط نسبة الفقد الموزونة:** ${res.weightedAverageLoss}%
    """.trimIndent()
}

// --- Strength & Settlement ---
fun UnconfinedTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "UCS Data: No results computed yet."
    return """
        ### اختبار الضغط غير المحصور (UCS)
        - **قوة الضغط (Qu):** ${res.unconfinedCompressiveStrength} kPa
        - **مقاومة القص (Su):** ${res.shearStrength} kPa
    """.trimIndent()
}

fun DirectShearTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Direct Shear Data: No results computed yet."
    return """
        ### اختبار القص المباشر (Direct Shear)
        - **زاوية الاحتكاك (Phi):** ${res.peakFrictionAngle}°
        - **التماسك (C):** ${res.peakCohesion} kPa
    """.trimIndent()
}

fun TriaxialTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Triaxial Data: No results computed yet."
    return """
        ### اختبار الضغط ثلاثي المحاور (Triaxial)
        - **زاوية الاحتكاك:** ${res.frictionAngle}°
        - **التماسك:** ${res.cohesion} kPa
    """.trimIndent()
}

fun ConsolidationTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Consolidation Data: No results computed yet."
    return """
        ### اختبار التصلب (Consolidation)
        - **معامل الانضغاط (Cc):** ${res.compressionIndex}
        - **معامل إعادة الانضغاط (Cr):** ${res.recompressionIndex}
        - **ضغط التصلب المسبق (Pc):** ${res.preconsolidationPressure} kPa
    """.trimIndent()
}

// --- Pavement & Others ---
fun PermeabilityTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Permeability Data: No results computed yet."
    return """
        ### اختبار النفاذية (Permeability)
        - **معامل النفاذية (K):** ${String.format(Locale.US, "%.2E", res.permeability)} cm/s
    """.trimIndent()
}

fun DcpTestWithDetails.toMarkdown(): String {
    val res = result ?: return "DCP Data: No results computed yet."
    return """
        ### اختبار المخروط الديناميكي (DCP)
        - **متوسط قيمة CBR المقدرة:** ${res.layers.map { it.estimatedCbr }.average()}%
        - **إجمالي العمق:** ${res.totalDepth} mm
    """.trimIndent()
}

fun FwdTestWithDetails.toMarkdown(): String {
    val res = result ?: return "FWD Data: No results computed yet."
    return """
        ### اختبار العاكس المرن (FWD)
        - **معامل المرونة السطحي (E0):** ${res.elasticModulus} MPa
    """.trimIndent()
}

fun OversizeCorrectionTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Oversize Correction Data: No results computed yet."
    return """
        ### اختبار تصحيح الحجم الزائد (Oversize Correction)
        - **الكثافة الجافة المصححة:** ${res.correctedDryDensity}
        - **المحتوى المائي المصحح:** ${res.correctedWaterContent}%
    """.trimIndent()
}

fun ResilientModulusTestWithDetails.toMarkdown(): String {
    val res = result ?: return "Resilient Modulus Data: No results computed yet."
    return """
        ### اختبار معامل المرونة (Mr)
        - **معاملات النموذج:** K1=${res.k1}, K2=${res.k2}
        - **معامل الارتباط (R²):** ${res.rSquared}
    """.trimIndent()
}

fun MaterialStrengthTestWithDetails.toMarkdown(): String {
    val res = test.result ?: return "Material Strength Data: No results computed yet."
    return """
        ### اختبار مقاومة المواد
        - **الإجهاد المحسوب:** ${res.calculatedStress} ${res.resultUnit}
    """.trimIndent()
}

fun AggregateSgTest.toMarkdown(): String {
    val res = result ?: return "Aggregate SG Data: No results computed yet."
    return """
        ### اختبار الوزن النوعي للركام (Aggregate SG)
        - **الوزن النوعي الظاهري:** ${res.avgApparentGs}
        - **نسبة الامتصاص:** ${res.avgAbsorption}%
    """.trimIndent()
}

fun UnitWeightTest.toMarkdown(): String {
    val res = result ?: return "Unit Weight Data: No results computed yet."
    return """
        ### اختبار وزن الوحدة (Unit Weight)
        - **وزن الوحدة:** ${res.unitWeight} kg/m³
        - **نسبة الفراغات:** ${res.voidsPercent}%
    """.trimIndent()
}
