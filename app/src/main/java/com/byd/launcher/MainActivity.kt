package com.byd.launcher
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
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class MainActivity : Activity(), LocationListener {
    private lateinit var speedText: TextView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var weatherText: TextView
    private lateinit var statusText: TextView
    private lateinit var leftPanel: LinearLayout
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0
    private var lastLng = 0.0
    private var currentSpeed = 0
    private var lastExecutedCmd = ""
    private var weatherFetched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        tts = TextToSpeech(this) { status -> if (status == TextToSpeech.SUCCESS) { tts?.language = Locale("ar") } }
        val rootLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor("#080B12")); setPadding(28, 20, 28, 20) }
        leftPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = createCard("#111827", "#1E293B"); setPadding(20, 18, 20, 18); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.38f).apply { setMargins(0, 0, 20, 0) } }
        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        clockText = TextView(this).apply { textSize = 38f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-light", Typeface.BOLD); gravity = Gravity.CENTER; setPadding(0, 0, 16, 0) }
        weatherText = TextView(this).apply { text = "🌤️ إربد"; textSize = 18f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; background = createCard("#0F172A", "#1E293B"); setPadding(14, 8, 14, 8) }
        topRow.addView(clockText); topRow.addView(weatherText)
        dateText = TextView(this).apply { textSize = 14f; setTextColor(Color.parseColor("#94A3B8")); gravity = Gravity.CENTER; setPadding(0, 4, 0, 14) }
        val speedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = createCard("#0F172A", "#06B6D4"); setPadding(16, 16, 16, 16); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        speedText = TextView(this).apply { text = "0"; textSize = 64f; setTextColor(Color.parseColor("#22D3EE")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        val unitText = TextView(this).apply { text = "KM/H"; textSize = 13f; setTextColor(Color.parseColor("#64748B")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        speedBox.addView(speedText); speedBox.addView(unitText)
        val mediaBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = createCard("#0F172A", "#334155"); setPadding(10, 10, 10, 10); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 14, 0, 10) } }
        mediaBox.addView(createMediaBtn("⏮️", KeyEvent.KEYCODE_MEDIA_PREVIOUS)); mediaBox.addView(createMediaBtn("⏯️", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)); mediaBox.addView(createMediaBtn("⏭️", KeyEvent.KEYCODE_MEDIA_NEXT))
        statusText = TextView(this).apply { text = "● السحابة: جاري الاتصال..."; textSize = 13f; setTextColor(Color.parseColor("#F59E0B")); gravity = Gravity.CENTER }
        leftPanel.addView(topRow); leftPanel.addView(dateText); leftPanel.addView(speedBox); leftPanel.addView(mediaBox); leftPanel.addView(statusText)
        val rightPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = createCard("#111827", "#1E293B"); setPadding(20, 18, 20, 18); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.62f) }
        val dockRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 0, 0, 14) }
        dockRow.addView(createQuickBtn("🗺️ الخرائط", "#0284C7") { packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")?.let { startActivity(it) } })
        dockRow.addView(createQuickBtn("▶️ يوتيوب", "#DC2626") { packageManager.getLaunchIntentForPackage("com.google.android.youtube")?.let { startActivity(it) } })
        dockRow.addView(createQuickBtn("⚙️ الإعدادات", "#475569") { startActivity(Intent(Settings.ACTION_SETTINGS)) })
        val gridView = GridView(this).apply { numColumns = 4; verticalSpacing = 18; horizontalSpacing = 14; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT) }
        rightPanel.addView(dockRow); rightPanel.addView(gridView); rootLayout.addView(leftPanel); rootLayout.addView(rightPanel); setContentView(rootLayout)
        startClock(); loadInstalledApps(gridView); setupGPS(); startCloudSync()
    }
    private fun executeCarCommand(cmd: String) {
        if (cmd == lastExecutedCmd) return
        lastExecutedCmd = cmd
        if (cmd.isEmpty() || cmd == "null") { leftPanel.background = createCard("#111827", "#1E293B"); window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); return }
        tts?.speak(cmd, TextToSpeech.QUEUE_FLUSH, null, null)
        when {
            cmd.contains("الحراسة") -> { leftPanel.background = createCard("#2D0A0A", "#EF4444"); window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); try { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) } catch (e: Exception) {} }
            cmd.contains("التكييف") -> { leftPanel.background = createCard("#082F49", "#38BDF8"); sendBroadcast(Intent("com.byd.action.AC_ON")) }
            cmd.contains("قفل") -> { leftPanel.background = createCard("#064E3B", "#10B981"); sendBroadcast(Intent("com.byd.action.LOCK_DOORS")) }
            cmd.contains("تنبيه") -> { leftPanel.background = createCard("#451A03", "#F59E0B"); sendBroadcast(Intent("com.byd.action.HORN_FLASH")) }
        }
    }
    private fun startCloudSync() {
        val dbUrl = "https://" + "byd-remote-default-rtdb" + ".firebaseio.com"
        thread {
            while (true) {
                try {
                    val conn = URL("$dbUrl/car/command.json").openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"; conn.connectTimeout = 4000
                    val cmd = conn.inputStream.bufferedReader().readText().trim().replace(34.toChar().toString(), "")
                    val post = URL("$dbUrl/car/status.json").openConnection() as HttpURLConnection
                    post.requestMethod = "PUT"; post.doOutput = true
                    post.outputStream.write(("{\"speed\":" + currentSpeed + ",\"lat\":" + lastLat + ",\"lng\":" + lastLng + ",\"online\":true}").toByteArray())
                    post.responseCode
                    handler.post {
                        statusText.text = "● السحابة: متصل ومؤمّن"; statusText.setTextColor(Color.parseColor("#10B981"))
                        if (cmd != "null" && cmd.isNotEmpty()) { statusText.text = "أمر نشط: $cmd"; statusText.setTextColor(Color.parseColor("#22D3EE")) }
                        executeCarCommand(cmd)
                    }
                } catch (e: Exception) { handler.post { statusText.text = "● السحابة: في انتظار الإنترنت"; statusText.setTextColor(Color.parseColor("#EF4444")) } }
                Thread.sleep(2500)
            }
        }
    }
    private fun setupGPS() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 101); return }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            val lastLoc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (lastLoc != null) onLocationChanged(lastLoc)
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this)
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0f, this)
        } catch (e: Exception) {}
    }
    override fun onLocationChanged(loc: Location) { currentSpeed = (loc.speed * 3.6).toInt(); lastLat = loc.latitude; lastLng = loc.longitude; speedText.text = currentSpeed.toString(); fetchWeather() }
    private fun fetchWeather() {
        if (weatherFetched || lastLat == 0.0) return
        weatherFetched = true
        thread {
            try {
                val wUrl = "https://" + "https://open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"
                val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt()
                handler.post { weatherText.text = "🌡️ $temp°C" }
            } catch (e: Exception) { weatherFetched = false }
        }
    }
    private fun createMediaBtn(label: String, keyCode: Int) = TextView(this).apply { text = label; textSize = 22f; gravity = Gravity.CENTER; setPadding(24, 6, 24, 6); setOnClickListener { val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager; val t = SystemClock.uptimeMillis(); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0)); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0)) } }
    private fun createQuickBtn(title: String, colorHex: String, onClick: () -> Unit) = TextView(this).apply { text = title; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; background = createCard(colorHex, "#334155"); setPadding(16, 14, 16, 14); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(6, 0, 6, 0) }; setOnClickListener { onClick() } }
    private fun createCard(fillHex: String, strokeHex: String) = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = 24f; setColor(Color.parseColor(fillHex)); setStroke(2, Color.parseColor(strokeHex)) }
    private fun startClock() { val tf = SimpleDateFormat("HH:mm", Locale.ENGLISH); val df = SimpleDateFormat("EEEE, d MMM", Locale("ar")); handler.post(object : Runnable { override fun run() { val now = Date(); clockText.text = tf.format(now); dateText.text = df.format(now); handler.postDelayed(this, 1000) } }) }
    private fun loadInstalledApps(gridView: GridView) {
        val pm = packageManager; val appsList = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        gridView.adapter = object : BaseAdapter() {
            override fun getCount() = appsList.size; override fun getItem(pos: Int) = appsList[pos]; override fun getItemId(pos: Int) = pos.toLong()
            override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
                val info = appsList[pos]
                val item = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(8, 10, 8, 10); background = createCard("#1E293B", "#334155") }
                item.addView(ImageView(this@MainActivity).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(80, 80) })
                item.addView(TextView(this@MainActivity).apply { text = info.loadLabel(pm); textSize = 12f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; maxLines = 1; setPadding(4, 8, 4, 0) })
                item.setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }
                return item
            }
        }
    }
    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
