package com.example.soillab.asphalt.common

import java.util.Locale

object AsphaltAiAnalyzer {

    /**
     * Professional analysis of Marshall results against typical JMF limits.
     */
    fun analyzeMarshall(
        stabilityKn: Double,
        flowMm: Double,
        vtm: Double,
        vma: Double,
        vfa: Double,
        mixType: String
    ): String {
        val analysis = StringBuilder()
        
        // Formatting for professional look
        val fStab = String.format(Locale.US, "%.2f", stabilityKn)
        val fFlow = String.format(Locale.US, "%.1f", flowMm)
        val fVtm = String.format(Locale.US, "%.1f", vtm)
        val fVma = String.format(Locale.US, "%.1f", vma)
        val fVfa = String.format(Locale.US, "%.1f", vfa)
        
        // Typical wearing course limits (example)
        val minStability = 8.0 // kN
        val flowRange = 2.0..4.0 // mm
        
        analysis.append("AI Engineering Analysis for $mixType:\n\n")

        if (stabilityKn < minStability) {
            analysis.append("⚠️ LOW STABILITY ($fStab kN): Mix may be prone to rutting. Consider increasing crushed faces or improving aggregate interlock.\n")
        } else {
            analysis.append("✅ STABILITY OK ($fStab kN).\n")
        }

        if (flowMm !in flowRange) {
            analysis.append("⚠️ FLOW ISSUE ($fFlow mm): Value outside standard 2-4mm range. High flow indicates instability; low flow indicates brittle mix.\n")
        } else {
            analysis.append("✅ FLOW OK ($fFlow mm).\n")
        }

        if (vtm > 5.0) {
            analysis.append("⚠️ HIGH Voids ($fVtm%): Mix is too porous. Risk of oxidation and water damage. Increase binder content or filler.\n")
        } else if (vtm < 3.0) {
            analysis.append("⚠️ LOW Voids ($fVtm%): Risk of bleeding and plastic deformation. Reduce binder content.\n")
        } else {
            analysis.append("✅ VOIDS (VTM) OK ($fVtm%).\n")
        }

        if (vma < 14.0) {
            analysis.append("🚫 CRITICAL VMA ($fVma%): Inadequate space for asphalt film. Mix will be dry and lack durability.\n")
        } else {
            analysis.append("✅ VMA OK ($fVma%).\n")
        }

        if (vfa < 65.0) {
            analysis.append("⚠️ LOW VFA ($fVfa%): Voids filled with asphalt is below standard. Mix may be too permeable.\n")
        }

        return analysis.toString()
    }

    fun analyzeGmm(
        gmm: Double,
        targetGmm: Double? = null
    ): String {
        val fGmm = String.format(Locale.US, "%.3f", gmm)
        val base = when {
            gmm > 2.7 -> "⚠️ UNUSUALLY HIGH Gmm ($fGmm): This indicates very heavy aggregates (e.g. Iron/Slag). Verify aggregate specific gravity (Gsb)."
            gmm < 2.3 -> "⚠️ UNUSUALLY LOW Gmm ($fGmm): Possible high binder content or lightweight aggregates. Ensure sample was fully vacuumed."
            else -> "✅ Gmm OK ($fGmm): Result is within typical ranges for basaltic/limestone HMA. Ready for VTM calculations."
        }
        
        return if (targetGmm != null && targetGmm > 0) {
            val fTarget = String.format(Locale.US, "%.3f", targetGmm)
            val diff = kotlin.math.abs(gmm - targetGmm)
            if (diff > 0.020) "$base\n\n⚠️ VARIANCE: Result differs from JMF target ($fTarget) by ${String.format(Locale.US, "%.3f", diff)}. Check for aggregate gradation shifts."
            else "$base\n\n✅ COMPLIANCE: Result is closely aligned with JMF design ($fTarget)."
        } else base
    }

    fun analyzeExtraction(
        bitumenPercent: Double,
        targetBitumen: Double? = null,
        mixType: String = "AC-14"
    ): String {
        val fBit = String.format(Locale.US, "%.2f", bitumenPercent)
        val analysis = StringBuilder()
        analysis.append("AI Quality Check for $mixType:\n\n")
        
        val min = targetBitumen?.let { it - 0.3 } ?: 4.0
        val max = targetBitumen?.let { it + 0.3 } ?: 6.0

        if (bitumenPercent > max) {
            analysis.append("❌ EXCESS BITUMEN ($fBit%): Risk of bleeding and low friction. Check batch plant scales.")
        } else if (bitumenPercent < min) {
            analysis.append("❌ LEAN MIX ($fBit%): Risk of ravelling and fatigue cracking. Increase binder dosage.")
        } else {
            analysis.append("✅ BITUMEN CONTENT OK ($fBit%).")
        }

        if (targetBitumen != null) {
            analysis.append("\n\n(Target JMF: ${String.format(Locale.US, "%.2f", targetBitumen)}%)")
        }

        return analysis.toString()
    }
}
