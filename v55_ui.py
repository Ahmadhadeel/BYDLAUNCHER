f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة مستشعر الميلان (Accelerometer/Pitch) ومتغيرات شاشة التوقف
s = s.replace("import android.location.LocationManager", "import android.location.LocationManager\nimport android.hardware.Sensor\nimport android.hardware.SensorEvent\nimport android.hardware.SensorEventListener\nimport android.hardware.SensorManager")
s = s.replace("class MainActivity : Activity(), LocationListener {", "class MainActivity : Activity(), LocationListener, SensorEventListener {")
s = s.replace("private var maxTripSpeed = 0;", "private var maxTripSpeed = 0; private var tiltDeg = 0; private lateinit var tiltText: TextView; private lateinit var screensaverBox: FrameLayout; private lateinit var bigSaverClock: TextView")

# 2. إضافة أزرار زوايا الكاميرا (أمامي • جانبي • علوي) + زر شاشة التوقف الفنية أعلى يمين الشاشة
old_right_area = """        val rightArea = RelativeLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.63f)
        }"""

new_right_area = """        val rightArea = RelativeLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.63f)
        }
        val camAnglesBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = roundBg("#800F172A", "#33FFFFFF", 18f); setPadding(8, 4, 8, 4)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP); addRule(RelativeLayout.ALIGN_PARENT_RIGHT); setMargins(0, 6, 8, 0)
            }
        }
        listOf("🎥 أمامي" to 0, "🎥 جانبي" to 1, "🎥 علوي" to 2).forEach { (lbl, idx) ->
            camAnglesBar.addView(TextView(this).apply {
                text = lbl; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(10, 4, 10, 4)
                setOnClickListener { carWeb.evaluateJavascript("setCameraAngle($idx);", null) }
            })
        }
        camAnglesBar.addView(TextView(this).apply {
            text = "🕰️ عرض"; textSize = 11f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; setPadding(10, 4, 10, 4)
            setOnClickListener { enterScreensaver() }
        })
        rightArea.addView(camAnglesBar)"""
s = s.replace(old_right_area, new_right_area)

# 3. إضافة مؤشر الميلان الحي في بطاقة الحالة
old_sc_txt = 'scTxt.addView(TextView(this).apply { text = "أداء مثالي للبطارية والمحرك"; textSize = 11f; setTextColor(Color.parseColor("#CBD5E1")) })'
new_sc_txt = """tiltText = TextView(this).apply { text = "🧭 زاوية الميلان: 0° (مستوٍ)"; textSize = 11f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }
        scTxt.addView(tiltText)"""
s = s.replace(old_sc_txt, new_sc_txt)

# 4. إضافة طبقة شاشة التوقف الفنية (Screensaver Overlay)
old_set_content = "root.addView(overlay); setContentView(root)"
new_set_content = """screensaverBox = FrameLayout(this).apply {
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
s = s.replace(old_set_content, new_set_content)

# 5. دوال شاشة التوقف ومستشعر الميلان
saver_methods = """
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
s = s.replace("    private fun sync3D()", saver_methods + "\n    private fun sync3D()")

open(f, "w").write(s)
print("🚀 تم دمج اللمسات الفنية الأربع بنجاح تام!")
