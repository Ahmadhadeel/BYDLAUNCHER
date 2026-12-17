h = open("app/src/main/assets/car3d.html").read()
sr = h.find("const neonRing = new THREE.Mesh(")
er = h.find("let carModel = null")
if sr != -1 and er != -1:
    open("app/src/main/assets/car3d.html", "w").write(h[:sr] + h[er:])

f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace('private val airModes = listOf("🧑 وجه", "🦶 وجه+أقدام", "♨️ أمامي", "🔁 داخلي")',
              'private var frontDefrost = false\n    private var rearMirrorHeat = false\n    private var airRecirc = true')

clean_helpers = """
    private fun cleanPill(label: String, active: Boolean, glowHex: String, onClick: (TextView) -> Unit): TextView {
        return TextView(this).apply {
            text = label; textSize = 10.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(4, 8, 4, 8)
            setCleanStyle(this, active, glowHex)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
            setOnClickListener { onClick(this) }
        }
    }

    private fun setCleanStyle(btn: TextView, active: Boolean, glowHex: String) {
        val c = Color.parseColor(glowHex)
        val fill = if (active) Color.argb(65, Color.red(c), Color.green(c), Color.blue(c)) else Color.parseColor("#131722")
        val stroke = if (active) c else Color.parseColor("#262E3D")
        btn.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE; cornerRadius = 16f; setColor(fill); setStroke(2, stroke)
        }
        btn.setTextColor(if (active) Color.WHITE else Color.parseColor("#94A3B8"))
    }
"""
s = s.replace("    private fun updateFanBars()", clean_helpers + "\n    private fun updateFanBars()")
s = s.replace('view.background = pillBg(if (active) "#38BDF8" else "#1E293B", if (active) "#7DD3FC" else "#334155")',
              'view.background = GradientDrawable().apply { cornerRadius = 6f; setColor(Color.parseColor(if (active) "#38BDF8" else "#1E293B")) }')
open(f, "w").write(s)
print("✅ المرحلة الأولى جاهزة!")
