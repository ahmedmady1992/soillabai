package com.example.soillab.reports.engine

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

object ReportStyle {
    // Page Config (A4 Standard at 72 DPI)
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN = 40f

    // Colors
    val COLOR_PRIMARY = Color.rgb(0, 51, 102)   // Dark Blue
    val COLOR_ACCENT = Color.rgb(240, 240, 240) // Light Gray
    val COLOR_FAIL = Color.rgb(180, 0, 0)       // Red
    val COLOR_PASS = Color.rgb(0, 128, 0)       // Green
    val COLOR_TEXT = Color.BLACK
    val COLOR_GRID = Color.LTGRAY
    val COLOR_ROW_ODD = Color.rgb(245, 245, 245)

    // --- Core Paints ---

    val titlePaint = Paint().apply {
        color = COLOR_PRIMARY
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    val subtitlePaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    val headerPaint = Paint().apply {
        color = COLOR_TEXT
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    val bodyPaint = Paint().apply {
        color = COLOR_TEXT
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    val smallPaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    val labelPaint = Paint().apply {
        color = Color.GRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    val valuePaint = Paint().apply {
        color = COLOR_TEXT
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    // --- Table Paints ---

    val tableHeaderPaint = Paint().apply {
        color = Color.WHITE
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    val tableHeaderBgPaint = Paint().apply {
        color = COLOR_PRIMARY
        style = Paint.Style.FILL
    }

    val rowOddPaint = Paint().apply {
        color = COLOR_ROW_ODD
        style = Paint.Style.FILL
    }

    val borderPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        isAntiAlias = true
    }

    // --- Graph Paints ---

    val graphGridPaint = Paint().apply {
        color = Color.parseColor("#E0E0E0")
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
    }

    val graphBorderPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
    }

    val curvePaint = Paint().apply {
        color = Color.BLUE
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        isAntiAlias = true
        pathEffect = android.graphics.CornerPathEffect(10f)
    }

    val specLimitPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 5f), 0f)
        isAntiAlias = true
    }

    // --- Legacy Aliases (To fix Proctor errors) ---
    // These map old names to new standard paints
    val boldTextPaint get() = headerPaint
    val textPaint get() = bodyPaint
    val headerFillPaint get() = tableHeaderBgPaint
    val chartLinePaint get() = curvePaint
    val chartPointPaint get() = Paint().apply { color = Color.RED; style = Paint.Style.FILL }
}