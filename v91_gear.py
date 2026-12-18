# 1. إضافة قراءة الجير الحقيقية من نظام BYD في BydVehicleBridge.kt
bf = "app/src/main/java/com/byd/launcher/BydVehicleBridge.kt"
bs = open(bf).read()
gear_read_fn = """
    fun getCurrentGear(context: Context): String {
        return try {
            val gb = invokeDevice(context, "android.hardware.bydauto.gearbox.BYDAutoGearboxDevice")
            val g = gb?.javaClass?.getMethod("getGearboxAutoModeType")?.invoke(gb) as? Int
            when (g) { 1 -> "P"; 2 -> "R"; 3 -> "N"; 4 -> "D"; else -> "" }
        } catch (e: Exception) { "" }
    }
"""
bs = bs.replace("    fun getBatterySoc(): Int {", gear_read_fn + "\n    fun getBatterySoc(): Int {")
open(bf, "w").write(bs)

# 2. تحديث MainActivity.kt لإضافة شريط P R N D التفاعلي وفتح الكاميرا عند R
mf = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(mf).read()

s = s.replace("private var doorsLocked = true;", "private var doorsLocked = true; private var currentGear = \"P\"; private val gearViews = mutableMapOf<String, TextView>();")

old_prnd = 'statusCard.addView(TextView(this).apply { text = "P   R   N   [ D ]"; textSize = 12f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER })'
new_prnd = """val prndRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("P", "R", "N", "D").forEach { g ->
            val gv = TextView(this).apply {
                text = if (g == "P") "[ P ]" else g; textSize = 12f
                setTextColor(if (g == "P") Color.parseColor("#38BDF8") else Color.parseColor("#CBD5E1"))
                typeface = Typeface.DEFAULT_BOLD; setPadding(10, 2, 10, 2)
                setOnClickListener { applyGearChange(g) }
            }
            gearViews[g] = gv; prndRow.addView(gv)
        }
        statusCard.addView(prndRow)"""
s = s.replace(old_prnd, new_prnd)

gear_logic_fn = """
    private fun applyGearChange(g: String) {
        if (currentGear == g) return
        currentGear = g
        gearViews.forEach { (k, tv) ->
            tv.text = if (k == g) "[ $k ]" else k
            tv.setTextColor(if (k == g) Color.parseColor("#38BDF8") else Color.parseColor("#CBD5E1"))
        }
        if (g == "R") {
            speak("وضع الرجوع للخلف، فتح الكاميرا")
            val camIntent = packageManager.getLaunchIntentForPackage("com.byd.avc") ?: packageManager.getLaunchIntentForPackage("com.byd.avm")
            if (camIntent != null) startActivity(camIntent) else sendBroadcast(Intent("com.byd.action.OPEN_CAMERA_360"))
        } else {
            carWeb.evaluateJavascript("setGearScene('$g');", null)
        }
    }
"""
s = s.replace("    private fun glassBg", gear_logic_fn + "\n    private fun glassBg")

# مراقبة تغيير الجير الحقيقي في السيارة كل ثانية
old_clk_end = "handler.postDelayed(this, 1000)"
new_clk_end = """val realG = BydVehicleBridge.getCurrentGear(this@MainActivity)
                if (realG.isNotEmpty() && realG != currentGear) applyGearChange(realG)
                handler.postDelayed(this, 1000)"""
s = s.replace(old_clk_end, new_clk_end)

open(mf, "w").write(s)
print("🚀 تم ربط الجير P/N بصالة العرض الفاخرة، والجير D بالطريق، والجير R بالكاميرا الخلفية بنجاح!")
