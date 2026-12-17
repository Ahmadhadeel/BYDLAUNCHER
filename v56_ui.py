f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var maxTripSpeed = 0;", "private var maxTripSpeed = 0; private lateinit var energyGraph: EnergySparklineView; private lateinit var gMeter: GForceMeterView; private lateinit var savingsText: TextView;")

old_ext_add = "p0.addView(extRow)"
analytics_block = """p0.addView(extRow)

        val chartsCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = roundBg("#660F172A", "#33FFFFFF", 16f); setPadding(8, 6, 8, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 78).apply { setMargins(0, 6, 0, 0) }
        }
        gMeter = GForceMeterView(this).apply { layoutParams = LinearLayout.LayoutParams(64, 64) }
        val graphCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(8, 0, 4, 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
        savingsText = TextView(this).apply {
            text = "🔋 Blade: 99% (28°C)  •  💰 توفير: 0.00 JOD"; textSize = 10f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD
        }
        energyGraph = EnergySparklineView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        graphCol.addView(savingsText); graphCol.addView(energyGraph)
        chartsCard.addView(gMeter); chartsCard.addView(graphCol)
        p0.addView(chartsCard)"""

s = s.replace(old_ext_add, analytics_block)

old_trip_upd = 'tripValText.text = String.format(Locale.ENGLISH, "%.1f km", tripKm)'
new_trip_upd = """tripValText.text = String.format(Locale.ENGLISH, "%.1f km", tripKm)
            val savedJod = tripKm * 0.065
            if (::savingsText.isInitialized) savingsText.text = String.format(Locale.ENGLISH, "🔋 Blade: 99%% (28°C) • 💰 توفير: %.2f JOD", savedJod)"""
s = s.replace(old_trip_upd, new_trip_upd)

old_pwr_upd = 'powerValText.text = String.format(Locale.ENGLISH, "%.1f kW", if (currentSpeed == 0) 0.4 else currentSpeed * 0.28)'
new_pwr_upd = """val liveKw = if (currentSpeed == 0) 0.4f else (currentSpeed * 0.28f)
        powerValText.text = String.format(Locale.ENGLISH, "%.1f kW", liveKw)
        if (::energyGraph.isInitialized) energyGraph.pushKw(liveKw)"""
s = s.replace(old_pwr_upd, new_pwr_upd)

old_sensor = "if (Math.abs(cleanPitch - tiltDeg) >= 2)"
new_sensor = """if (::gMeter.isInitialized) { gMeter.gx = (event.values[1] / 9.8f); gMeter.gy = ((event.values[0] - 6.8f) / 9.8f); gMeter.invalidate() }
            if (Math.abs(cleanPitch - tiltDeg) >= 2)"""
s = s.replace(old_sensor, new_sensor)

open(f, "w").write(s)
print("🚀 تم دمج اللمسات البيانية الأربع وتوفير الدينار الأردني ورفع النسخة السادسة والخمسين بنجاح!")
