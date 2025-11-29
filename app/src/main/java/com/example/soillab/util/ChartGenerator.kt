package com.example.soillab.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.createBitmap
import com.example.soillab.cbr.CBRCalculationResult
import com.example.soillab.cbr.DesignCbrCalculator
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.components.LimitLine
import android.util.TypedValue


object ChartGenerator {

    private const val CHART_WIDTH = 800
    private const val CHART_HEIGHT = 600

    fun generateCbrChart(result: CBRCalculationResult, context: Context): Bitmap {
        val bitmap = createBitmap(CHART_WIDTH, CHART_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE) // Set background color for the chart

        val chart = LineChart(context)
        chart.layout(0, 0, CHART_WIDTH, CHART_HEIGHT)

        val entries = result.correctedPoints.map { point ->
            Entry(point.penetration.toFloat(), point.load.toFloat())
        }

        val dataSet = LineDataSet(entries, "Load-Penetration Curve").apply {
            color = Color.BLUE
            setDrawCircles(true)
            setCircleColor(Color.BLUE)
            lineWidth = 2f
            valueTextSize = 9f
        }

        val lineData = LineData(dataSet)
        chart.data = lineData

        // Customize X-axis (Penetration)
        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            axisMinimum = 0f
            granularity = 1f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "%.1f mm".format(value)
                }
            }
            textColor = Color.BLACK
            setTextSize(10f)
        }

        // Customize Y-axis (Load)
        chart.axisLeft.apply {
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            axisMinimum = 0f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "%.2f kN".format(value)
                }
            }
            textColor = Color.BLACK
            setTextSize(10f)
        }
        chart.axisRight.isEnabled = false // Disable right Y-axis

        // Add limit lines for 2.5mm and 5.0mm penetration
        val limit25mm = LimitLine(2.5f, "2.5 mm").apply {
            lineWidth = 1f
            enableDashedLine(10f, 10f, 0f)
            lineColor = Color.RED
            textColor = Color.RED
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            setTextSize(10f)
        }
        val limit50mm = LimitLine(5.0f, "5.0 mm").apply {
            lineWidth = 1f
            enableDashedLine(10f, 10f, 0f)
            lineColor = Color.RED
            textColor = Color.RED
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            setTextSize(10f)
        }
        chart.xAxis.addLimitLine(limit25mm)
        chart.xAxis.addLimitLine(limit50mm)

        // Add CBR value as a highlight or text
        val cbrTextSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f, context.resources.displayMetrics)
        chart.setExtraOffsets(5f, 5f, 5f, 5f) // Add some padding around the chart for text
        val description = Description().apply {
            text = "CBR Value: %.1f%%".format(result.finalCbrValue)
            textSize = cbrTextSize
            textColor = Color.BLACK
            // Removed: textAlign = ViewPortHandler.Position.TOP_RIGHT // This causes an unresolved reference error
        }
        chart.description = description


        chart.setNoDataText("No CBR data available.")
        chart.description.isEnabled = true
        chart.description.text = "CBR Test"
        chart.description.textSize = 12f
        chart.description.textColor = Color.BLACK

        chart.legend.apply {
            isEnabled = true
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            verticalAlignment = Legend.LegendVerticalAlignment.TOP
            orientation = Legend.LegendOrientation.HORIZONTAL
            setDrawInside(false)
            textSize = 10f
            textColor = Color.BLACK
        }

        chart.animateX(750) // Animate chart
        chart.invalidate() // Refresh chart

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
        canvas.drawColor(Color.WHITE) // Set background color for the chart

        val chart = LineChart(context)
        chart.layout(0, 0, CHART_WIDTH, CHART_HEIGHT)

        val entries = specimenResults.map { specimen ->
            Entry(specimen.achievedDryDensity.toFloat(), specimen.cbrValue.toFloat())
        }

        val dataSet = LineDataSet(entries, "Density-CBR Relationship").apply {
            color = Color.MAGENTA
            setDrawCircles(true)
            setCircleColor(Color.MAGENTA)
            lineWidth = 2f
            valueTextSize = 9f
        }

        val lineData = LineData(dataSet)
        chart.data = lineData

        // Customize X-axis (Dry Density)
        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            axisMinimum = 0f
            granularity = 0.1f // Adjust as needed
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "%.2f g/cm³".format(value)
                }
            }
            textColor = Color.BLACK
            setTextSize(10f)
        }

        // Customize Y-axis (CBR)
        chart.axisLeft.apply {
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            axisMinimum = 0f
            granularity = 1f // Adjust as needed
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "%.1f%%".format(value)
                }
            }
            textColor = Color.BLACK
            setTextSize(10f)
        }
        chart.axisRight.isEnabled = false // Disable right Y-axis

        // Add limit lines for target density and design CBR
        val targetDensityLimit = LimitLine(targetDensity.toFloat(), "Target Density: %.2f g/cm³".format(targetDensity)).apply {
            lineWidth = 1f
            enableDashedLine(10f, 10f, 0f)
            lineColor = Color.BLUE
            textColor = Color.BLUE
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            setTextSize(10f)
        }
        val designCbrLimit = LimitLine(designCbr.toFloat(), "Design CBR: %.1f%%".format(designCbr)).apply {
            lineWidth = 1f
            enableDashedLine(10f, 10f, 0f)
            lineColor = Color.GREEN
            textColor = Color.GREEN
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            setTextSize(10f)
        }
        chart.xAxis.addLimitLine(targetDensityLimit)
        chart.axisLeft.addLimitLine(designCbrLimit)


        chart.setNoDataText("No Design CBR data available.")
        chart.description.isEnabled = true
        chart.description.text = "Design CBR Test"
        chart.description.textSize = 12f
        chart.description.textColor = Color.BLACK

        chart.legend.apply {
            isEnabled = true
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            verticalAlignment = Legend.LegendVerticalAlignment.TOP
            orientation = Legend.LegendOrientation.HORIZONTAL
            setDrawInside(false)
            textSize = 10f
            textColor = Color.BLACK
        }

        chart.animateX(750) // Animate chart
        chart.invalidate() // Refresh chart

        chart.draw(canvas)
        return bitmap
    }
}
