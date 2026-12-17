f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة كلاس رسم مخطط الإطارات الأربعة الاحترافي (TpmsVisualView)
tpms_class = """
class TpmsVisualView(context: Context) : View(context) {
    var pressures = floatArrayOf(2.5f, 2.5f, 2.5f, 2.5f) // FL, FR, RL, RR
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

        // رسم المحاور وهيكل السيارة من الأعلى (Top-down Chassis)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.parseColor("#475569")
        val frontY = cy - h * 0.24f; val rearY = cy + h * 0.24f
        val axleW = w * 0.22f
        canvas.drawLine(cx - axleW, frontY, cx + axleW, frontY, paint)
        canvas.drawLine(cx - axleW, rearY, cx + axleW, rearY, paint)
        canvas.drawLine(cx, frontY, cx, rearY, paint)

        // هيكل السيارة الوسطي الشفاف
        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#1E293B")
        val carBody = RectF(cx - w * 0.13f, cy - h * 0.36f, cx + w * 0.13f, cy + h * 0.36f)
        canvas.drawRoundRect(carBody, 18f, 18f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.5f; paint.color = Color.parseColor("#EF4444")
        canvas.drawRoundRect(carBody, 18f, 18f, paint)

        // رسم الإطارات الأربعة وقراءاتها
        val wheelW = w * 0.065f; val wheelH = h * 0.22f
        val positions = listOf(
            Triple(cx - axleW, frontY, 0), // FL
            Triple(cx + axleW, frontY, 1), // FR
            Triple(cx - axleW, rearY, 2),  // RL
            Triple(cx + axleW, rearY, 3)   // RR
        )

        txtPaint.textSize = (h * 0.13f).coerceIn(18f, 28f)
        for ((wx, wy, idx) in positions) {
            val pVal = pressures[idx]
            val isOk = pVal >= 2.1f
            val color = if (isOk) Color.parseColor("#10B981") else Color.parseColor("#EF4444")

            // إطار العجلة
            paint.style = Paint.Style.FILL; paint.color = color
            canvas.drawRoundRect(RectF(wx - wheelW / 2f, wy - wheelH / 2f, wx + wheelW / 2f, wy + wheelH / 2f), 6f, 6f, paint)

            // قراءة الضغط بجانب كل إطار
            val isLeft = idx % 2 == 0
            val tx = if (isLeft) wx - w * 0.19f else wx + w * 0.19f
            txtPaint.color = color
            canvas.drawText(String.format(Locale.ENGLISH, "%.1f", pVal), tx, wy + txtPaint.textSize * 0.35f, txtPaint)
        }
    }
}
"""

s = s.replace("class RedDialView", tpms_class + "\nclass RedDialView")

# 2. تنظيف الشريط العلوي ليصبح مخصصاً لـ PM2.5 فقط بدون تكرار الإطارات
s = s.replace('text = "🍃 PM2.5: 12 (ممتاز)  •  🛞 الإطارات: 2.5 BAR"', 'text = "🍃 PM2.5: 12 (ممتاز)"')

# 3. دمج مخطط الإطارات البصري داخل صندوق معلومات الرحلة
old_trip_box = """        val tripBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = pillBg("#090D16", "#334155"); setPadding(10, 10, 10, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        tripDistText = TextView(this).apply { text = "المسافة: 0.0 KM"; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(0, 0, 0, 4) }
        avgConsText = TextView(this).apply { text = "المعدل: 14.2 kWh/100km"; textSize = 13f; setTextColor(Color.parseColor("#F59E0B")) }
        val resetBtn = TextView(this).apply {
            text = "↺ تصفير الرحلة"; textSize = 12f; setTextColor(Color.parseColor("#FCA5A5"))
            background = pillBg("#1C1917", "#7F1D1D"); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) }
            setOnClickListener { tripKm = 0.0; tripDistText.text = "المسافة: 0.0 KM"; triggerAction("تم تصفير بيانات الرحلة") }
        }
        tripBox.addView(tripDistText); tripBox.addView(avgConsText); tripBox.addView(resetBtn)"""

new_trip_box = """        val tripBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = pillBg("#090D16", "#334155"); setPadding(8, 8, 8, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val tripHeaderRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        tripDistText = TextView(this).apply {
            text = "الرحلة: 0.0 KM"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val resetBtn = TextView(this).apply {
            text = "↺ تصفير"; textSize = 11f; setTextColor(Color.parseColor("#FCA5A5"))
            background = pillBg("#1C1917", "#7F1D1D"); setPadding(10, 4, 10, 4)
            setOnClickListener { tripKm = 0.0; tripDistText.text = "الرحلة: 0.0 KM"; triggerAction("تم تصفير بيانات الرحلة") }
        }
        tripHeaderRow.addView(tripDistText); tripHeaderRow.addView(resetBtn)

        avgConsText = TextView(this).apply {
            text = "المعدل: 14.2 kWh  •  ضغط الإطارات (BAR)"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER; setPadding(0, 2, 0, 2)
        }
        val tpmsView = TpmsVisualView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        tripBox.addView(tripHeaderRow); tripBox.addView(avgConsText); tripBox.addView(tpmsView)"""

s = s.replace(old_trip_box, new_trip_box)
open(f, "w").write(s)
print("🚀 تم إضافة مخطط ضغط الإطارات البصري داخل لوحة معلومات الرحلة بنجاح!")
