package com.example.soillab.permeability

import kotlin.math.log10

object PermeabilityCalculator {
    fun calculateConstantHead(q: Double, l: Double, a: Double, h: Double, t: Double): Double? {
        // K = (Q * L) / (A * h * t)
        if (a > 0 && h > 0 && t > 0) {
            return (q * l) / (a * h * t)
        }
        return null
    }

    fun calculateFallingHead(a_pipe: Double, l: Double, a: Double, t: Double, h1: Double, h2: Double): Double? {
        // K = 2.303 * (a * L) / (A * t) * log10(h1 / h2)
        if (a > 0 && t > 0 && h2 > 0 && h1 > h2) {
            return 2.303 * (a_pipe * l) / (a * t) * log10(h1 / h2)
        }
        return null
    }
}