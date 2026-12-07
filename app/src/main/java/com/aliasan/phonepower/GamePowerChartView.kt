package com.aliasan.phonepower

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

data class PowerMetric(val name: String, val score: Int?)

class GamePowerChartView(
    context: Context,
    private val score: Int?
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE5EAF1.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val percentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF172943.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif", android.graphics.Typeface.BOLD
        )
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF718096.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif", android.graphics.Typeface.NORMAL
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f - dp(2f)
        val radius = (minOf(width.toFloat(), height.toFloat()) * 0.34f)
            .coerceAtLeast(dp(28f))
        val stroke = dp(13f)

        trackPaint.strokeWidth = stroke
        progressPaint.strokeWidth = stroke
        val bounds = RectF(
            cx - radius, cy - radius,
            cx + radius, cy + radius
        )
        canvas.drawArc(bounds, -90f, 360f, false, trackPaint)

        if (score != null) {
            val value = score.coerceIn(0, 100)
            progressPaint.color = when {
                value >= 70 -> 0xFF25C878.toInt()
                value >= 40 -> 0xFFF0A43A.toInt()
                else -> 0xFFE05B58.toInt()
            }
            canvas.drawArc(bounds, -90f, 360f * value / 100f, false, progressPaint)
            percentPaint.textSize = dp(25f)
            canvas.drawText("${toPersianDigits(value.toString())}٪", cx, cy + dp(8f), percentPaint)
            captionPaint.textSize = dp(10f)
            canvas.drawText("امتیاز سازگاری", cx, cy + dp(27f), captionPaint)
        } else {
            percentPaint.textSize = dp(25f)
            canvas.drawText("—", cx, cy + dp(8f), percentPaint)
            captionPaint.textSize = dp(10f)
            canvas.drawText("داده کافی نیست", cx, cy + dp(27f), captionPaint)
        }
    }

    private fun toPersianDigits(value: String): String {
        val digits = charArrayOf('۰','۱','۲','۳','۴','۵','۶','۷','۸','۹')
        return value.map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }
}
