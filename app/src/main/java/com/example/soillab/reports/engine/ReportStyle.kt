package com.example.soillab.reports.engine

import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface

/**
 * حاوية لجميع أدوات الرسم (Paints) لضمان توحيد الشكل في كل التقارير.
 */
class ReportStyle {
    val borderPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
        color = Color.BLACK
    }

    val thinBorderPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        color = Color.DKGRAY
    }

    val gridPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        color = Color.LTGRAY
        pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
    }

    val textPaint = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    val boldTextPaint = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    val redTextPaint = Paint().apply {
        color = Color.RED
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    val headerFillPaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.rgb(240, 240, 240)
    }

    val chartLinePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.BLUE
        isAntiAlias = true
    }

    val chartPointPaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.RED
        isAntiAlias = true
    }
}