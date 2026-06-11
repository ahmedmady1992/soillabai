package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportFooterRenderer {

    private val paintTextFooter = Paint().apply {
        color = Color.GRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        textAlign = Paint.Align.LEFT
    }
    
    private val paintTextPageNum = Paint().apply {
        color = Color.GRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.RIGHT
    }

    fun drawFooter(context: Context, canvas: Canvas, pageHeight: Float, pageWidth: Float) {
        val margin = 40f
        val bottomY = pageHeight - margin + 20f

        // Draw date
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val currentDate = sdf.format(Date())
        canvas.drawText(context.getString(R.string.rep_footer_generated_on, currentDate), margin, bottomY, paintTextFooter)

        // Draw page number
        // This is a simplified version. A real implementation would need the page number.
        // canvas.drawText("Page X of Y", pageWidth - margin, bottomY, paintTextPageNum)
    }
}
