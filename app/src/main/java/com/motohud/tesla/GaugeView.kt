package com.motohud.tesla

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class GaugeView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var maxValue = 160f
    var currentValue = 0f
        set(value) {
            field = value.coerceIn(0f, maxValue)
            invalidate()
        }
    var unitLabel = "km/h"
    var redZoneStart = 130f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A1F2B")
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2E3748")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2.5f
    }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF3D00")
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#90A4AE")
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(cx, cy) - 4f

        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)

        val startAngle = 135f
        val sweepAngle = 270f
        val steps = 10

        for (i in 0..steps) {
            val fraction = i.toFloat() / steps
            val valueAtTick = fraction * maxValue
            val angleDeg = startAngle + fraction * sweepAngle
            val angleRad = Math.toRadians(angleDeg.toDouble())

            tickPaint.color = if (valueAtTick >= redZoneStart) Color.parseColor("#FF1744") else Color.parseColor("#00E5FF")
            val innerR = radius * 0.74f
            val outerR = radius * 0.90f

            canvas.drawLine(
                cx + (innerR * cos(angleRad)).toFloat(),
                cy + (innerR * sin(angleRad)).toFloat(),
                cx + (outerR * cos(angleRad)).toFloat(),
                cy + (outerR * sin(angleRad)).toFloat(),
                tickPaint
            )
        }

        // Ponteiro
        val needleFraction = currentValue / maxValue
        val needleAngleRad = Math.toRadians((startAngle + needleFraction * sweepAngle).toDouble())
        val needleLen = radius * 0.72f
        canvas.drawLine(
            cx, cy,
            cx + (needleLen * cos(needleAngleRad)).toFloat(),
            cy + (needleLen * sin(needleAngleRad)).toFloat(),
            needlePaint
        )
        canvas.drawCircle(cx, cy, 6f, needlePaint)

        // Valor digital central inferior
        textPaint.textSize = radius * 0.34f
        subPaint.textSize = radius * 0.18f
        val displayVal = if (unitLabel == "RPM") String.format("%.1f", currentValue / 1000f) else currentValue.toInt().toString()
        canvas.drawText(displayVal, cx, cy + radius * 0.56f, textPaint)
        canvas.drawText(unitLabel, cx, cy + radius * 0.78f, subPaint)
    }
}
