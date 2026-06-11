package com.example.soillab.asphalt.common

import android.content.Context
import com.example.soillab.R
import java.util.Locale

object AsphaltAiAnalyzer {

    /**
     * Professional analysis of Marshall results against typical JMF limits.
     */
    fun analyzeMarshall(
        context: Context,
        stabilityKn: Double,
        flowMm: Double,
        vtm: Double,
        vma: Double,
        vfa: Double,
        mixType: String
    ): String {
        val analysis = StringBuilder()
        
        // Typical wearing course limits (example)
        val minStability = 8.0 // kN
        val flowRange = 2.0..4.0 // mm
        
        analysis.append(context.getString(R.string.ai_marshall_header, mixType)).append("\n\n")

        if (stabilityKn < minStability) {
            analysis.append(context.getString(R.string.ai_stab_low, stabilityKn)).append("\n")
        } else {
            analysis.append(context.getString(R.string.ai_stab_ok, stabilityKn)).append("\n")
        }

        if (flowMm !in flowRange) {
            analysis.append(context.getString(R.string.ai_flow_issue, flowMm)).append("\n")
        } else {
            analysis.append(context.getString(R.string.ai_flow_ok, flowMm)).append("\n")
        }

        if (vtm > 5.0) {
            analysis.append(context.getString(R.string.ai_vtm_high, vtm)).append("\n")
        } else if (vtm < 3.0) {
            analysis.append(context.getString(R.string.ai_vtm_low, vtm)).append("\n")
        } else {
            analysis.append(context.getString(R.string.ai_vtm_ok, vtm)).append("\n")
        }

        if (vma < 14.0) {
            analysis.append(context.getString(R.string.ai_vma_critical, vma)).append("\n")
        } else {
            analysis.append(context.getString(R.string.ai_vma_ok, vma)).append("\n")
        }

        if (vfa < 65.0) {
            analysis.append(context.getString(R.string.ai_vfa_low, vfa)).append("\n")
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
