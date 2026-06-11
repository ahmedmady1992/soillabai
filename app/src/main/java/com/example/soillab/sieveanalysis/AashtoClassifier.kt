package com.example.soillab.sieveanalysis

import kotlin.math.roundToInt

/**
 * Professional AASHTO Soil Classification Engine.
 * Implementation based on AASHTO M 145 / ASTM D3282.
 */
object AashtoClassifier {

    /**
     * Data class representing inputs needed for AASHTO classification.
     */
    data class AashtoInputs(
        val p10: Double,  // Percent passing No. 10 (2.00 mm)
        val p40: Double,  // Percent passing No. 40 (0.425 mm)
        val p200: Double, // Percent passing No. 200 (0.075 mm)
        val ll: Double,   // Liquid Limit
        val pi: Double    // Plasticity Index
    )

    /**
     * Classifies the soil and calculates the Group Index (GI).
     */
    fun classify(inputs: AashtoInputs): AASHTOResult {
        val p200 = inputs.p200
        val ll = inputs.ll
        val pi = inputs.pi

        val groupName = when {
            // --- Granular Materials (35% or less passing No. 200) ---
            p200 <= 35 -> classifyGranular(inputs)
            
            // --- Silt-Clay Materials (More than 35% passing No. 200) ---
            else -> classifySiltClay(ll, pi)
        }

        val groupIndex = calculateGroupIndex(p200, ll, pi, groupName)
        val suitability = getSuitabilityRating(groupName, groupIndex.toDouble())

        return AASHTOResult(
            groupName = groupName,
            groupIndex = groupIndex.toDouble(),
            descriptionFallback = "$suitability - ${getAashtoDescription(groupName)}"
        )
    }

    /**
     * Professional rating of soil suitability for subgrade based on Group Index.
     */
    fun getSuitabilityRating(group: String, gi: Double): String {
        return when {
            // A-1 and A-3 groups are always Excellent to Good
            group.startsWith("A-1") || group == "A-3" -> "Excellent to Good"
            
            // A-2-4 and A-2-5 are also generally Good
            group == "A-2-4" || group == "A-2-5" -> "Excellent to Good"
            
            // For other groups, GI determines the quality
            gi <= 1.0 -> "Good"
            gi <= 4.0 -> "Fair"
            gi <= 9.0 -> "Poor"
            else -> "Very Poor (Unsuitable)"
        }
    }

    private fun classifyGranular(inputs: AashtoInputs): String {
        val (p10, p40, p200, ll, pi) = inputs

        return when {
            // A-1-a: Max 50% passing #10, Max 30% passing #40, Max 15% passing #200, PI Max 6
            p10 <= 50 && p40 <= 30 && p200 <= 15 && pi <= 6 -> "A-1-a"
            
            // A-1-b: Max 50% passing #40, Max 25% passing #200, PI Max 6
            p40 <= 50 && p200 <= 25 && pi <= 6 -> "A-1-b"
            
            // A-3: Min 51% passing #40, Max 10% passing #200, PI Non-plastic (0)
            p40 >= 51 && p200 <= 10 && pi <= 0.5 -> "A-3"
            
            // A-2-4: Max 35% passing #200, LL Max 40, PI Max 10
            p200 <= 35 && ll <= 40 && pi <= 10 -> "A-2-4"
            
            // A-2-5: Max 35% passing #200, LL Min 41, PI Max 10
            p200 <= 35 && ll >= 41 && pi <= 10 -> "A-2-5"
            
            // A-2-6: Max 35% passing #200, LL Max 40, PI Min 11
            p200 <= 35 && ll <= 40 && pi >= 11 -> "A-2-6"
            
            // A-2-7: Max 35% passing #200, LL Min 41, PI Min 11
            p200 <= 35 && ll >= 41 && pi >= 11 -> "A-2-7"
            
            else -> "A-2 (Unspecified)"
        }
    }

    private fun classifySiltClay(ll: Double, pi: Double): String {
        return when {
            // A-4: LL Max 40, PI Max 10
            ll <= 40 && pi <= 10 -> "A-4"
            
            // A-5: LL Min 41, PI Max 10
            ll >= 41 && pi <= 10 -> "A-5"
            
            // A-6: LL Max 40, PI Min 11
            ll <= 40 && pi >= 11 -> "A-6"
            
            // A-7: LL Min 41, PI Min 11
            ll >= 41 && pi >= 11 -> {
                // A-7-5: PI <= LL - 30
                if (pi <= (ll - 30)) "A-7-5" else "A-7-6"
            }
            
            else -> "A-8 (Peat/Organic)"
        }
    }

    /**
     * GI = (F - 35)[0.2 + 0.005(LL - 40)] + 0.01(F - 15)(PI - 10)
     */
    private fun calculateGroupIndex(f: Double, ll: Double, pi: Double, group: String): Int {
        // Rules: GI is always 0 for A-1-a, A-1-b, A-3, A-2-4, and A-2-5
        if (group in listOf("A-1-a", "A-1-b", "A-3", "A-2-4", "A-2-5")) return 0

        // For A-2-6 and A-2-7, only the PI part of the formula is used
        val gi = if (group == "A-2-6" || group == "A-2-7") {
            0.01 * (f - 15) * (pi - 10)
        } else {
            (f - 35) * (0.2 + 0.005 * (ll - 40)) + 0.01 * (f - 15) * (pi - 10)
        }

        return gi.coerceAtLeast(0.0).roundToInt()
    }

    private fun getAashtoDescription(group: String): String {
        return when (group) {
            "A-1-a", "A-1-b" -> "Stone fragments, gravel and sand"
            "A-3" -> "Fine sand"
            "A-2-4", "A-2-5", "A-2-6", "A-2-7" -> "Silty or clayey gravel and sand"
            "A-4", "A-5" -> "Silty soils"
            "A-6", "A-7-5", "A-7-6" -> "Clayey soils"
            else -> "Unknown AASHTO class"
        }
    }
}
