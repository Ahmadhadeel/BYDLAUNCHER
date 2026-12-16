code = '''package com.byd.launcher

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class MainActivity : Activity(), LocationListener {
    private lateinit var speedText: TextView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var statusText: TextView
    private lateinit var commandBanner: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val dbUrl = "https://firebaseio.com"
    private var lastLat = 0.0
    private var lastLng = 0.0
    private var currentSpeed = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        val rootLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor("#080B12")); setPadding(32, 24, 32, 24) }
        val leftPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = createCard("#111827", "#1E293B"); setPadding(24, 24, 24, 24); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.38f).apply { setMargins(0, 0, 24, 0) } }
        clockText = TextView(this).apply { textSize = 44f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-light", Typeface.BOLD); gravity = Gravity.CENTER }
        dateText = TextView(this).apply { textSize = 15f; setTextColor(Color.parseColor("#94A3B8")); gravity = Gravity.CENTER; setPadding(0, 0, 0, 20) }
        val speedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = createCard("#0F172A", "#06B6D4"); setPadding(20, 24, 20, 24); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        speedText = TextView(this).apply { text = "0"; textSize = 72f; setTextColor(Color.parseColor("#22D3EE")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        val unitText = TextView(this).apply { text = "KM/H"; textSize = 15f; setTextColor(Color.parseColor("#64748B")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        statusText = TextView(this).apply { text = "● السحابة: جاري الاتصال..."; textSize = 14f; setTextColor(Color.parseColor("#F59E0B")); gravity = Gravity.CENTER; setPadding(0, 20, 0, 8) }
        commandBanner = TextView(this).apply { text = "لا توجد أوامر عن بُعد"; textSize = 14f; setTextColor(Color.parseColor("#38BDF8")); background = createCard("#0F172A", "#334155"); setPadding(12, 12, 12, 12); gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) } }
        speedBox.addView(speedText); speedBox.addView(unitText); leftPanel.addView(clockText); leftPanel.addView(dateText); leftPanel.addView(speedBox); leftPanel.addView(statusText); leftPanel.addView(commandBanner)
        val rightPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = createCard("#111827", "#1E293B"); setPadding(24, 20, 24, 20); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.62f) }
        val appsHeader = TextView(this).apply { text = "التطبيقات والوسائط"; textSize = 18f; setTextColor(Color.parseColor("#E2E8F0")); typeface = Typeface.DEFAULT_BOLD; setPadding(8, 0, 8, 16) }
        val gridView = GridView(this).apply { numColumns = 4; verticalSpacing = 24; horizontalSpacing = 16; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) }
        rightPanel.addView(appsHeader); rightPanel.addView(gridView); rootLayout.addView(leftPanel); rootLayout.addView(rightPanel); setContentView(rootLayout)
        startClock(); loadInstalledApps(gridView); setupGPS(); startCloudSync()
    }

    private fun startCloudSync() {
        thread {
            while (true) {
                try {
                    val conn = URL("$dbUrl/car/command.json").openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"; conn.connectTimeout = 4000
                    val response = conn.inputStream.bufferedReader().readText().trim().replace("\\"", "")
                    val postConn = URL("$dbUrl/car/status.json").openConnection() as HttpURLConnection
                    postConn.requestMethod = "PUT"; postConn.doOutput = true
                    postConn.outputStream.write("""{"speed":$currentSpeed,"lat":$lastLat,"lng":$lastLng,"online":true}""".toByteArray())
                    postConn.responseCode
                    handler.post {
                        statusText.text = "● السحابة: متصل ومؤمّن"; statusText.setTextColor(Color.parseColor("#10B981"))
                        if (response != "null" && response.isNotEmpty()) { commandBanner.text = "أمر مستلم: $response"; commandBanner.setTextColor(Color.parseColor("#22D3EE")) }
                    }
                } catch (e: Exception) { handler.post { statusText.text = "● السحابة: في انتظار الإنترنت"; statusText.setTextColor(Color.parseColor("#EF4444")) } }
                Thread.sleep(3000)
            }
        }
    }
    private fun createCard(fill: String, stroke: String) = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = 28f; setColor(Color.parseColor(fill)); setStroke(2, Color.parseColor(stroke)) }
    private fun startClock() {
        val tf = SimpleDateFormat("HH:mm", Locale.ENGLISH); val df = SimpleDateFormat("EEEE, d MMM yyyy", Locale("ar"))
        handler.post(object : Runnable { override fun run() { val now = Date(); clockText.text = tf.format(now); dateText.text = df.format(now); handler.postDelayed(this, 1000) } })
    }
    private fun loadInstalledApps(gridView: GridView) {
        val pm = packageManager; val appsList = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        gridView.adapter = object : BaseAdapter() {
            override fun getCount() = appsList.size; override fun getItem(p: Int) = appsList[p]; override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, c: View?, parent: ViewGroup?): View {
                val info = appsList[p]
                val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(8, 12, 8, 12); background = createCard("#1E293B", "#334155") }
                box.addView(ImageView(this@MainActivity).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(90, 90) })
                box.addView(TextView(this@MainActivity).apply { text = info.loadLabel(pm); textSize = 13f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; maxLines = 1; setPadding(4, 10, 4, 0) })
                box.setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }
                return box
            }
        }
    }
    private fun setupGPS() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101); return }
        try { (getSystemService(Context.LOCATION_SERVICE) as LocationManager).requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, this) } catch (e: Exception) {}
    }
    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onLocationChanged(loc: Location) { currentSpeed = (loc.speed * 3.6).toInt(); lastLat = loc.latitude; lastLng = loc.longitude; speedText.text = currentSpeed.toString() }
    override fun onBackPressed() {}
}
'''
open("app/src/main/java/com/byd/launcher/MainActivity.kt", "w").write(code)
print("✅ تم كتابة الكود بنجاح!")
