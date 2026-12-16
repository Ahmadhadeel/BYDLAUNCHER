package com.byd.launcher

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class GaugeView(context: Context) : View(context) {
    var speed: Int = 0
        set(value) { field = value.coerceIn(0, 240); invalidate() }
    var rpm: Float = 0.8f
        set(value) { field = value.coerceIn(0f, 8f); invalidate() }

    private val bgArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#1E293B")
    }
    private val speedArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#22D3EE")
    }
    private val rpmArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#F59E0B")
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B"); strokeCap = Paint.Cap.ROUND
    }
    private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1"); textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }
    private val speedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8"); textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        val size = min(w, h)
        if (size <= 0) return

        val cx = w / 2f; val cy = h / 2f + size * 0.04f
        val outerR = size * 0.37f
        val innerR = size * 0.27f

        bgArcPaint.strokeWidth = size * 0.048f
        speedArcPaint.strokeWidth = size * 0.048f
        val outerRect = RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
        canvas.drawArc(outerRect, 135f, 270f, false, bgArcPaint)
        canvas.drawArc(outerRect, 135f, (speed / 240f) * 270f, false, speedArcPaint)

        bgArcPaint.strokeWidth = size * 0.032f
        rpmArcPaint.strokeWidth = size * 0.032f
        rpmArcPaint.color = if (rpm > 6f) Color.parseColor("#EF4444") else Color.parseColor("#F59E0B")
        val innerRect = RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
        canvas.drawArc(innerRect, 135f, 270f, false, bgArcPaint)
        canvas.drawArc(innerRect, 135f, (rpm / 8f) * 270f, false, rpmArcPaint)

        numPaint.textSize = size * 0.042f
        for (i in 0..24) {
            val angleDeg = 135.0 + (i / 24.0) * 270.0
            val rad = Math.toRadians(angleDeg)
            val isMajor = i % 4 == 0
            val startR = outerR + size * 0.035f
            val endR = outerR + size * (if (isMajor) 0.062f else 0.048f)
            tickPaint.strokeWidth = size * (if (isMajor) 0.008f else 0.004f)
            tickPaint.color = if (i * 10 <= speed && speed > 0) Color.parseColor("#22D3EE") else Color.parseColor("#475569")

            canvas.drawLine(
                (cx + startR * cos(rad)).toFloat(), (cy + startR * sin(rad)).toFloat(),
                (cx + endR * cos(rad)).toFloat(), (cy + endR * sin(rad)).toFloat(), tickPaint
            )

            if (isMajor) {
                val textR = outerR + size * 0.105f
                val tx = (cx + textR * cos(rad)).toFloat()
                val ty = (cy + textR * sin(rad)).toFloat() + numPaint.textSize * 0.35f
                canvas.drawText((i * 10).toString(), tx, ty, numPaint)
            }
        }

        speedTextPaint.textSize = size * 0.21f
        canvas.drawText(speed.toString(), cx, cy + size * 0.045f, speedTextPaint)

        labelPaint.textSize = size * 0.055f
        labelPaint.color = Color.parseColor("#22D3EE")
        canvas.drawText("KM/H", cx, cy + size * 0.14f, labelPaint)

        labelPaint.textSize = size * 0.05f
        labelPaint.color = Color.parseColor("#F59E0B")
        canvas.drawText(String.format("%.1f RPM", rpm), cx, cy + size * 0.24f, labelPaint)
    }
}
