f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة أزرار (غسيل 🚿 | استرخاء 🏕️ | حد السرعة 🚨) في الشريط العلوي
old_top_chain = "topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(themeBtn); topBar.addView(parkBtn); topBar.addView(camBtn); topBar.addView(adasBtn); topBar.addView(navBtn); topBar.addView(speedBadge)"
new_top_chain = """val washBtn = TextView(this).apply {
            text = "🚿 غسيل"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { toggleWashMode(this) }
        }
        val campBtn = TextView(this).apply {
            text = "🏕️ راحة"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { toggleCampMode(this) }
        }
        val limitBtn = TextView(this).apply {
            text = "🚨 $speedLimit"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC1E293B", "#F59E0B", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                val limits = listOf(60, 80, 100, 120)
                speedLimit = limits[(limits.indexOf(speedLimit) + 1) % limits.size]
                text = "🚨 $speedLimit"
                triggerAction("تنبيه السرعة مضبوط على $speedLimit كيلومتر في الساعة")
            }
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(washBtn); topBar.addView(campBtn); topBar.addView(limitBtn); topBar.addView(themeBtn); topBar.addView(parkBtn); topBar.addView(camBtn); topBar.addView(adasBtn); topBar.addView(navBtn); topBar.addView(speedBadge)"""
s = s.replace(old_top_chain, new_top_chain)

# 2. إضافة زر الميكروفون العائم (المساعد الصوتي) داخل الشريط السريع أسفل اليمين
old_right_add = "rightArea.addView(quickDock)"
new_right_add = """val micBtn = TextView(this).apply {
            text = "🎙️"; textSize = 22f; gravity = Gravity.CENTER
            background = roundBg("#CCEF4444", "#FCA5A5", 20f)
            layoutParams = LinearLayout.LayoutParams(56, 56).apply { setMargins(10, 0, 4, 0) }
            setOnClickListener { startVoiceCommand() }
        }
        quickDock.addView(micBtn)
        rightArea.addView(quickDock)"""
s = s.replace(old_right_add, new_right_add)

# 3. تفعيل تنبيه تجاوز السرعة في دالة GPS
old_spd_upd = 'speedBadge.text = "$currentSpeed KM/H";'
new_spd_upd = """speedBadge.text = "$currentSpeed KM/H";
        if (currentSpeed > speedLimit) {
            speedBadge.background = roundBg("#EF4444", "#FFFFFF", 16f)
            if (System.currentTimeMillis() - lastSpeedWarnTime > 12000L) {
                lastSpeedWarnTime = System.currentTimeMillis()
                triggerAction("تنبيه، لقد تجاوزت السرعة المحددة $speedLimit")
            }
        } else {
            speedBadge.background = roundBg("#CC0F172A", "#38BDF8", 16f)
        }"""
s = s.replace(old_spd_upd, new_spd_upd)

open(f, "w").write(s)
print("🚀 تم دمج وضع الغسيل والاسترخاء وتنبيه السرعة والمساعد الصوتي بنجاح!")
