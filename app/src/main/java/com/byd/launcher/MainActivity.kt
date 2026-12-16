package com.byd.launcher

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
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
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class CarVisualView(context: Context) : View(context) {
    var isGuarding = false
        set(value) { field = value; invalidate() }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.parseColor("#38BDF8") }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#1A38BDF8") }
    private val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.parseColor("#334155") }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val accent = if (isGuarding) Color.parseColor("#EF4444") else Color.parseColor("#22D3EE")
        bodyPaint.color = accent
        glowPaint.color = Color.argb(35, Color.red(accent), Color.green(accent), Color.blue(accent))

        // خطوط الطريق المنظورية
        canvas.drawLine(w * 0.15f, h * 0.85f, w * 0.35f, h * 0.45f, roadPaint)
        canvas.drawLine(w * 0.85f, h * 0.85f, w * 0.65f, h * 0.45f, roadPaint)

        // هالة إضاءة تحت السيارة
        canvas.drawOval(RectF(w * 0.22f, h * 0.62f, w * 0.78f, h * 0.78f), glowPaint)

        // هيكل سيارة BYD SUV انسيابي
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.65f)
            lineTo(w * 0.28f, h * 0.50f)
            quadTo(w * 0.38f, h * 0.35f, w * 0.62f, h * 0.35f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.75f, h * 0.65f)
            close()
        }
        canvas.drawPath(path, bodyPaint)

        // مصابيح LED أمامية متصلة (هوية BYD)
        val ledPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 6f; strokeCap = Paint.Cap.ROUND }
        canvas.drawLine(w * 0.30f, h * 0.56f, w * 0.70f, h * 0.56f, ledPaint)
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var speedText: TextView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var weatherText: TextView
    private lateinit var statusText: TextView
    private lateinit var carVisual: CarVisualView
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var lastExecutedCmd = ""; private var weatherFetched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor("#060913"), Color.parseColor("#0F172A"), Color.parseColor("#060913")))
            setPadding(24, 18, 24, 18)
        }

        val cardsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(0, 0, 0, 16) }
        }

        val leftCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = glassCard("#1A1E293B", "#38BDF8"); setPadding(18, 18, 18, 18)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f).apply { setMargins(0, 0, 14, 0) }
        }
        clockText = TextView(this).apply { textSize = 42f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-light", Typeface.BOLD); gravity = Gravity.CENTER }
        dateText = TextView(this).apply { textSize = 14f; setTextColor(Color.parseColor("#94A3B8")); gravity = Gravity.CENTER; setPadding(0, 2, 0, 12) }
        weatherText = TextView(this).apply { text = "🌤️ إربد"; textSize = 18f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 0, 0, 16) }
        speedText = TextView(this).apply { text = "0"; textSize = 68f; setTextColor(Color.parseColor("#22D3EE")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        val kmhLbl = TextView(this).apply { text = "KM/H"; textSize = 13f; setTextColor(Color.parseColor("#64748B")); gravity = Gravity.CENTER }
        leftCard.addView(clockText); leftCard.addView(dateText); leftCard.addView(weatherText); leftCard.addView(speedText); leftCard.addView(kmhLbl)

        val centerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = glassCard("#140F172A", "#334155"); setPadding(16, 16, 16, 16)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.40f).apply { setMargins(0, 0, 14, 0) }
        }
        val titleCar = TextView(this).apply { text = "BYD SONG PLUS • PRO"; textSize = 14f; setTextColor(Color.parseColor("#94A3B8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        carVisual = CarVisualView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        statusText = TextView(this).apply { text = "● السحابة: متصل ومؤمّن"; textSize = 14f; setTextColor(Color.parseColor("#10B981")); gravity = Gravity.CENTER; setPadding(8, 8, 8, 8) }
        centerCard.addView(titleCar); centerCard.addView(carVisual); centerCard.addView(statusText)

        val rightCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = glassCard("#1A1E293B", "#334155"); setPadding(18, 18, 18, 18)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f)
        }
        val mediaTitle = TextView(this).apply { text = "🎵 الوسائط والملاحة"; textSize = 16f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 0, 0, 16) }
        val mediaRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 0, 0, 20) }
        mediaRow.addView(mediaBtn("⏮️", KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        mediaRow.addView(mediaBtn("⏯️", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        mediaRow.addView(mediaBtn("⏭️", KeyEvent.KEYCODE_MEDIA_NEXT))
        val navBtn = quickPill("🗺️ خرائط جوجل", "#0284C7") { packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")?.let { startActivity(it) } }
        val ytBtn = quickPill("▶️ يوتيوب", "#DC2626") { packageManager.getLaunchIntentForPackage("com.google.android.youtube")?.let { startActivity(it) } }
        rightCard.addView(mediaTitle); rightCard.addView(mediaRow); rightCard.addView(navBtn); rightCard.addView(ytBtn)

        cardsRow.addView(leftCard); cardsRow.addView(centerCard); cardsRow.addView(rightCard)

        val dockBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = glassCard("#261E293B", "#475569"); setPadding(16, 10, 16, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 110)
        }
        setupDock(dockBar)
        root.addView(cardsRow); root.addView(dockBar); setContentView(root)
        startClock(); setupGPS(); startCloudSync()
    }
    private fun setupDock(dock: LinearLayout) {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        val allBtn = TextView(this).apply {
            text = "⊞ التطبيقات"; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            background = glassCard("#38BDF8", "#7DD3FC"); setPadding(20, 12, 20, 12)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(8, 0, 16, 0) }
            setOnClickListener { showAllAppsDialog(apps) }
        }
        dock.addView(allBtn)
        apps.take(6).forEach { info ->
            val icon = ImageView(this).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(76, 76).apply { setMargins(14, 0, 14, 0) }; setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } } }
            dock.addView(icon)
        }
    }
    private fun showAllAppsDialog(apps: List<android.content.pm.ResolveInfo>) {
        val pm = packageManager
        val grid = GridView(this).apply { numColumns = 5; verticalSpacing = 20; horizontalSpacing = 16; setPadding(24, 24, 24, 24); setBackgroundColor(Color.parseColor("#0F172A")) }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size; override fun getItem(p: Int) = apps[p]; override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, c: View?, parent: ViewGroup?): View {
                val info = apps[p]; val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                box.addView(ImageView(this@MainActivity).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(80, 80) })
                box.addView(TextView(this@MainActivity).apply { text = info.loadLabel(pm); textSize = 12f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; maxLines = 1 })
                box.setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }; return box
            }
        }
        AlertDialog.Builder(this).setView(grid).show()
    }
    private fun glassCard(fill: String, stroke: String) = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = 28f; setColor(Color.parseColor(fill)); setStroke(2, Color.parseColor(stroke)) }
    private fun mediaBtn(lbl: String, code: Int) = TextView(this).apply { text = lbl; textSize = 24f; setPadding(20, 8, 20, 8); setOnClickListener { val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager; val t = SystemClock.uptimeMillis(); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0)); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0)) } }
    private fun quickPill(title: String, bg: String, action: () -> Unit) = TextView(this).apply { text = title; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; background = glassCard(bg, "#475569"); setPadding(16, 14, 16, 14); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 6) }; setOnClickListener { action() } }
    private fun executeCarCommand(cmd: String) {
        if (cmd == lastExecutedCmd) return; lastExecutedCmd = cmd; carVisual.isGuarding = cmd.contains("الحراسة")
        if (cmd.isEmpty() || cmd == "null") { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); return }
        tts?.speak(cmd, TextToSpeech.QUEUE_FLUSH, null, null)
        if (cmd.contains("الحراسة")) { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); try { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) } catch (e: Exception) {} }
    }
    private fun startCloudSync() {
        val dbUrl = "https://" + "byd-remote-default-rtdb" + ".firebaseio.com"
        thread {
            while (true) {
                try {
                    val conn = URL("$dbUrl/car/command.json").openConnection() as HttpURLConnection; conn.connectTimeout = 4000
                    val cmd = conn.inputStream.bufferedReader().readText().trim().replace(34.toChar().toString(), "")
                    val post = URL("$dbUrl/car/status.json").openConnection() as HttpURLConnection; post.requestMethod = "PUT"; post.doOutput = true
                    post.outputStream.write(("{\"speed\":" + currentSpeed + ",\"lat\":" + lastLat + ",\"lng\":" + lastLng + ",\"online\":true}").toByteArray()); post.responseCode
                    handler.post { statusText.text = if (cmd != "null" && cmd.isNotEmpty()) "أمر نشط: $cmd" else "● السحابة: متصل ومؤمّن"; statusText.setTextColor(Color.parseColor(if (cmd != "null" && cmd.isNotEmpty()) "#22D3EE" else "#10B981")); executeCarCommand(cmd) }
                } catch (e: Exception) {}; Thread.sleep(2500)
            }
        }
    }
    private fun setupGPS() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 101); return }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try { (lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER))?.let { onLocationChanged(it) }; lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this); lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0f, this) } catch (e: Exception) {}
    }
    override fun onLocationChanged(loc: Location) {
        currentSpeed = (loc.speed * 3.6).toInt(); lastLat = loc.latitude; lastLng = loc.longitude; speedText.text = currentSpeed.toString()
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "https://open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { weatherText.text = "🌡️ $temp°C" } } catch (e: Exception) { weatherFetched = false } } }
    }
    private fun startClock() { val tf = SimpleDateFormat("HH:mm", Locale.ENGLISH); val df = SimpleDateFormat("EEEE, d MMM", Locale("ar")); handler.post(object : Runnable { override fun run() { val now = Date(); clockText.text = tf.format(now); dateText.text = df.format(now); handler.postDelayed(this, 1000) } }) }
    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
