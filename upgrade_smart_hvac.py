f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة متغيرات المروحة البصرية ووضعيات الهواء
s = s.replace("private var airModeIdx = 0", "private var airModeIdx = 0\n    private val fanBars = mutableListOf<View>()\n    private val modeBtns = mutableListOf<TextView>()")

# 2. استبدال صندوق التكييف البسيط بتصميم Smart Climate Glass Cockpit
start_hvac = s.find("// صندوق وحدة التكييف والمقاعد والستيرنج")
end_hvac = s.find("leftColumn.addView(speedDial); leftColumn.addView(hvacBox)")

smart_hvac_ui = """// صندوق وحدة التكييف الذكية (Smart Climate Glass Cockpit)
        val hvacBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#161B26"), Color.parseColor("#0A0D14"))).apply {
                cornerRadius = 24f; setStroke(2, Color.parseColor("#334155"))
            }
            setPadding(12, 10, 12, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.52f).apply { setMargins(0, 6, 0, 0) }
        }

        // الصف 1: شريط التحكم بالحرارة الذكي المتوهج + A/C + AUTO
        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = pillBg("#090D16", "#1E293B"); setPadding(8, 6, 8, 6)
        }
        val acBtn = hvacPill("A/C", true) { b -> acPower = !acPower; stylePill(b, acPower, "#0284C7"); triggerAction(if (acPower) "تشغيل التكييف" else "إطفاء التكييف") }
        val autoBtn = hvacPill("AUTO", true) { b -> acAuto = !acAuto; stylePill(b, acAuto, "#10B981"); triggerAction(if (acAuto) "وضع التكييف التلقائي" else "وضع التكييف اليدوي") }

        val tempCluster = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.8f)
        }
        val mBtn = TextView(this).apply {
            text = "−"; textSize = 18f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; background = pillBg("#1E293B", "#38BDF8"); setPadding(14, 2, 14, 2)
            setOnClickListener { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); updateClimateUI() }
        }
        cabinTempText = TextView(this).apply {
            text = "${cabinTemp}°"; textSize = 22f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(10, 0, 10, 0)
        }
        val pBtn = TextView(this).apply {
            text = "+"; textSize = 18f; setTextColor(Color.parseColor("#EF4444")); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; background = pillBg("#1E293B", "#EF4444"); setPadding(14, 2, 14, 2)
            setOnClickListener { cabinTemp = (cabinTemp + 1).coerceAtMost(30); updateClimateUI() }
        }
        tempCluster.addView(mBtn); tempCluster.addView(cabinTempText); tempCluster.addView(pBtn)
        row1.addView(acBtn); row1.addView(tempCluster); row1.addView(autoBtn)

        // الصف 2: شريط سرعة المروحة التفاعلي (7 أعمدة ضوئية)
        val rowFan = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 6, 4, 4)
        }
        val fanDown = TextView(this).apply {
            text = "🌀−"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1E293B", "#475569"); setPadding(10, 4, 10, 4)
            setOnClickListener { fanLevel = (fanLevel - 1).coerceAtLeast(1); updateFanBars(); triggerAction("سرعة المروحة $fanLevel") }
        }
        val barsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, 18, 1f).apply { setMargins(8, 0, 8, 0) }
        }
        fanBars.clear()
        for (i in 1..7) {
            val bar = View(this).apply {
                background = pillBg(if (i <= fanLevel) "#38BDF8" else "#1E293B", "#334155")
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(2, 0, 2, 0) }
            }
            fanBars.add(bar); barsContainer.addView(bar)
        }
        val fanUp = TextView(this).apply {
            text = "🌀+"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1E293B", "#475569"); setPadding(10, 4, 10, 4)
            setOnClickListener { fanLevel = (fanLevel + 1).coerceAtMost(7); updateFanBars(); triggerAction("سرعة المروحة $fanLevel") }
        }
        rowFan.addView(fanDown); rowFan.addView(barsContainer); rowFan.addView(fanUp)

        // الصف 3: كبسولات وضعيات الهواء الأربع المضيئة
        val rowModes = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(0, 2, 0, 6)
        }
        modeBtns.clear()
        val shortModes = listOf("🧑 وجه", "🦶 أقدام", "♨️ أمامي", "🔁 داخلي")
        shortModes.forEachIndexed { idx, label ->
            val mb = TextView(this).apply {
                text = label; textSize = 10f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER; setPadding(4, 6, 4, 6)
                background = pillBg(if (idx == airModeIdx) "#0284C7" else "#141822", if (idx == airModeIdx) "#38BDF8" else "#334155")
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(2, 0, 2, 0) }
                setOnClickListener {
                    airModeIdx = idx
                    modeBtns.forEachIndexed { i, v -> stylePill(v, i == airModeIdx, "#0284C7") }
                    triggerAction("وضعية الهواء $label")
                }
            }
            modeBtns.add(mb); rowModes.addView(mb)
        }

        // الصف 4: بطاقات تبريد/تدفئة المقاعد وتدفئة المقود الذكية
        val rowSeats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val drvSeatBtn = hvacPill("💺 السائق", false) { b ->
            driverSeatState = (driverSeatState + 1) % 3
            val (lbl, col, act) = when (driverSeatState) {
                1 -> Triple("❄️ تبريد سائق", "#0284C7", "تشغيل تبريد مقعد السائق")
                2 -> Triple("🔥 تدفئة سائق", "#DC2626", "تشغيل تدفئة مقعد السائق")
                else -> Triple("💺 السائق", "#141822", "إيقاف مقعد السائق")
            }
            b.text = lbl; stylePill(b, driverSeatState != 0, col); triggerAction(act)
        }
        val steerBtn = hvacPill("🎡 المقود", false) { b ->
            steeringHeat = !steeringHeat
            b.text = if (steeringHeat) "🔥 المقود" else "🎡 المقود"
            stylePill(b, steeringHeat, "#DC2626")
            triggerAction(if (steeringHeat) "تشغيل تدفئة المقود" else "إيقاف تدفئة المقود")
        }
        val pasSeatBtn = hvacPill("💺 الراكب", false) { b ->
            passSeatState = (passSeatState + 1) % 3
            val (lbl, col, act) = when (passSeatState) {
                1 -> Triple("❄️ تبريد راكب", "#0284C7", "تشغيل تبريد مقعد الراكب")
                2 -> Triple("🔥 تدفئة راكب", "#DC2626", "تشغيل تدفئة مقعد الراكب")
                else -> Triple("💺 الراكب", "#141822", "إيقاف مقعد الراكب")
            }
            b.text = lbl; stylePill(b, passSeatState != 0, col); triggerAction(act)
        }
        rowSeats.addView(drvSeatBtn); rowSeats.addView(steerBtn); rowSeats.addView(pasSeatBtn)

        hvacBox.addView(row1); hvacBox.addView(rowFan); hvacBox.addView(rowModes); hvacBox.addView(rowSeats)
        """

