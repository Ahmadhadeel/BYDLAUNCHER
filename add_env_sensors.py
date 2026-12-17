f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة متغيرات الحرارة الداخلية، جودة الهواء، والبوصلة
old_v = "private var batPct = 88"
new_v = """private var batPct = 88
    private var cabinTemp = 22
    private var outsideTempStr = "--°C"
    private lateinit var envInfoText: TextView
    private lateinit var compassText: TextView
    private lateinit var cabinTempText: TextView"""
s = s.replace(old_v, new_v)

# 2. ترقية الشريط العلوي ليشمل البوصلة والحرارة الخارجية/الداخلية وجودة الهواء PM2.5
old_top = """        weatherText = TextView(this).apply { text = "  •  🌤️ إربد"; textSize = 18f; setTextColor(Color.parseColor("#EF4444")); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val badge = TextView(this).apply { text = "BYD 360° 3D INTERACTIVE"; textSize = 13f; setTextColor(Color.parseColor("#FCA5A5")); typeface = Typeface.DEFAULT_BOLD; background = pillBg("#1C1917", "#DC2626"); setPadding(16, 8, 16, 8) }
        topBar.addView(clockText); topBar.addView(weatherText); topBar.addView(badge)"""

new_top = """        weatherText = TextView(this).apply {
            text = "  •  🌍 خارجي: --°C  |  🏠 داخلي: 22°C"
            textSize = 14f; setTextColor(Color.parseColor("#F8FAFC")); typeface = Typeface.DEFAULT_BOLD
            setPadding(12, 0, 12, 0)
        }
        envInfoText = TextView(this).apply {
            text = "🍃 PM2.5: 12 (ممتاز)  •  🛞 الإطارات: 2.5 BAR"
            textSize = 13f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        compassText = TextView(this).apply {
            text = "🧭 شمال (N) 0°"
            textSize = 13f; setTextColor(Color.parseColor("#FCA5A5")); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1C1917", "#DC2626"); setPadding(14, 7, 14, 7)
        }
        topBar.addView(clockText); topBar.addView(weatherText); topBar.addView(envInfoText); topBar.addView(compassText)"""
s = s.replace(old_top, new_top)

# 3. إضافة أزرار التحكم بدرجة حرارة المقصورة ومنقي الهواء في لوحة الطاقة اليمنى
old_ev_end = "evPanel.addView(evHeader); evPanel.addView(batRow); evPanel.addView(batBarBg); evPanel.addView(powerBox); evPanel.addView(tripBox)"
new_ev_end = """val climateRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = pillBg("#090D16", "#334155"); setPadding(8, 8, 8, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) }
        }
        val minusBtn = TextView(this).apply {
            text = " ❄️ - "; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1E293B", "#38BDF8"); setPadding(10, 4, 10, 4)
            setOnClickListener { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); updateClimateUI() }
        }
        cabinTempText = TextView(this).apply {
            text = "المقصورة: 22°C"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val plusBtn = TextView(this).apply {
            text = " 🔥 + "; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1E293B", "#EF4444"); setPadding(10, 4, 10, 4)
            setOnClickListener { cabinTemp = (cabinTemp + 1).coerceAtMost(30); updateClimateUI() }
        }
        climateRow.addView(minusBtn); climateRow.addView(cabinTempText); climateRow.addView(plusBtn)

        evPanel.addView(evHeader); evPanel.addView(batRow); evPanel.addView(batBarBg); evPanel.addView(powerBox); evPanel.addView(tripBox); evPanel.addView(climateRow)"""
s = s.replace(old_ev_end, new_ev_end)

# 4. تحديث البوصلة والحرارة الخارجية وجودة الهواء
old_weather_update = 'handler.post { weatherText.text = "  •  🌡️ $temp°C" }'
new_weather_update = 'handler.post { outsideTempStr = "$temp°C"; weatherText.text = "  •  🌍 خارجي: $outsideTempStr  |  🏠 داخلي: $cabinTemp°C" }'
s = s.replace(old_weather_update, new_weather_update)

compass_update = """        if (loc.hasBearing()) {
            val b = loc.bearing.toInt()
            val dir = when {
                b >= 338 || b < 23 -> "شمال (N)"
                b < 68 -> "شمال شرق (NE)"
                b < 113 -> "شرق (E)"
                b < 158 -> "جنوب شرق (SE)"
                b < 203 -> "جنوب (S)"
                b < 248 -> "جنوب غرب (SW)"
                b < 293 -> "غرب (W)"
                else -> "شمال غرب (NW)"
            }
            compassText.text = "🧭 $dir $b°"
        }
        if (!weatherFetched"""
s = s.replace("        if (!weatherFetched", compass_update)

climate_fn = """
    private fun updateClimateUI() {
        cabinTempText.text = "المقصورة: $cabinTemp°C"
        weatherText.text = "  •  🌍 خارجي: $outsideTempStr  |  🏠 داخلي: $cabinTemp°C"
        triggerAction("ضبط حرارة المقصورة على $cabinTemp درجة")
    }
"""
s = s.replace("    private fun sync3D()", climate_fn + "\n    private fun sync3D()")

open(f, "w").write(s)
print("🚀 تم إضافة الحرارة الداخلية والخارجية وجودة الهواء PM2.5 والبوصلة وضغط الإطارات بنجاح!")
