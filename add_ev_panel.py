f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة متغيرات لوحة الطاقة والبطارية والرحلة
old_vars = "private lateinit var rpmDial: RedDialView"
new_vars = """private lateinit var batPercentText: TextView
    private lateinit var rangeText: TextView
    private lateinit var powerKwText: TextView
    private lateinit var tripDistText: TextView
    private lateinit var avgConsText: TextView
    private lateinit var batBarFill: View
    private var tripKm = 0.0
    private var lastLoc: Location? = null
    private var batPct = 88"""
s = s.replace(old_vars, new_vars)

# 2. استبدال عداد RPM بلوحة معلومات EV الاحترافية
old_rpm_ui = "rpmDial = RedDialView(this, true).apply { value = 0.8f; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.28f) }"
new_ev_ui = """val evPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg("#CC111827", "#EF4444")
            setPadding(16, 14, 16, 14)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f)
        }

        val evHeader = TextView(this).apply {
            text = "⚡ طاقة البطارية والرحلة"
            textSize = 14f; setTextColor(Color.parseColor("#FCA5A5")); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 10)
        }

        // صف نسبة البطارية والمدى المتبقي
        val batRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        batPercentText = TextView(this).apply {
            text = "$batPct%"; textSize = 28f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        rangeText = TextView(this).apply {
            text = "${(batPct * 5.2).toInt()} KM"; textSize = 18f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        }
        batRow.addView(batPercentText); batRow.addView(rangeText)

        // شريط البطارية البصري
        val batBarBg = FrameLayout(this).apply {
            background = pillBg("#1E293B", "#334155")
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 16).apply { setMargins(0, 6, 0, 12) }
        }
        batBarFill = View(this).apply {
            background = pillBg("#10B981", "#34D399")
            layoutParams = FrameLayout.LayoutParams((220 * (batPct / 100f)).toInt(), ViewGroup.LayoutParams.MATCH_PARENT)
        }
        batBarBg.addView(batBarFill)

        // صندوق استهلاك الطاقة اللحظي (kW)
        val powerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = pillBg("#090D16", "#334155"); setPadding(10, 10, 10, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
        }
        val pwrLbl = TextView(this).apply { text = "الاستهلاك اللحظي (POWER)"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) }
        powerKwText = TextView(this).apply { text = "0.0 kW"; textSize = 24f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }
        powerBox.addView(pwrLbl); powerBox.addView(powerKwText)

        // صندوق مسافة الرحلة ومتوسط الاستهلاك
        val tripBox = LinearLayout(this).apply {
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
        tripBox.addView(tripDistText); tripBox.addView(avgConsText); tripBox.addView(resetBtn)

        evPanel.addView(evHeader); evPanel.addView(batRow); evPanel.addView(batBarBg); evPanel.addView(powerBox); evPanel.addView(tripBox)"""

s = s.replace(old_rpm_ui, new_ev_ui)
s = s.replace("cockpit.addView(speedDial); cockpit.addView(centerBox); cockpit.addView(rpmDial)", "cockpit.addView(speedDial); cockpit.addView(centerBox); cockpit.addView(evPanel)")
s = s.replace("val centerBox = RelativeLayout(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.44f) }", "val centerBox = RelativeLayout(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.42f) }")

# 3. تحديث بيانات الطاقة ومسافة الرحلة الحية مع حركة السيارة
old_loc = "rpmDial.value = if (currentSpeed == 0) 0.8f else (1.2f + (currentSpeed % 45) * 0.12f).coerceAtMost(7.5f)"
new_loc = """if (lastLoc != null && currentSpeed > 2) {
            tripKm += (lastLoc!!.distanceTo(loc) / 1000.0)
            tripDistText.text = String.format(Locale.ENGLISH, "المسافة: %.1f KM", tripKm)
        }
        lastLoc = loc
        val kw = if (currentSpeed == 0) 0.4 else (currentSpeed * 0.28)
        powerKwText.text = String.format(Locale.ENGLISH, "%.1f kW", kw)
        powerKwText.setTextColor(Color.parseColor(if (kw > 25.0) "#EF4444" else "#38BDF8"))"""
s = s.replace(old_loc, new_loc)

open(f, "w").write(s)
print("🚀 تم استبدال عداد RPM بلوحة الطاقة والبطارية والرحلة بنجاح!")
