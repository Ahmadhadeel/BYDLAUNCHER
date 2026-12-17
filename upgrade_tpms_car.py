f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

start_tpms = s.find("class TpmsVisualView")
end_tpms = s.find("class RedDialView")

new_tpms = """class TpmsVisualView(context: Context) : View(context) {
    var pressures = floatArrayOf(2.5f, 2.5f, 2.5f, 2.5f)
        set(v) { field = v; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f
        val bodyW = h * 0.24f; val bodyH = h * 0.42f

        // 1. محاور العجلات والإطارات الأربعة العريضة
        val frontY = cy - bodyH * 0.56f; val rearY = cy + bodyH * 0.56f
        val axleX = bodyW * 1.18f
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.parseColor("#334155")
        canvas.drawLine(cx - axleX, frontY, cx + axleX, frontY, paint)
        canvas.drawLine(cx - axleX, rearY, cx + axleX, rearY, paint)

        val wheelW = bodyW * 0.32f; val wheelH = bodyH * 0.34f
        val positions = listOf(
            Triple(cx - axleX, frontY, 0), Triple(cx + axleX, frontY, 1),
            Triple(cx - axleX, rearY, 2),  Triple(cx + axleX, rearY, 3)
        )

        txtPaint.textSize = (h * 0.135f).coerceIn(18f, 28f)
        for ((wx, wy, idx) in positions) {
            val pVal = pressures[idx]
            val isOk = pVal >= 2.1f
            val color = if (isOk) Color.parseColor("#10B981") else Color.parseColor("#EF4444")

            paint.style = Paint.Style.FILL; paint.color = color
            canvas.drawRoundRect(RectF(wx - wheelW / 2f, wy - wheelH / 2f, wx + wheelW / 2f, wy + wheelH / 2f), 7f, 7f, paint)

            val isLeft = idx % 2 == 0
            val tx = if (isLeft) wx - bodyW * 1.15f else wx + bodyW * 1.15f
            txtPaint.color = color
            canvas.drawText(String.format(Locale.ENGLISH, "%.1f", pVal), tx, wy + txtPaint.textSize * 0.35f, txtPaint)
        }

        // 2. هيكل BYD Seal U الانسيابي من الأعلى (Top-Down Aerodynamic Silhouette)
        val carPath = Path().apply {
            moveTo(cx - bodyW * 0.65f, cy - bodyH)
            quadTo(cx, cy - bodyH * 1.15f, cx + bodyW * 0.65f, cy - bodyH) // مقدمة منحنية
            quadTo(cx + bodyW * 1.05f, cy - bodyH * 0.45f, cx + bodyW * 0.98f, cy) // رفرف أمامي
            quadTo(cx + bodyW * 1.05f, cy + bodyH * 0.55f, cx + bodyW * 0.78f, cy + bodyH * 0.96f) // رفرف خلفي
            quadTo(cx, cy + bodyH * 1.06f, cx - bodyW * 0.78f, cy + bodyH * 0.96f) // مؤخرة انسيابية
            quadTo(cx - bodyW * 1.05f, cy + bodyH * 0.55f, cx - bodyW * 0.98f, cy)
            quadTo(cx - bodyW * 1.05f, cy - bodyH * 0.45f, cx - bodyW * 0.65f, cy - bodyH)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(cx - bodyW, cy - bodyH, cx + bodyW, cy + bodyH, Color.parseColor("#334155"), Color.parseColor("#0F172A"), Shader.TileMode.CLAMP)
        canvas.drawPath(carPath, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.5f; paint.color = Color.parseColor("#EF4444")
        canvas.drawPath(carPath, paint)

        // 3. المرايا الجانبية
        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#475569")
        canvas.drawOval(RectF(cx - bodyW * 1.22f, cy - bodyH * 0.35f, cx - bodyW * 0.92f, cy - bodyH * 0.22f), paint)
        canvas.drawOval(RectF(cx + bodyW * 0.92f, cy - bodyH * 0.35f, cx + bodyW * 1.22f, cy - bodyH * 0.22f), paint)

        // 4. الزجاج الأمامي والسقف البانورامي والزجاج الخلفي
        val glassPath = Path().apply {
            moveTo(cx - bodyW * 0.58f, cy - bodyH * 0.42f)
            quadTo(cx, cy - bodyH * 0.55f, cx + bodyW * 0.58f, cy - bodyH * 0.42f)
            lineTo(cx + bodyW * 0.54f, cy + bodyH * 0.68f)
            quadTo(cx, cy + bodyH * 0.78f, cx - bodyW * 0.54f, cy + bodyH * 0.68f)
            close()
        }
        paint.color = Color.parseColor("#090D16")
        canvas.drawPath(glassPath, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f; paint.color = Color.parseColor("#38BDF8")
        canvas.drawPath(glassPath, paint)

        // 5. إضاءة LED الأمامية والخلفية
        paint.strokeWidth = 4f; paint.color = Color.WHITE
        canvas.drawLine(cx - bodyW * 0.62f, cy - bodyH * 0.96f, cx - bodyW * 0.28f, cy - bodyH * 1.02f, paint)
        canvas.drawLine(cx + bodyW * 0.28f, cy - bodyH * 1.02f, cx + bodyW * 0.62f, cy - bodyH * 0.96f, paint)

        paint.color = Color.parseColor("#FF1E1E")
        canvas.drawLine(cx - bodyW * 0.68f, cy + bodyH * 0.95f, cx + bodyW * 0.68f, cy + bodyH * 0.95f, paint)
    }
}
"""

s = s[:start_tpms] + new_tpms + "\n" + s[end_tpms:]
open(f, "w").write(s)
print("🚀 تم ترقية شكل السيارة في مخطط الإطارات إلى هيكل BYD Seal U الانسيابي بنجاح!")
