package com.example.soillab.ui.map

import com.example.soillab.R

/**
 * Defines the geotechnical criteria used to calculate heatmap intensity.
 */
enum class HeatmapCriterion(val labelResId: Int) {
    /** Basic frequency of boreholes (Original behavior) */
    BOREHOLE_DENSITY(R.string.boreholes_label),
    
    /** Intensity based on CBR values (Red for low, Green for high) */
    CBR_VALUES(R.string.cbr_title),
    
    /** Intensity based on Maximum Dry Density results */
    DRY_DENSITY(R.string.proctor_mdd),
    
    /** Intensity based on Swelling Potential */
    SWELL_POTENTIAL(R.string.swell_potential_label)
}
