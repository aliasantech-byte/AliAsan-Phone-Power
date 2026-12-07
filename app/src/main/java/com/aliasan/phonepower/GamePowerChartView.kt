package com.aliasan.phonepower

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

data class PowerMetric(val label: String, val score: Int?)

class GamePowerChartView(
    context: Context,
    private val metrics: List<PowerMetric>
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF243550.toInt()
        textSize = dp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE4EAF2.toInt()
    }
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD8E0EA.toInt()
        strokeWidth = dp(1f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (metrics.isEmpty()) return

        val count = metrics.size
        val slot = width.toFloat() / count
        val barWidth = dp(15f)
        val top = dp(24f)
        val chartHeight = dp(70f)
        val labelY = height - dp(8f)

        canvas.drawLine(dp(8f), top + chartHeight, width - dp(8f),
            top + chartHeight, guidePaint)

        metrics.forEachIndexed { index, metric ->
            val centerX = slot * (index + 0.5f)
            val rect = RectF(
                centerX - barWidth / 2f, top,
                centerX + barWidth / 2f, top + chartHeight
            )
            canvas.drawRoundRect(rect, dp(7f), dp(7f), trackPaint)

            val score = metric.score
            if (score == null) {
                textPaint.color = 0xFF8995A7.toInt()
                canvas.drawText("—", centerX, top + chartHeight / 2f + dp(4f), textPaint)
            } else {
                barPaint.color = when {
                    score >= 80 -> 0xFF25C878.toInt()
                    score >= 50 -> 0xFFF0A43A.toInt()
                    else -> 0xFFE05B58.toInt()
                }
                val filledHeight = chartHeight * score.coerceIn(0, 100) / 100f
                val filled = RectF(
                    rect.left, rect.bottom - filledHeight,
                    rect.right, rect.bottom
                )
                canvas.drawRoundRect(filled, dp(7f), dp(7f), barPaint)
                textPaint.color = 0xFF243550.toInt()
                textPaint.textSize = dp(10f)
                canvas.drawText(score.toString(), centerX, top - dp(7f), textPaint)
            }

            textPaint.color = 0xFF43536B.toInt()
            textPaint.textSize = dp(9f)
            canvas.drawText(metric.label, centerX, labelY, textPaint)
        }
    }
}
