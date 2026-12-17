f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

old_sc = 'scTxt.addView(TextView(this).apply { text = "أداء مثالي للبطارية والمحرك"; textSize = 11f; setTextColor(Color.parseColor("#CBD5E1")) })'
new_sc = 'tiltText = TextView(this).apply { text = "🧭 زاوية الميلان: 0° (مستوٍ)"; textSize = 11f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }\n        scTxt.addView(tiltText)'
s = s.replace(old_sc, new_sc)

old_set = "root.addView(overlay); setContentView(root)"
new_set = """screensaverBox = FrameLayout(this).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setOnClickListener { exitScreensaver() }
        }
        bigSaverClock = TextView(this).apply {
            text = "19:30"; textSize = 68f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-thin", Typeface.BOLD)
            setShadowLayer(12f, 0f, 4f, Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START; setMargins(42, 32, 0, 0)
            }
        }
        screensaverBox.addView(bigSaverClock)
        root.addView(overlay); root.addView(screensaverBox); setContentView(root)
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }"""
s = s.replace(old_set, new_set)

saver_fns = """
    private fun enterScreensaver() {
        screensaverBox.visibility = View.VISIBLE
        carWeb.evaluateJavascript("setScreensaver(true); setDayNightMode(true);", null)
    }
    private fun exitScreensaver() {
        screensaverBox.visibility = View.GONE
        carWeb.evaluateJavascript("setScreensaver(false); setDayNightMode(false);", null)
    }
    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val pitch = Math.toDegrees(Math.atan2(event.values[0].toDouble(), event.values[2].toDouble())).toInt()
            val cleanPitch = (pitch - 45).coerceIn(-25, 25)
            if (Math.abs(cleanPitch - tiltDeg) >= 2) {
                tiltDeg = cleanPitch
                tiltText.text = "🧭 زاوية الميلان: ${tiltDeg}° (${if (tiltDeg > 2) "صعود" else if (tiltDeg < -2) "نزول" else "مستوٍ"})"
            }
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
"""
s = s.replace("clockText.text = tf.format(Date());", "val nowStr = tf.format(Date()); clockText.text = nowStr; if (::bigSaverClock.isInitialized) bigSaverClock.text = nowStr;")
s = s.replace("    private fun sync3D()", saver_fns + "\n    private fun sync3D()")
open(f, "w").write(s)
print("🚀 تم دمج اللمسات الفنية الأربع بنجاح تام!")
