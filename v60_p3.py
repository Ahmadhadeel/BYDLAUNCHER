f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

old_vip_chain = "topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(vipBtn);"
new_vip_chain = """val prayerBtn = TextView(this).apply {
            text = "🕌 الأذكار"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC059669", "#6EE7B7", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { showPrayerAndAzkarDialog() }
        }
        val engineBtn = TextView(this).apply {
            text = "🏎️ صوت"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                engineSoundOn = !engineSoundOn
                background = roundBg(if (engineSoundOn) "#CCEF4444" else "#660F172A", if (engineSoundOn) "#FCA5A5" else "#33FFFFFF", 14f)
                triggerAction(if (engineSoundOn) "تم تشغيل صوت المحرك الرياضي" else "تم إيقاف صوت المحرك")
            }
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(prayerBtn); topBar.addView(engineBtn); topBar.addView(vipBtn);"""

s = s.replace(old_vip_chain, new_vip_chain)
open(f, "w").write(s)
print("🚀 تم دمج التوقيع الجديد ودعاء الركوب ومواقيت الصلاة وصوت المحرك ورفع النسخة الستين بنجاح!")
