f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

charts_classes = """
class EnergySparklineView(context: Context) : View(context) {
    private val history = ArrayDeque<Float>().apply { repeat(28) { add(0.4f) } }
    private val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.parseColor("#38BDF8"); strokeCap = Paint.Cap.ROUND }
    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.argb(45, 56, 189, 248) }

    fun pushKw(kw: Float) {
        if (history.size >= 28) history.removeFirst()
        history.addLast(kw.coerceIn(0f, 45f))
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0 || h <= 0) return
        val path = Path(); val fillPath = Path()
        val stepX = w / (history.size - 1)
        history.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = h - ((v / 45f) * (h * 0.82f)) - 4f
            if (idx == 0) { path.moveTo(x, y); fillPath.moveTo(x, h); fillPath.lineTo(x, y) }
            else { path.lineTo(x, y); fillPath.lineTo(x, y) }
        }
        fillPath.lineTo(w, h); fillPath.close()
        canvas.drawPath(fillPath, fillP)
        canvas.drawPath(path, lineP)
    }
}

class GForceMeterView(context: Context) : View(context) {
    var gx = 0f; var gy = 0f
    private val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.parseColor("#475569") }
    private val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#EF4444") }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = Math.min(width, height).toFloat(); if (s <= 0) return
        val cx = width / 2f; val cy = height / 2f; val r = s * 0.42f
        canvas.drawCircle(cx, cy, r, ringP)
        canvas.drawCircle(cx, cy, r * 0.5f, ringP)
        canvas.drawLine(cx - r, cy, cx + r, cy, ringP)
        canvas.drawLine(cx, cy - r, cx, cy + r, ringP)
        val dx = (gx.coerceIn(-1f, 1f)) * (r * 0.8f)
        val dy = (gy.coerceIn(-1f, 1f)) * (r * 0.8f)
        canvas.drawCircle(cx + dx, cy + dy, 7f, dotP)
    }
}
"""

s = s.replace("class MainActivity : Activity()", charts_classes + "\nclass MainActivity : Activity()")
open(f, "w").write(s)
print("✅ المرحلة الأولى (كلاسات الرسم البياني للطاقة ورادار G-Force) جاهزة!")
