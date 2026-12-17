f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة متغيرات حالة التكييف والمقاعد والمقود
old_vars = "private lateinit var cabinTempText: TextView"
new_vars = """private lateinit var cabinTempText: TextView
    private var acPower = true
    private var acAuto = true
    private var fanLevel = 3
    private var airModeIdx = 0
    private val airModes = listOf("🧑 وجه", "🦶 وجه+أقدام", "♨️ أمامي", "🔁 داخلي")
    private var driverSeatState = 0 // 0=Off, 1=Cool, 2=Heat
    private var passSeatState = 0
    private var steeringHeat = false"""
s = s.replace(old_vars, new_vars)

# 2. تقسيم العمود الأيسر ليضم عداد السرعة في الأعلى ووحدة التكييف الكاملة في الأسفل
old_left = "speedDial = RedDialView(this, false).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.28f) }"
new_left = """val leftColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f)
        }
        speedDial = RedDialView(this, false).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.50f)
        }

        // صندوق وحدة التكييف والمقاعد والستيرنج
        val hvacBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg("#CC111827", "#EF4444")
            setPadding(10, 8, 10, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.50f).apply { setMargins(0, 6, 0, 0) }
        }

        // الصف 1: تشغيل A/C + AUTO + الحرارة
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val acBtn = hvacPill("A/C", true) { b -> acPower = !acPower; stylePill(b, acPower, "#0284C7"); triggerAction(if (acPower) "تشغيل التكييف" else "إطفاء التكييف") }
        val autoBtn = hvacPill("AUTO", true) { b -> acAuto = !acAuto; stylePill(b, acAuto, "#10B981"); triggerAction(if (acAuto) "وضع التكييف التلقائي" else "وضع التكييف اليدوي") }
        val mBtn = hvacPill("-", false) { _ -> cabinTemp = (cabinTemp - 1).coerceAtLeast(16); updateClimateUI() }
        cabinTempText = TextView(this).apply {
            text = "${cabinTemp}°"; textSize = 16f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(6, 0, 6, 0)
        }
        val pBtn = hvacPill("+", false) { _ -> cabinTemp = (cabinTemp + 1).coerceAtMost(30); updateClimateUI() }
        row1.addView(acBtn); row1.addView(autoBtn); row1.addView(mBtn); row1.addView(cabinTempText); row1.addView(pBtn)

        // الصف 2: وضعيات الهواء + سرعة المروحة
        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 6) }
        }
        val modeBtn = hvacPill(airModes[0], true) { b ->
            airModeIdx = (airModeIdx + 1) % airModes.size
            b.text = airModes[airModeIdx]
            triggerAction("تغيير وضعية الهواء إلى ${airModes[airModeIdx]}")
        }
        val fanText = TextView(this).apply {
            text = "🌀 $fanLevel"; textSize = 13f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(6, 0, 6, 0)
        }
        val fanDown = hvacPill("🌀-", false) { _ -> fanLevel = (fanLevel - 1).coerceAtLeast(1); fanText.text = "🌀 $fanLevel"; triggerAction("سرعة المروحة $fanLevel") }
        val fanUp = hvacPill("🌀+", false) { _ -> fanLevel = (fanLevel + 1).coerceAtMost(7); fanText.text = "🌀 $fanLevel"; triggerAction("سرعة المروحة $fanLevel") }
        row2.addView(modeBtn); row2.addView(fanDown); row2.addView(fanText); row2.addView(fanUp)

        // الصف 3: تبريد/تدفئة المقاعد + تدفئة الستيرنج
        val row3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val drvSeatBtn = hvacPill("💺سائق", false) { b ->
            driverSeatState = (driverSeatState + 1) % 3
            val (lbl, col, act) = when (driverSeatState) {
                1 -> Triple("❄️سائق", "#0284C7", "تشغيل تبريد مقعد السائق")
                2 -> Triple("🔥سائق", "#DC2626", "تشغيل تدفئة مقعد السائق")
                else -> Triple("💺سائق", "#1E293B", "إيقاف مقعد السائق")
            }
            b.text = lbl; stylePill(b, driverSeatState != 0, col); triggerAction(act)
        }
        val pasSeatBtn = hvacPill("💺راكب", false) { b ->
            passSeatState = (passSeatState + 1) % 3
            val (lbl, col, act) = when (passSeatState) {
                1 -> Triple("❄️راكب", "#0284C7", "تشغيل تبريد مقعد الراكب")
                2 -> Triple("🔥راكب", "#DC2626", "تشغيل تدفئة مقعد الراكب")
                else -> Triple("💺راكب", "#1E293B", "إيقاف مقعد الراكب")
            }
            b.text = lbl; stylePill(b, passSeatState != 0, col); triggerAction(act)
        }
        val steerBtn = hvacPill("🎡ستيرنج", false) { b ->
            steeringHeat = !steeringHeat
            b.text = if (steeringHeat) "🔥ستيرنج" else "🎡ستيرنج"
            stylePill(b, steeringHeat, "#DC2626")
            triggerAction(if (steeringHeat) "تشغيل تدفئة المقود" else "إيقاف تدفئة المقود")
        }
        row3.addView(drvSeatBtn); row3.addView(pasSeatBtn); row3.addView(steerBtn)

        hvacBox.addView(row1); hvacBox.addView(row2); hvacBox.addView(row3)
        leftColumn.addView(speedDial); leftColumn.addView(hvacBox)"""

s = s.replace(old_left, new_left)
s = s.replace("cockpit.addView(speedDial);", "cockpit.addView(leftColumn);")
s = s.replace("val centerBox = RelativeLayout(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.42f) }", "val centerBox = RelativeLayout(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.40f) }")

# 3. إزالة صف الحرارة المكرر من اللوحة اليمنى ليتسع مخطط الإطارات والبطارية بشكل أجمل
old_right_clim = s[s.find("val climateRow = LinearLayout(this)"):s.find("evPanel.addView(evHeader)")]
s = s.replace(old_right_clim, "")
s = s.replace("; evPanel.addView(climateRow)", "")

# 4. تحديث دالة updateClimateUI وإضافة دوال الأزرار
s = s.replace('cabinTempText.text = "المقصورة: $cabinTemp°C"', 'cabinTempText.text = "${cabinTemp}°"')

helper_fns = """
    private fun hvacPill(label: String, active: Boolean, onClick: (TextView) -> Unit): TextView {
        return TextView(this).apply {
            text = label; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(6, 8, 6, 8)
            background = pillBg(if (active) "#0284C7" else "#1E293B", if (active) "#38BDF8" else "#475569")
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
            setOnClickListener { onClick(this) }
        }
    }

    private fun stylePill(btn: TextView, active: Boolean, activeColor: String) {
        btn.background = pillBg(if (active) activeColor else "#1E293B", if (active) "#F8FAFC" else "#475569")
    }
"""

s = s.replace("    private fun updateClimateUI()", helper_fns + "\n    private fun updateClimateUI()")
open(f, "w").write(s)
print("🚀 تم إضافة وحدة التكييف الكاملة وتبريد/تدفئة المقاعد وتدفئة الستيرنج تحت عداد السرعة بنجاح!")
