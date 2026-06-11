package com.example.soillab.cbr

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CbrCalculatorTest {

    private val standard = TestStandard.ASTM

    @Test
    fun `calculate - standard curve without correction`() {
        val points = listOf(
            CBRDataPoint(penetration = 0.0, load = 0.0),
            CBRDataPoint(penetration = 1.27, load = 35.0),
            CBRDataPoint(penetration = 2.54, load = 95.0),
            CBRDataPoint(penetration = 5.08, load = 180.0)
        )

        val result = CBRViewModel.CBRCalculator.calculate(points, standard)

        assertThat(result.corrected).isFalse()
        assertThat(result.cbrAt2_54).isWithin(0.1).of(3.4)
        assertThat(result.cbrAt5_08).isWithin(0.1).of(4.5)
        assertThat(result.finalCbrValue).isWithin(0.1).of(4.5)
    }

    @Test
    fun `calculate - concave curve applies correction`() {
        // This curve starts shallow and must be corrected. The origin will be shifted.
        val points = listOf(
            CBRDataPoint(penetration = 0.0, load = 0.0),
            CBRDataPoint(penetration = 1.0, load = 5.0), // Initial shallow point
            CBRDataPoint(penetration = 2.0, load = 30.0),
            CBRDataPoint(penetration = 3.0, load = 80.0),
            CBRDataPoint(penetration = 5.5, load = 190.0)
        )

        val result = CBRViewModel.CBRCalculator.calculate(points, standard)

        assertThat(result.corrected).isTrue()
        // The corrected values will be higher than a direct interpolation
        assertThat(result.cbrAt2_54).isGreaterThan(3.0)
        assertThat(result.cbrAt5_08).isGreaterThan(4.0)
        assertThat(result.finalCbrValue).isEqualTo(result.cbrAt5_08)
    }
    
    @Test
    fun `calculate - handles empty or insufficient points`() {
        val emptyPoints = emptyList<CBRDataPoint>()
        val singlePoint = listOf(CBRDataPoint(0.0, 0.0))

        val resultEmpty = CBRViewModel.CBRCalculator.calculate(emptyPoints, standard)
        val resultSingle = CBRViewModel.CBRCalculator.calculate(singlePoint, standard)

        assertThat(resultEmpty.finalCbrValue).isEqualTo(0.0)
        assertThat(resultSingle.finalCbrValue).isEqualTo(0.0)
    }
}
