f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var cabinTemp = 24; private var doorsLocked = true",
              "private var cabinTemp = 24; private var fanSpeed = 3; private var frontOn = false; private var defrostOn = false; private var seatMode = 0; private var doorsLocked = true")

old_ac_bar = """        // الشريط السفلي للتكييف السريع (< 24°C >)
        val bottomAcBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 6, 0, 0) }
        val tempLbl = TextView(this).apply { text = "  $cabinTemp°C  "; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        bottomAcBar.addView(acStepBtn("❮") { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); tempLbl.text = "  $cabinTemp°C  "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })
        bottomAcBar.addView(tempLbl)
        bottomAcBar.addView(acStepBtn("❯") { cabinTemp = (cabinTemp + 1).coerceAtMost(30); tempLbl.text = "  $cabinTemp°C  "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })
        mainLayer.addView(bottomAcBar)"""

new_ac_bar = """        // الشريط السفلي المتكامل للتكييف: المقاعد + Front + الحرارة + المروحة + Defrost
        val bottomAcBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 6, 0, 0) }

        val seatBtn = TextView(this).apply {
            text = "💺 المقاعد"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                seatMode = (seatMode + 1) % 3
                text = when (seatMode) { 1 -> "🔥 تدفئة مقعد"; 2 -> "❄️ تبريد مقعد"; else -> "💺 المقاعد" }
                background = glassBg(when (seatMode) { 1 -> "#88EF4444"; 2 -> "#8838BDF8"; else -> "#551E3A5F" }, "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, text.toString())
                speak(text.toString())
            }
        }

        val frontBtn = TextView(this).apply {
            text = "♨️ Front"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener {
                frontOn = !frontOn
                background = glassBg(if (frontOn) "#88F59E0B" else "#551E3A5F", "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, if (frontOn) "تشغيل Front" else "إطفاء Front")
                speak(if (frontOn) "تشغيل مزيل الضباب الأمامي" else "إطفاء مزيل الضباب الأمامي")
            }
        }

        val tempLbl = TextView(this).apply { text = " $cabinTemp°C "; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        val fanLbl = TextView(this).apply { text = " 🌀 $fanSpeed "; textSize = 13f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }

        val defrostBtn = TextView(this).apply {
            text = "🧊 Defrost"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(10, 0, 0, 0) }
            setOnClickListener {
                defrostOn = !defrostOn
                background = glassBg(if (defrostOn) "#88EF4444" else "#551E3A5F", "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, if (defrostOn) "تشغيل Defrost" else "إطفاء Defrost")
                speak(if (defrostOn) "تشغيل إزالة الصقيع الخلفي" else "إطفاء إزالة الصقيع الخلفي")
            }
        }

        bottomAcBar.addView(seatBtn)
        bottomAcBar.addView(frontBtn)
        bottomAcBar.addView(acStepBtn("❮") { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); tempLbl.text = " $cabinTemp°C "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })
        bottomAcBar.addView(tempLbl)
        bottomAcBar.addView(acStepBtn("❯") { cabinTemp = (cabinTemp + 1).coerceAtMost(30); tempLbl.text = " $cabinTemp°C "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })
        bottomAcBar.addView(acStepBtn("➖") { fanSpeed = (fanSpeed - 1).coerceAtLeast(1); fanLbl.text = " 🌀 $fanSpeed "; BydVehicleBridge.dispatchHardwareCommand(this, "المروحة $fanSpeed"); speak("المروحة $fanSpeed") })
        bottomAcBar.addView(fanLbl)
        bottomAcBar.addView(acStepBtn("➕") { fanSpeed = (fanSpeed + 1).coerceAtMost(7); fanLbl.text = " 🌀 $fanSpeed "; BydVehicleBridge.dispatchHardwareCommand(this, "المروحة $fanSpeed"); speak("المروحة $fanSpeed") })
        bottomAcBar.addView(defrostBtn)
        mainLayer.addView(bottomAcBar)"""

assert old_ac_bar in s, "old_ac_bar not found"
s = s.replace(old_ac_bar, new_ac_bar)
open(f, "w").write(s)
print("🚀 تم إضافة أزرار المقاعد و Front والمروحة و Defrost في الشريط السفلي ورفع النسخة السادسة والثمانين بنجاح!")
