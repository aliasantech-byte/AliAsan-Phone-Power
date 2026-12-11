package com.aliasan.phonepower

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View

data class PowerMetric(val name: String, val score: Int?)

class GamePowerChartView(
    context: Context,
    private val metrics: List<PowerMetric>
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val persianFont = Typeface.createFromAsset(context.assets, "Vazirmatn-Regular.ttf")
    private val average = if (metrics.size == 4 && metrics.all { it.score != null }) {
        metrics.mapNotNull { it.score }.average().toInt()
    } else null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE2E9F2.toInt()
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
        typeface = Typeface.create(persianFont, Typeface.BOLD)
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF718096.toInt()
        textAlign = Paint.Align.CENTER
        typeface = persianFont
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF34445C.toInt()
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(persianFont, Typeface.BOLD)
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF34445C.toInt()
        textAlign = Paint.Align.LEFT
        typeface = Typeface.create(persianFont, Typeface.BOLD)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = dp(45f)
        val radius = dp(32f)
        val stroke = dp(9f)

        trackPaint.strokeWidth = stroke
        progressPaint.strokeWidth = stroke
        val bounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(bounds, -90f, 360f, false, trackPaint)

        percentPaint.textSize = dp(21f)
        captionPaint.textSize = dp(9f)
        if (average != null) {
            val value = average.coerceIn(0, 100)
            progressPaint.color = scoreColor(value)
            canvas.drawArc(bounds, -90f, 360f * value / 100f, false, progressPaint)
            canvas.drawText("${toPersianDigits(value.toString())}٪", cx, cy + dp(7f), percentPaint)
            canvas.drawText("میانگین شاخص", cx, cy + dp(22f), captionPaint)
        } else {
            canvas.drawText("—", cx, cy + dp(7f), percentPaint)
            canvas.drawText("داده ناکافی", cx, cy + dp(22f), captionPaint)
        }

        val barTop = dp(94f)
        val rowGap = dp(29f)
        val barLeft = dp(58f)
        val barRight = width - dp(86f)
        val barHeight = dp(7f)

        labelPaint.textSize = dp(10f)
        valuePaint.textSize = dp(9f)
        trackPaint.style = Paint.Style.FILL
        progressPaint.style = Paint.Style.FILL

        metrics.take(4).forEachIndexed { index, metric ->
            val y = barTop + index * rowGap
            canvas.drawText(metric.name, width - dp(10f), y + dp(4f), labelPaint)

            val track = RectF(barLeft, y - barHeight / 2f, barRight, y + barHeight / 2f)
            canvas.drawRoundRect(track, barHeight, barHeight, trackPaint)

            val score = metric.score
            if (score != null && barRight > barLeft) {
                val value = score.coerceIn(0, 100)
                val progressRight = barLeft + (barRight - barLeft) * value / 100f
                val progress = RectF(barLeft, y - barHeight / 2f, progressRight, y + barHeight / 2f)
                progressPaint.color = scoreColor(value)
                if (progress.width() > 0f) {
                    canvas.drawRoundRect(progress, barHeight, barHeight, progressPaint)
                }
                canvas.drawText("${toPersianDigits(value.toString())}٪", dp(10f), y + dp(4f), valuePaint)
            } else {
                canvas.drawText("—", dp(10f), y + dp(4f), valuePaint)
            }
        }

        captionPaint.textSize = dp(8f)
        canvas.drawText(
            "CPU بر پایه تعداد هسته‌ها • گرافیک بر پایه OpenGL",
            width / 2f,
            height - dp(5f),
            captionPaint
        )
    }

    private fun scoreColor(value: Int): Int = when {
        value >= 75 -> 0xFF25A96B.toInt()
        value >= 45 -> 0xFFE6A13A.toInt()
        else -> 0xFFE05B58.toInt()
    }

    private fun toPersianDigits(value: String): String {
        val digits = charArrayOf('۰','۱','۲','۳','۴','۵','۶','۷','۸','۹')
        return value.map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }
}
