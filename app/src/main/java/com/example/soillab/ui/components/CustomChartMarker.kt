package com.example.soillab.ui.components

import android.content.Context
import android.widget.TextView
import com.example.soillab.R
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import java.util.*
import kotlin.math.pow

class CustomChartMarker(context: Context, layoutResource: Int) : MarkerView(context, layoutResource) {

    private val tvContent: TextView = findViewById(R.id.tvContent)

    override fun refreshContent(e: Entry, highlight: Highlight) {
        // Reverse log scale to show actual size
        val sizeMm = 10f.pow(-e.x)
        val value = e.y
        tvContent.text = String.format(Locale.US, "Size: %.3f mm\nPassing: %.1f%%", sizeMm, value)
        super.refreshContent(e, highlight)
    }

    override fun getOffset(): MPPointF {
        return MPPointF((-(width / 2)).toFloat(), (-height).toFloat())
    }
}
