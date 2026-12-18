f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var cabinTemp = 24;",
              "private var cabinTemp = 24; private var fanSpeed = 3; private var frontOn = false; private var defrostOn = false; private var seatMode = 0;")

target = 'bottomAcBar.addView(acStepBtn("❯") { cabinTemp = (cabinTemp + 1).coerceAtMost(30); tempLbl.text = "  $cabinTemp°C  "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })'

extra_controls = target + """
        val seatBtn = TextView(this).apply {
            text = "💺 المقاعد"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(8, 0, 6, 0) }
            setOnClickListener {
                seatMode = (seatMode + 1) % 3
                text = when (seatMode) { 1 -> "🔥 تدفئة"; 2 -> "❄️ تبريد"; else -> "💺 المقاعد" }
                background = glassBg(when (seatMode) { 1 -> "#88EF4444"; 2 -> "#8838BDF8"; else -> "#551E3A5F" }, "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, text.toString()); speak(text.toString())
            }
        }
        val frontBtn = TextView(this).apply {
            text = "♨️ Front"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                frontOn = !frontOn
                background = glassBg(if (frontOn) "#88F59E0B" else "#551E3A5F", "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, if (frontOn) "تشغيل Front" else "إطفاء Front")
                speak(if (frontOn) "تشغيل مزيل الضباب الأمامي" else "إطفاء مزيل الضباب الأمامي")
            }
        }
        val fanLbl = TextView(this).apply { text = " 🌀 $fanSpeed "; textSize = 13f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }
        val defrostBtn = TextView(this).apply {
            text = "🧊 Defrost"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(6, 0, 0, 0) }
            setOnClickListener {
                defrostOn = !defrostOn
                background = glassBg(if (defrostOn) "#88EF4444" else "#551E3A5F", "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, if (defrostOn) "تشغيل Defrost" else "إطفاء Defrost")
                speak(if (defrostOn) "تشغيل إزالة الصقيع الخلفي" else "إطفاء إزالة الصقيع الخلفي")
            }
        }
        bottomAcBar.addView(acStepBtn("➖") { fanSpeed = (fanSpeed - 1).coerceAtLeast(1); fanLbl.text = " 🌀 $fanSpeed "; BydVehicleBridge.dispatchHardwareCommand(this, "المروحة $fanSpeed"); speak("المروحة $fanSpeed") })
        bottomAcBar.addView(fanLbl)
        bottomAcBar.addView(acStepBtn("➕") { fanSpeed = (fanSpeed + 1).coerceAtMost(7); fanLbl.text = " 🌀 $fanSpeed "; BydVehicleBridge.dispatchHardwareCommand(this, "المروحة $fanSpeed"); speak("المروحة $fanSpeed") })
        bottomAcBar.addView(seatBtn); bottomAcBar.addView(frontBtn); bottomAcBar.addView(defrostBtn)"""

assert target in s, "target not found"
s = s.replace(target, extra_controls)
open(f, "w").write(s)
print("✅ تم إضافة أزرار المروحة والمقاعد و Front و Defrost بنجاح 100%!")
