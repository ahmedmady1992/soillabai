package com.example.soillab.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.createBitmap
import android.graphics.Canvas
import android.graphics.Color
import com.example.soillab.cbr.CBRCalculationResult
import com.example.soillab.cbr.DesignCbrCalculator
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.example.soillab.cbr.CbrSpecimenWithPoints
import com.example.soillab.cbr.LoadUnit
import com.example.soillab.cbr.TestStandard
import kotlin.math.floor
import kotlin.math.ceil

object ChartGenerator {

    private const val CHART_WIDTH = 1000
    private const val CHART_HEIGHT = 800

    fun generateCbrChart(
        result: CBRCalculationResult,
        context: Context
    ): Bitmap {
        val bitmap = createBitmap(CHART_WIDTH, CHART_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val chart = LineChart(context)
        chart.layout(0, 0, CHART_WIDTH, CHART_HEIGHT)

        // Original Points
        val originalEntries = result.correctedPoints.map {
            Entry(it.penetration.toFloat(), it.load.toFloat())
        }

        val dataSet = LineDataSet(originalEntries, "CBR Curve").apply {
            color = Color.BLUE
            setDrawCircles(true)
            setCircleColor(Color.BLUE)
            lineWidth = 3f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawValues(false)
        }

        chart.data = LineData(dataSet)

        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(true)
            axisMinimum = 0f
            axisMaximum = 13f
            labelCount = 10
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.1f".format(value)
            }
        }

        chart.axisLeft.apply {
            setDrawGridLines(true)
            axisMinimum = 0f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.1f".format(value)
            }
        }
        chart.axisRight.isEnabled = false
        chart.description.text = "Load (kN) vs Penetration (mm)"
        chart.legend.isEnabled = true
        
        chart.draw(canvas)
        return bitmap
    }

    fun generateDesignCbrMultiCurveChart(
        specimens: List<CbrSpecimenWithPoints>,
        loadUnit: LoadUnit,
        standard: TestStandard,
        context: Context
    ): Bitmap {
        val bitmap = createBitmap(CHART_WIDTH, CHART_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val chart = LineChart(context)
        chart.layout(0, 0, CHART_WIDTH, CHART_HEIGHT)

        val colors = listOf(
            Color.parseColor("#1976D2"), // Blue
            Color.parseColor("#D32F2F"), // Red
            Color.parseColor("#388E3C"), // Green
            Color.parseColor("#FBC02D"), // Amber
            Color.parseColor("#7B1FA2")  // Purple
        )

        val lineData = LineData()

        specimens.forEachIndexed { index, specimen ->
            val entries = specimen.points.mapNotNull { p ->
                val x = p.penetration
                val y = p.dialReading
                if (x != null && y != null) Entry(x.toFloat(), y.toFloat()) else null
            }.sortedBy { it.x }

            if (entries.isNotEmpty()) {
                val label = "${specimen.specimen.blowCount} Blows"
                val dataSet = LineDataSet(entries, label).apply {
                    color = colors[index % colors.size]
                    setDrawCircles(true)
                    setCircleColor(colors[index % colors.size])
                    circleRadius = 4f
                    lineWidth = 2.5f
                    mode = LineDataSet.Mode.CUBIC_BEZIER
                    setDrawValues(false)
                }
                lineData.addDataSet(dataSet)
            }
        }

        chart.data = lineData

        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(true)
            axisMinimum = 0f
            axisMaximum = 13f
            labelCount = 10
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.1f".format(value)
            }
        }

        chart.axisLeft.apply {
            setDrawGridLines(true)
            axisMinimum = 0f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.1f".format(value)
            }
        }
        chart.axisRight.isEnabled = false
        
        chart.description.isEnabled = false
        chart.legend.apply {
            isEnabled = true
            verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            orientation = Legend.LegendOrientation.HORIZONTAL
            setDrawInside(false)
        }

        chart.draw(canvas)
        return bitmap
    }

    fun generateDesignCbrChart(
        specimenResults: List<DesignCbrCalculator.SpecimenResult>,
        targetDensity: Double,
        designCbr: Double,
        context: Context
    ): Bitmap {
        val bitmap = createBitmap(CHART_WIDTH, CHART_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val chart = LineChart(context)
        chart.layout(0, 0, CHART_WIDTH, CHART_HEIGHT)

        // Sort results by density to draw a proper line
        val sortedResults = specimenResults.sortedBy { it.achievedDryDensity }
        val entries = sortedResults.map { specimen ->
            Entry(specimen.achievedDryDensity.toFloat(), specimen.cbrValue.toFloat())
        }

        val dataSet = LineDataSet(entries, "Density-CBR Relationship").apply {
            color = Color.MAGENTA
            setDrawCircles(true)
            setCircleColor(Color.MAGENTA)
            circleRadius = 6f
            lineWidth = 3f
            setDrawValues(true)
            valueTextSize = 10f
            valueTextColor = Color.DKGRAY
            mode = LineDataSet.Mode.LINEAR
        }

        chart.data = LineData(dataSet)

        // Optimize X-axis range based on actual density values
        val minDens = floor((sortedResults.minOfOrNull { it.achievedDryDensity } ?: 0.0) * 10) / 10.0 - 0.1
        val maxDens = ceil((sortedResults.maxOfOrNull { it.achievedDryDensity } ?: 2.5) * 10) / 10.0 + 0.1
        
        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            axisMinimum = minDens.toFloat().coerceAtLeast(0f)
            axisMaximum = maxDens.toFloat()
            labelCount = 5
            granularity = 0.05f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.2f".format(value)
            }
            textColor = Color.BLACK
            textSize = 12f
        }

        chart.axisLeft.apply {
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            axisMinimum = 0f
            axisMaximum = (ceil(sortedResults.maxOfOrNull { it.cbrValue } ?: 100.0) + 5).toFloat()
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.1f%%".format(value)
            }
            textColor = Color.BLACK
            textSize = 12f
        }
        chart.axisRight.isEnabled = false

        // Enhanced Limit Lines
        val targetDensityLimit = LimitLine(targetDensity.toFloat(), "T").apply {
            lineWidth = 2f
            enableDashedLine(12f, 10f, 0f)
            lineColor = Color.parseColor("#3F51B5") // Indigo
            textColor = Color.parseColor("#3F51B5")
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            textSize = 12f
        }
        val designCbrLimit = LimitLine(designCbr.toFloat(), "Design CBR: %.1f%%".format(designCbr)).apply {
            lineWidth = 2f
            enableDashedLine(12f, 10f, 0f)
            lineColor = Color.parseColor("#2E7D32") // Green
            textColor = Color.parseColor("#2E7D32")
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            textSize = 12f
        }
        
        chart.xAxis.addLimitLine(targetDensityLimit)
        chart.axisLeft.addLimitLine(designCbrLimit)

        chart.description.isEnabled = false
        chart.legend.apply {
            isEnabled = true
            verticalAlignment = Legend.LegendVerticalAlignment.TOP
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            textSize = 12f
        }

        chart.draw(canvas)
        return bitmap
    }
}
