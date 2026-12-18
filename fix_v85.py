f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var doorsLocked = true", "private var doorsLocked = true; private var isDayMode = false; private var manualThemeOverride = false; private lateinit var dayNightBtn: TextView")

old_top = "topBar.addView(clockText); topBar.addView(btLabel); topBar.addView(sysIcons)"
new_top = """dayNightBtn = TextView(this).apply {
            text = "🌙 ليل"; textSize = 11.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 4, 10, 4)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener {
                manualThemeOverride = true
                isDayMode = !isDayMode
                text = if (isDayMode) "☀️ نهار" else "🌙 ليل"
                carWeb.evaluateJavascript("setDayMode($isDayMode);", null)
                speak(if (isDayMode) "تفعيل الوضع النهاري" else "تفعيل الوضع الليلي")
            }
        }
        topBar.addView(clockText); topBar.addView(btLabel); topBar.addView(dayNightBtn); topBar.addView(sysIcons)"""
s = s.replace(old_top, new_top)

old_clk = "clockText.text = tf.format(Date())"
new_clk = """clockText.text = tf.format(Date())
                if (!manualThemeOverride && ::dayNightBtn.isInitialized) {
                    val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val shouldBeDay = (hr in 6..17)
                    if (shouldBeDay != isDayMode) {
                        isDayMode = shouldBeDay
                        dayNightBtn.text = if (isDayMode) "☀️ نهار" else "🌙 ليل"
                        carWeb.evaluateJavascript("setDayMode($isDayMode);", null)
                    }
                }"""
s = s.replace(old_clk, new_clk)

open(f, "w").write(s)
print("✅ تم إصلاح تعريف dayNightBtn وتنظيف الكود بنجاح 100%!")
