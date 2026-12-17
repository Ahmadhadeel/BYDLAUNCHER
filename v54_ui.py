f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة متغيرات الشحن وأقصى سرعة في الرحلة
s = s.replace("private var lastSpeedWarnTime = 0L;", "private var lastSpeedWarnTime = 0L; private var isCharging = false; private var maxTripSpeed = 0;")

# 2. تفعيل الترحيب الصوتي والبصري عند تشغيل السيارة
old_start_calls = "startClock(); setupGPS(); startCloudSync()"
new_start_calls = """startClock(); setupGPS(); startCloudSync()
        handler.postDelayed({
            carWeb.evaluateJavascript("playWelcomeShow();", null)
            tts?.speak("أهلاً بك يا مهندس أحمد، أتمنى لك قيادة آمنة", TextToSpeech.QUEUE_FLUSH, null, null)
        }, 1800)"""
s = s.replace(old_start_calls, new_start_calls)

# 3. تفعيل لمس صندوق Trip لعرض سجل الرحلة، ولمس Battery لتفعيل وضع الشحن الذكي
old_stats_row = """        val pwrBox = statPill("Power", "0.4 kW"); powerValText = pwrBox.getChildAt(1) as TextView
        val trpBox = statPill("Trip", "0.0 km"); tripValText = trpBox.getChildAt(1) as TextView
        statsRow.addView(statPill("Battery", "88%")); statsRow.addView(pwrBox); statsRow.addView(trpBox)"""

new_stats_row = """        val batBox = statPill("Battery", "88%").apply {
            setOnClickListener {
                isCharging = !isCharging
                carWeb.evaluateJavascript("setChargingMode($isCharging);", null)
                powerValText.text = if (isCharging) "+42.5 kW ⚡" else "0.4 kW"
                triggerAction(if (isCharging) "تم توصيل الشاحن السريع، الوقت المتبقي 28 دقيقة" else "تم فصل الشاحن")
            }
        }
        val pwrBox = statPill("Power", "0.4 kW"); powerValText = pwrBox.getChildAt(1) as TextView
        val trpBox = statPill("Trip", "0.0 km").apply {
            setOnClickListener { showTripSummaryDialog() }
        }
        tripValText = trpBox.getChildAt(1) as TextView
        statsRow.addView(batBox); statsRow.addView(pwrBox); statsRow.addView(trpBox)"""
s = s.replace(old_stats_row, new_stats_row)

# 4. إضافة الضغط المطول على زر الميكروفون لعرض الأوامر السريعة بدون إنترنت + نافذة سجل الرحلة
old_mic = "setOnClickListener { startVoiceCommand() }"
new_mic = """setOnClickListener { startVoiceCommand() }
            setOnLongClickListener { showQuickOfflineCommands(); true }"""
s = s.replace(old_mic, new_mic)

# 5. تحديث أقصى سرعة في الرحلة وإضافة دوال سجل الرحلة والأوامر السريعة
s = s.replace('bigSpeedText.text = "$currentSpeed"', 'bigSpeedText.text = "$currentSpeed"; if (currentSpeed > maxTripSpeed) maxTripSpeed = currentSpeed')

extra_dialogs = """
    private fun showTripSummaryDialog() {
        val summary = "📍 المسافة المقطوعة: ${String.format(Locale.ENGLISH, "%.2f", tripKm)} كم\\n" +
                      "🚀 السرعة القصوى: $maxTripSpeed كم/س\\n" +
                      "⚡ متوسط الاستهلاك: 14.2 kWh/100km\\n" +
                      "🔋 حالة البطارية: 88% (ممتازة)"
        AlertDialog.Builder(this)
            .setTitle("📊 ملخص وسجل الرحلة الحالية")
            .setMessage(summary)
            .setPositiveButton("↺ تصفير الرحلة") { _, _ ->
                tripKm = 0.0; maxTripSpeed = 0; tripValText.text = "0.0 km"
                triggerAction("تم تصفير سجل الرحلة")
            }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun showQuickOfflineCommands() {
        val cmds = arrayOf(
            "☀️ افتح السقف البانورامي",
            "🌑 أغلق السقف البانورامي",
            "🪟 افتح جميع النوافذ",
            "🔒 أغلق جميع النوافذ",
            "💡 شغّل الأضواء الخارجية",
            "🚿 تفعيل وضع غسيل السيارة",
            "🏕️ تفعيل وضع الراحة والاسترخاء"
        )
        AlertDialog.Builder(this).setTitle("🗣️ الأوامر السريعة (بدون إنترنت)").setItems(cmds) { _, w ->
            when (w) {
                0 -> carWeb.evaluateJavascript("setSunroofState(2);", null)
                1 -> carWeb.evaluateJavascript("setSunroofState(0);", null)
                2 -> { winOpen = true; sync3D() }
                3 -> { winOpen = false; sync3D() }
                4 -> { lightsOn = true; sync3D() }
                5 -> { washMode = true; winOpen = false; sync3D(); carWeb.evaluateJavascript("setSunroofState(0);", null) }
                6 -> { campMode = true; cabinTemp = 23; carWeb.evaluateJavascript("setDayNightMode(true);", null) }
            }
            triggerAction(cmds[w])
        }.show()
    }
"""

s = s.replace("    private fun sync3D()", extra_dialogs + "\n    private fun sync3D()")
open(f, "w").write(s)
print("🚀 تم دمج الشحن الذكي وحركة الترحيب وسجل الرحلات والأوامر السريعة بنجاح!")
