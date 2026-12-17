f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("import android.location.LocationManager", "import android.location.LocationManager\nimport android.hardware.Sensor\nimport android.hardware.SensorEvent\nimport android.hardware.SensorEventListener\nimport android.hardware.SensorManager")
s = s.replace("class MainActivity : Activity(), LocationListener {", "class MainActivity : Activity(), LocationListener, SensorEventListener {")
s = s.replace("private var maxTripSpeed = 0;", "private var maxTripSpeed = 0; private var tiltDeg = 0; private lateinit var tiltText: TextView; private lateinit var screensaverBox: FrameLayout; private lateinit var bigSaverClock: TextView")

old_right = 'val rightArea = RelativeLayout(this).apply {\n            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.63f)\n        }'
new_right = old_right + """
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

s = s.replace(old_right, new_right)
open(f, "w").write(s)
print("✅ الجزء الأول (v55_a.py) جاهز!")
