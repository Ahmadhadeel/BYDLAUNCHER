f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

sh = s.find("// صندوق وحدة التكييف الذكية")
if sh == -1: sh = s.find("// صندوق وحدة التكييف والمقاعد والستيرنج")
eh = s.find("leftColumn.addView(speedDial); leftColumn.addView(hvacBox)")

ui = """// صندوق وحدة التكييف الفاخرة
        val hvacBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#11141D"), Color.parseColor("#080A0F"))).apply {
                cornerRadius = 26f; setStroke(1, Color.parseColor("#2A3241"))
            }
            setPadding(12, 10, 12, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.52f).apply { setMargins(0, 6, 0, 0) }
        }

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(2, 2, 2, 6) }
        val acBtn = cleanPill("A/C", true, "#0284C7") { b -> acPower = !acPower; setCleanStyle(b, acPower, "#0284C7"); triggerAction(if (acPower) "تشغيل التكييف" else "إطفاء التكييف") }
        val autoBtn = cleanPill("AUTO", true, "#10B981") { b -> acAuto = !acAuto; setCleanStyle(b, acAuto, "#10B981"); triggerAction(if (acAuto) "وضع التكييف التلقائي" else "وضع التكييف اليدوي") }

        val tempPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = 20f; setColor(Color.parseColor("#05070B")); setStroke(1, Color.parseColor("#1E293B")) }
            setPadding(6, 2, 6, 2)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.9f).apply { setMargins(6, 0, 6, 0) }
        }
        val mBtn = TextView(this).apply { text = "−"; textSize = 18f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(14, 2, 14, 2); setOnClickListener { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); updateClimateUI() } }
        cabinTempText = TextView(this).apply { text = "${cabinTemp}°"; textSize = 22f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.create("sans-serif-light", Typeface.BOLD); gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val pBtn = TextView(this).apply { text = "+"; textSize = 18f; setTextColor(Color.parseColor("#EF4444")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(14, 2, 14, 2); setOnClickListener { cabinTemp = (cabinTemp + 1).coerceAtMost(30); updateClimateUI() } }
        tempPill.addView(mBtn); tempPill.addView(cabinTempText); tempPill.addView(pBtn)
        row1.addView(acBtn); row1.addView(tempPill); row1.addView(autoBtn)

        val rowGlass = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 2, 0, 6) }
        val frontGlassBtn = cleanPill("الزجاج الأمامي", false, "#F59E0B") { b -> frontDefrost = !frontDefrost; setCleanStyle(b, frontDefrost, "#F59E0B"); triggerAction(if (frontDefrost) "تشغيل إزالة ضباب الزجاج الأمامي" else "إيقاف تدفئة الزجاج الأمامي") }
        val rearMirrorBtn = cleanPill("الخلفي + المرايا", false, "#F59E0B") { b -> rearMirrorHeat = !rearMirrorHeat; setCleanStyle(b, rearMirrorHeat, "#F59E0B"); triggerAction(if (rearMirrorHeat) "تشغيل تدفئة الزجاج الخلفي والمرايا" else "إيقاف تدفئة الزجاج الخلفي والمرايا") }
        val loopBtn = cleanPill("تدوير داخلي", true, "#0284C7") { b -> airRecirc = !airRecirc; setCleanStyle(b, airRecirc, "#0284C7"); triggerAction(if (airRecirc) "تفعيل تدوير الهواء الداخلي" else "فتح تهوية الهواء الخارجي") }
        rowGlass.addView(frontGlassBtn); rowGlass.addView(rearMirrorBtn); rowGlass.addView(loopBtn)

        val rowFan = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(4, 2, 4, 6) }
        val fanDown = TextView(this).apply { text = "FAN −"; textSize = 10f; setTextColor(Color.parseColor("#94A3B8")); typeface = Typeface.DEFAULT_BOLD; setPadding(8, 4, 8, 4); setOnClickListener { fanLevel = (fanLevel - 1).coerceAtLeast(1); updateFanBars(); triggerAction("سرعة المروحة $fanLevel") } }
        val barsContainer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, 8, 1f).apply { setMargins(6, 0, 6, 0) } }
        fanBars.clear()
        for (i in 1..7) {
            val bar = View(this).apply { background = GradientDrawable().apply { cornerRadius = 6f; setColor(Color.parseColor(if (i <= fanLevel) "#38BDF8" else "#1E293B")) }; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(2, 0, 2, 0) } }
            fanBars.add(bar); barsContainer.addView(bar)
        }
        val fanUp = TextView(this).apply { text = "FAN +"; textSize = 10f; setTextColor(Color.parseColor("#94A3B8")); typeface = Typeface.DEFAULT_BOLD; setPadding(8, 4, 8, 4); setOnClickListener { fanLevel = (fanLevel + 1).coerceAtMost(7); updateFanBars(); triggerAction("سرعة المروحة $fanLevel") } }
        rowFan.addView(fanDown); rowFan.addView(barsContainer); rowFan.addView(fanUp)

        val rowSeats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val drvSeatBtn = cleanPill("مقعد السائق", false, "#0284C7") { b -> driverSeatState = (driverSeatState + 1) % 3; val (lbl, col, act) = when (driverSeatState) { 1 -> Triple("تبريد السائق", "#0284C7", "تشغيل تبريد مقعد السائق"); 2 -> Triple("تدفئة السائق", "#DC2626", "تشغيل تدفئة مقعد السائق"); else -> Triple("مقعد السائق", "#161B26", "إيقاف مقعد السائق") }; b.text = lbl; setCleanStyle(b, driverSeatState != 0, col); triggerAction(act) }
        val steerBtn = cleanPill("تدفئة المقود", false, "#DC2626") { b -> steeringHeat = !steeringHeat; setCleanStyle(b, steeringHeat, "#DC2626"); triggerAction(if (steeringHeat) "تشغيل تدفئة المقود" else "إيقاف تدفئة المقود") }
        val pasSeatBtn = cleanPill("مقعد الراكب", false, "#0284C7") { b -> passSeatState = (passSeatState + 1) % 3; val (lbl, col, act) = when (passSeatState) { 1 -> Triple("تبريد الراكب", "#0284C7", "تشغيل تبريد مقعد الراكب"); 2 -> Triple("تدفئة الراكب", "#DC2626", "تشغيل تدفئة مقعد الراكب"); else -> Triple("مقعد الراكب", "#161B26", "إيقاف مقعد الراكب") }; b.text = lbl; setCleanStyle(b, passSeatState != 0, col); triggerAction(act) }
        rowSeats.addView(drvSeatBtn); rowSeats.addView(steerBtn); rowSeats.addView(pasSeatBtn)

        hvacBox.addView(row1); hvacBox.addView(rowGlass); hvacBox.addView(rowFan); hvacBox.addView(rowSeats)
        """

open(f, "w").write(s[:sh] + ui + s[eh:])
print("🚀 تم تحديث واجهة التكييف الفاخرة وإزالة الدائرة بنجاح!")
