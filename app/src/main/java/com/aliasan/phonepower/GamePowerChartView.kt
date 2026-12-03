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
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF263445.toInt()
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE5EAF0.toInt()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (metrics.isEmpty()) return

        val count = metrics.size
        val slot = width.toFloat() / count
        val barWidth = 13f * density
        val top = 12f * density
        val chartHeight = 82f * density
        val labelY = height - 8f * density

        metrics.forEachIndexed { index, metric ->
            val centerX = slot * (index + 0.5f)
            val rect = RectF(
                centerX - barWidth / 2f,
                top,
                centerX + barWidth / 2f,
                top + chartHeight
            )
            canvas.drawRoundRect(rect, 5f * density, 5f * density, trackPaint)

            val score = metric.score
            if (score == null) {
                textPaint.color = 0xFF778397.toInt()
                canvas.drawText("—", centerX, top + chartHeight / 2f, textPaint)
            } else {
                barPaint.color = when {
                    score >= 80 -> 0xFF20A66A.toInt()
                    score >= 50 -> 0xFFF0A43A.toInt()
                    else -> 0xFFD9534F.toInt()
                }
                val filledHeight = chartHeight * score.coerceIn(0, 100) / 100f
                val filled = RectF(
                    rect.left,
                    rect.bottom - filledHeight,
                    rect.right,
                    rect.bottom
                )
                canvas.drawRoundRect(filled, 5f * density, 5f * density, barPaint)
                textPaint.color = 0xFF263445.toInt()
                canvas.drawText(score.toString(), centerX, top - 1f * density, textPaint)
            }

            textPaint.color = 0xFF263445.toInt()
            textPaint.textSize = 9f * density
            canvas.drawText(metric.label, centerX, labelY, textPaint)
            textPaint.textSize = 10f * density
        }
    }
}