s = s[:start_hvac] + smart_hvac_ui + s[end_hvac:]

# 3. تحديث لون درجة الحرارة تلقائياً حسب البرودة/السخونة وتحديث أعمدة المروحة
old_clim_fn = """    private fun updateClimateUI() {
        cabinTempText.text = "${cabinTemp}°"
        weatherText.text = "  •  🌍 خارجي: $outsideTempStr  |  🏠 داخلي: $cabinTemp°C"
        triggerAction("ضبط حرارة المقصورة على $cabinTemp درجة")
    }"""

new_clim_fn = """    private fun updateFanBars() {
        fanBars.forEachIndexed { idx, view ->
            val active = (idx + 1) <= fanLevel
            view.background = pillBg(if (active) "#38BDF8" else "#1E293B", if (active) "#7DD3FC" else "#334155")
        }
    }

    private fun updateClimateUI() {
        cabinTempText.text = "${cabinTemp}°"
        val tempColor = when {
            cabinTemp <= 21 -> "#38BDF8"
            cabinTemp >= 25 -> "#EF4444"
            else -> "#10B981"
        }
        cabinTempText.setTextColor(Color.parseColor(tempColor))
        weatherText.text = "  •  🌍 خارجي: $outsideTempStr  |  🏠 داخلي: $cabinTemp°C"
        triggerAction("ضبط حرارة المقصورة على $cabinTemp درجة")
    }"""

s = s.replace(old_clim_fn, new_clim_fn)
open(f, "w").write(s)
print("🚀 تم ترقية وحدة التكييف إلى التصميم الذكي المتوهج بنجاح!")
