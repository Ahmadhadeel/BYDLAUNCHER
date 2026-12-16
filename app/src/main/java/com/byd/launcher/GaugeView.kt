package com.byd.launcher

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.min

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
        val outerR = size * 0.42f
        val innerR = size * 0.31f

        bgArcPaint.strokeWidth = size * 0.055f
        speedArcPaint.strokeWidth = size * 0.055f
        val outerRect = RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
        canvas.drawArc(outerRect, 135f, 270f, false, bgArcPaint)
        canvas.drawArc(outerRect, 135f, (speed / 240f) * 270f, false, speedArcPaint)

        bgArcPaint.strokeWidth = size * 0.038f
        rpmArcPaint.strokeWidth = size * 0.038f
        rpmArcPaint.color = if (rpm > 6f) Color.parseColor("#EF4444") else Color.parseColor("#F59E0B")
        val innerRect = RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
        canvas.drawArc(innerRect, 135f, 270f, false, bgArcPaint)
        canvas.drawArc(innerRect, 135f, (rpm / 8f) * 270f, false, rpmArcPaint)

        speedTextPaint.textSize = size * 0.24f
        canvas.drawText(speed.toString(), cx, cy + size * 0.05f, speedTextPaint)

        labelPaint.textSize = size * 0.065f
        labelPaint.color = Color.parseColor("#22D3EE")
        canvas.drawText("KM/H", cx, cy + size * 0.16f, labelPaint)

        labelPaint.textSize = size * 0.058f
        labelPaint.color = Color.parseColor("#F59E0B")
        canvas.drawText(String.format("%.1f RPM", rpm), cx, cy + size * 0.28f, labelPaint)
    }
}
