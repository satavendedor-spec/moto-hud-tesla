package com.motohud.tesla

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class ShiftLightView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var rpmRatio = 0f // 0.0 a 1.0
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ledCount = 10

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val gap = 4f
        val ledWidth = (width - gap * (ledCount - 1)) / ledCount
        val activeLeds = (rpmRatio * ledCount).toInt()
        val blinkOff = rpmRatio > 0.88f && (System.currentTimeMillis() / 120) % 2 == 0L

        for (i in 0 until ledCount) {
            val left = i * (ledWidth + gap)
            val isOn = i < activeLeds && !blinkOff

            paint.color = when {
                !isOn -> Color.parseColor("#252B38")
                i < 5 -> Color.parseColor("#00E676") // Verde Neon
                i < 8 -> Color.parseColor("#FFEA00") // Amarelo Neon
                else -> Color.parseColor("#FF1744")  // Vermelho Neon (Trocar marcha)
            }
            canvas.drawRoundRect(left, 0f, left + ledWidth, height.toFloat(), 4f, 4f, paint)
        }
        if (rpmRatio > 0.88f) postInvalidateDelayed(120)
    }
}
