f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace("private var radarActive = false", "private var radarActive = false; private var themeIdx = 0")

old_top = "topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(parkBtn);"
new_top = """val themeBtn = TextView(this).apply {
            text = "🎨 البيئة"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC8B5CF6", "#DDD6FE", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                themeIdx = (themeIdx + 1) % 4
                val names = listOf("شلالات وبحيرة حية", "طريق نيون ليلي", "غروب صحراوي ذهبي", "استوديو BYD المستقبل")
                carWeb.evaluateJavascript("setTheme($themeIdx);", null)
                triggerAction("تغيير الخلفية إلى ${names[themeIdx]}")
            }
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(themeBtn); topBar.addView(parkBtn);"""

s = s.replace(old_top, new_top)
open(f, "w").write(s)
print("🚀 تم إضافة زر تبديل الخلفيات المتحركة بنجاح!")
