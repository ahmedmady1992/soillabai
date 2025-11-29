package com.example.soillab.reports.engine

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.DashPathEffect
import android.graphics.CornerPathEffect

/**
 * ملف الستايل الموحد لجميع التقارير
 * يضمن تناسق الألوان والخطوط والأحجام في كامل التطبيق
 */
object ReportStyle {
    // Page Config (A4 Standard at 72 DPI approx, usually use higher resolution logic but for Android PDF: 595x842 is standard point size)
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN = 30f

    // Colors
    val COLOR_PRIMARY = Color.rgb(0, 51, 102)   // Dark Blue (Official)
    val COLOR_ACCENT = Color.rgb(230, 240, 255) // Very Light Blue (Backgrounds)
    val COLOR_BORDER = Color.BLACK
    val COLOR_TEXT_PRIMARY = Color.BLACK
    val COLOR_TEXT_SECONDARY = Color.DKGRAY
    val COLOR_PASS = Color.rgb(0, 100, 0)       // Dark Green
    val COLOR_FAIL = Color.RED
    val COLOR_ROW_EVEN = Color.WHITE
    val COLOR_ROW_ODD = Color.rgb(245, 245, 245)
    val COLOR_GRID_MAJOR = Color.rgb(160, 160, 160)
    val COLOR_GRID_MINOR = Color.rgb(220, 220, 220)

    // --- Core Paints ---

    // 1. Texts
    val titlePaint = Paint().apply {
        color = COLOR_PRIMARY
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    val headerLabelPaint = Paint().apply {
        color = COLOR_TEXT_SECONDARY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    val headerValuePaint = Paint().apply {
        color = COLOR_TEXT_PRIMARY
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    val tableHeaderTextPaint = Paint().apply {
        color = Color.WHITE
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    val tableCellTextPaint = Paint().apply {
        color = COLOR_TEXT_PRIMARY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    // 2. Shapes & Lines
    val borderPaint = Paint().apply {
        color = COLOR_BORDER
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
        isAntiAlias = true
    }

    val fillPaintAccent = Paint().apply {
        color = COLOR_ACCENT
        style = Paint.Style.FILL
    }

    val fillPaintPrimary = Paint().apply {
        color = COLOR_PRIMARY
        style = Paint.Style.FILL
    }

    val fillPaintOddRow = Paint().apply {
        color = COLOR_ROW_ODD
        style = Paint.Style.FILL
    }

    // 3. Graph Specifics
    val graphAxisPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
        isAntiAlias = true
    }

    val graphMajorGridPaint = Paint().apply {
        color = COLOR_GRID_MAJOR
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        isAntiAlias = true
    }

    val graphMinorGridPaint = Paint().apply {
        color = COLOR_GRID_MINOR
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        isAntiAlias = true
    }

    val curvePaint = Paint().apply {
        color = Color.rgb(0, 0, 139) // DarkBlue
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        isAntiAlias = true
        pathEffect = CornerPathEffect(15f) // Smooth curves
    }

    val specLimitPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        isAntiAlias = true
    }

    val axisLabelPaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 7f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }
}