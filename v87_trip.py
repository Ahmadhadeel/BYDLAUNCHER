f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private lateinit var tripTimeText: TextView",
              "private lateinit var tripTimeText: TextView; private lateinit var tripKwhText: TextView; private lateinit var currDistText: TextView; private lateinit var currKwhText: TextView")

start_t = s.find("        // === العمود الأيمن")
if start_t == -1:
    start_t = s.find("        val rightCol = LinearLayout(this)")
end_t = s.find("        bodyRow.addView(leftCol); bodyRow.addView(centerCol); bodyRow.addView(rightCol)")

assert start_t != -1 and end_t != -1, "rightCol markers not found"

new_right_col = """        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.26f) }
        val tripCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassBg("#661E3A5F", "#44FFFFFF", 22f); setPadding(12, 10, 12, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        tripCard.addView(TextView(this).apply { text = "📈 Trip Tracking"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })

        fun metricCell(lbl: String, initVal: String): Pair<LinearLayout, TextView> {
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply { text = lbl; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")) })
            val vTxt = TextView(this).apply { text = initVal; textSize = 12.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
            col.addView(vTxt)
            return col to vTxt
        }

        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 6, 0, 2) }
        val (cDist, vDist) = metricCell("🛣️ Distance", "0.00 km"); tripDistText = vDist
        val (cTime, vTime) = metricCell("🕒 Time", "00:00"); tripTimeText = vTime
        r1.addView(cDist); r1.addView(cTime); tripCard.addView(r1)

        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 2) }
        val (cEvHev, _) = metricCell("🌿 EV / HEV", "-- / --")
        val (cFuel, _) = metricCell("⛽ Fuel", "--")
        r2.addView(cEvHev); r2.addView(cFuel); tripCard.addView(r2)

        val r3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 6) }
        val (cL100, _) = metricCell("📊 L/100km", "--")
        val (cKwh, vKwh) = metricCell("⚡ EV Energy", "0.0 kWh"); tripKwhText = vKwh
        r3.addView(cL100); r3.addView(cKwh); tripCard.addView(r3)

        val soc = BydVehicleBridge.getBatterySoc()
        tripCard.addView(TextView(this).apply { text = "Mode EV • Engine --"; textSize = 10f; setTextColor(Color.parseColor("#E2E8F0")); typeface = Typeface.DEFAULT_BOLD })
        val barRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 3, 0, 6) }
        val barTrack = FrameLayout(this).apply { background = glassBg("#440F172A", "#33FFFFFF", 6f); layoutParams = LinearLayout.LayoutParams(0, 10, 1f).apply { setMargins(0, 0, 8, 0) } }
        barTrack.addView(View(this).apply { background = glassBg("#FF38BDF8", "#00000000", 6f); layoutParams = FrameLayout.LayoutParams((soc * 1.4).toInt(), ViewGroup.LayoutParams.MATCH_PARENT) })
        barRow.addView(barTrack)
        barRow.addView(TextView(this).apply { text = "$soc%"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        tripCard.addView(barRow)

        // جدول Monthly Summary (PREV vs CURR)
        val hdr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 2) }
        hdr.addView(TextView(this).apply { text = "Monthly Summary"; textSize = 10f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f) })
        hdr.addView(TextView(this).apply { text = "PREV"; textSize = 9f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) })
        hdr.addView(TextView(this).apply { text = "CURR"; textSize = 9f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) })
        tripCard.addView(hdr)

        fun summaryRow(label: String, prev: String, curr: String): TextView {
            val rw = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 1, 0, 1) }
            rw.addView(TextView(this).apply { text = label; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f) })
            rw.addView(TextView(this).apply { text = prev; textSize = 9.5f; setTextColor(Color.WHITE); gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) })
            val cTxt = TextView(this).apply { text = curr; textSize = 9.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) }
            rw.addView(cTxt); tripCard.addView(rw)
            return cTxt
        }
        currDistText = summaryRow("🛣️ Distance (km)", "0.0", "41.7")
        summaryRow("⛽ Fuel (L)", "0.0", "0.0")
        currKwhText = summaryRow("⚡ EV (kWh)", "0.0", "7.2")
        summaryRow("💰 Cost (JOD)", "0.00", "1.15")

        tripCard.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f) })
        val botIcons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL or Gravity.END }
        botIcons.addView(TextView(this).apply { text = "🚪 Door   💺 Belt   "; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")) })
        botIcons.addView(TextView(this).apply {
            text = "🔒"; textSize = 14f; background = glassBg("#660F172A", "#55FFFFFF", 12f); setPadding(10, 6, 10, 6)
            setOnClickListener { doorsLocked = !doorsLocked; BydVehicleBridge.setDoorLock(!doorsLocked); speak(if (doorsLocked) "تم قفل الأبواب" else "تم فتح قفل الأبواب") }
        })
        tripCard.addView(botIcons)
        rightCol.addView(tripCard)

"""

s = s[:start_t] + new_right_col + s[end_t:]

# تحديث القيم الحية عند الحركة
old_dist_upd = 'tripDistText.text = String.format(Locale.ENGLISH, "Distance: %.2f km", tripKm)'
new_dist_upd = """tripDistText.text = String.format(Locale.ENGLISH, "%.2f km", tripKm)
            val kwhUsed = tripKm * 0.16
            if (::tripKwhText.isInitialized) tripKwhText.text = String.format(Locale.ENGLISH, "%.1f kWh", kwhUsed)
            if (::currDistText.isInitialized) currDistText.text = String.format(Locale.ENGLISH, "%.1f", 41.7 + tripKm)
            if (::currKwhText.isInitialized) currKwhText.text = String.format(Locale.ENGLISH, "%.1f", 7.2 + kwhUsed)"""
s = s.replace(old_dist_upd, new_dist_upd)

s = s.replace('tripTimeText.text = String.format(Locale.ENGLISH, "Time: %02d:%02d", mins / 60, mins % 60)',
              'tripTimeText.text = String.format(Locale.ENGLISH, "%02d:%02d", mins / 60, mins % 60)')

open(f, "w").write(s)
print("🚀 تم تحديث بطاقة Trip Tracking اليمنى بجدول Monthly Summary وأيقونات Door/Belt/Lock بنجاح!")
