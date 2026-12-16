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
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class RedDialView(context: Context, private val isRpm: Boolean) : View(context) {
    var value: Float = 0f
        set(v) { field = v; invalidate() }

    private val bgArc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#1C1917") }
    private val valArc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); val size = min(w, h)
        if (size <= 0) return
        val cx = w / 2f; val cy = h / 2f + size * 0.04f; val r = size * 0.38f
        val maxVal = if (isRpm) 8f else 240f

        bgArc.strokeWidth = size * 0.055f; valArc.strokeWidth = size * 0.055f
        valArc.color = if (isRpm) Color.parseColor("#F97316") else Color.parseColor("#EF4444")

        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(rect, 135f, 270f, false, bgArc)
        canvas.drawArc(rect, 135f, (value.coerceIn(0f, maxVal) / maxVal) * 270f, false, valArc)

        val steps = if (isRpm) 16 else 24
        textPaint.textSize = size * 0.045f
        for (i in 0..steps) {
            val deg = 135.0 + (i.toDouble() / steps) * 270.0
            val rad = Math.toRadians(deg)
            val major = if (isRpm) i % 2 == 0 else i % 4 == 0
            val sR = r + size * 0.038f; val eR = r + size * (if (major) 0.068f else 0.05f)
            tickPaint.strokeWidth = size * (if (major) 0.009f else 0.004f)
            tickPaint.color = Color.parseColor("#7F1D1D")
            canvas.drawLine((cx + sR * cos(rad)).toFloat(), (cy + sR * sin(rad)).toFloat(), (cx + eR * cos(rad)).toFloat(), (cy + eR * sin(rad)).toFloat(), tickPaint)
            if (major) {
                val tR = r + size * 0.115f
                textPaint.color = Color.parseColor("#FCA5A5")
                val lbl = if (isRpm) (i / 2).toString() else (i * 10).toString()
                canvas.drawText(lbl, (cx + tR * cos(rad)).toFloat(), (cy + tR * sin(rad)).toFloat() + textPaint.textSize * 0.35f, textPaint)
            }
        }
        textPaint.textSize = size * 0.22f; textPaint.color = Color.WHITE
        canvas.drawText(if (isRpm) String.format(Locale.ENGLISH, "%.1f", value) else value.toInt().toString(), cx, cy + size * 0.06f, textPaint)
        textPaint.textSize = size * 0.06f; textPaint.color = Color.parseColor("#EF4444")
        canvas.drawText(if (isRpm) "RPM x1000" else "KM/H", cx, cy + size * 0.18f, textPaint)
    }
}
class Road3DView(context: Context) : View(context) {
    var speedKmh = 0; var curveOffset = 0f; var isGuarding = false
    var carBitmap: Bitmap? = null
        set(v) { field = v; invalidate() }
    private var roadPhase = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val animHandler = Handler(Looper.getMainLooper())

    init {
        animHandler.post(object : Runnable {
            override fun run() {
                val step = if (speedKmh > 0) (speedKmh * 0.004f).coerceIn(0.015f, 0.14f) else 0.008f
                roadPhase = (roadPhase + step) % 1f
                invalidate()
                animHandler.postDelayed(this, 30)
            }
        })
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val horizonY = h * 0.34f; val vanishX = (w * 0.5f) + curveOffset

        // الطريق ثلاثي الأبعاد
        val roadPath = Path().apply {
            moveTo(w * 0.04f, h); quadTo(w * 0.25f, h * 0.65f, vanishX - w * 0.08f, horizonY)
            lineTo(vanishX + w * 0.08f, horizonY); quadTo(w * 0.75f, h * 0.65f, w * 0.96f, h); close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, horizonY, 0f, h, Color.parseColor("#09090B"), Color.parseColor("#18181B"), Shader.TileMode.CLAMP)
        canvas.drawPath(roadPath, paint); paint.shader = null

        paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f; paint.color = Color.parseColor("#DC2626")
        canvas.drawPath(Path().apply { moveTo(w * 0.04f, h); quadTo(w * 0.25f, h * 0.65f, vanishX - w * 0.08f, horizonY) }, paint)
        canvas.drawPath(Path().apply { moveTo(w * 0.96f, h); quadTo(w * 0.75f, h * 0.65f, vanishX + w * 0.08f, horizonY) }, paint)

        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#F8FAFC")
        for (i in 0..5) {
            val t = ((i + roadPhase) / 6f); val p1 = t * t; val p2 = ((t + 0.08f).coerceAtMost(1f)).let { it * it }
            val y1 = horizonY + p1 * (h - horizonY); val y2 = horizonY + p2 * (h - horizonY)
            val cx1 = vanishX + (w * 0.5f - vanishX) * p1; val cx2 = vanishX + (w * 0.5f - vanishX) * p2
            val hw1 = 2f + p1 * 9f; val hw2 = 2f + p2 * 11f
            canvas.drawPath(Path().apply { moveTo(cx1 - hw1, y1); lineTo(cx1 + hw1, y1); lineTo(cx2 + hw2, y2); lineTo(cx2 - hw2, y2); close() }, paint)
        }

        val cx = w * 0.5f; val baseY = h * 0.84f
        // ظل واقعي تحت السيارة الحقيقية
        paint.style = Paint.Style.FILL; paint.color = Color.argb(210, 0, 0, 0)
        canvas.drawOval(RectF(cx - w * 0.34f, baseY - h * 0.04f, cx + w * 0.34f, baseY + h * 0.07f), paint)

        // رسم صورة السيارة الحقيقية الواقعية
        val bmp = carBitmap
        if (bmp != null) {
            val targetW = w * 0.76f
            val targetH = targetW * (bmp.height.toFloat() / bmp.width.toFloat())
            val bounce = if (speedKmh > 0) sin(roadPhase * Math.PI * 2).toFloat() * 3f else 0f
            val dst = RectF(cx - targetW / 2f, baseY - targetH + bounce, cx + targetW / 2f, baseY + bounce)
            canvas.drawBitmap(bmp, null, dst, paint)
        } else {
            paint.color = Color.parseColor("#FCA5A5"); paint.textSize = 26f; paint.textAlign = Paint.Align.CENTER
            canvas.drawText("جاري تحميل صورة السيارة...", cx, h * 0.65f, paint)
        }
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var speedDial: RedDialView
    private lateinit var rpmDial: RedDialView
    private lateinit var road3D: Road3DView
    private lateinit var clockText: TextView
    private lateinit var weatherText: TextView
    private lateinit var statusText: TextView
    private lateinit var carSelectBtn: TextView
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var lastBearing = -1f; private var lastExecutedCmd = ""; private var weatherFetched = false

    private val wikimedia = "https://" + "upload.wikimedia.org" + "/wikipedia/commons/thumb/"
    private val bydModels = listOf(
        "BYD Song Plus DM-i / EV" to "${wikimedia}5/5e/BYD_Song_Plus_DM-i_002.jpg/640px-BYD_Song_Plus_DM-i_002.jpg",
        "BYD Seal EV / DM-i" to "${wikimedia}3/3a/BYD_Seal_002.jpg/640px-BYD_Seal_002.jpg",
        "BYD Seal 06 GT" to "${wikimedia}9/90/BYD_Seal_06_GT_001.jpg/640px-BYD_Seal_06_GT_001.jpg",
        "BYD Seal U" to "${wikimedia}d/d4/BYD_Seal_U_IAA_2023_1X7A0500.jpg/640px-BYD_Seal_U_IAA_2023_1X7A0500.jpg",
        "BYD Sealion 07" to "${wikimedia}1/1a/BYD_Sealion_07_EV_001.jpg/640px-BYD_Sealion_07_EV_001.jpg",
        "BYD Han EV / DM-i" to "${wikimedia}8/82/BYD_Han_EV_002.jpg/640px-BYD_Han_EV_002.jpg",
        "BYD Tang EV / DM-p" to "${wikimedia}2/29/BYD_Tang_EV_002.jpg/640px-BYD_Tang_EV_002.jpg",
        "BYD Qin Plus DM-i / EV" to "${wikimedia}f/f3/BYD_Qin_Plus_DM-i_002.jpg/640px-BYD_Qin_Plus_DM-i_002.jpg",
        "BYD Qin L DM-i" to "${wikimedia}c/c6/BYD_Qin_L_DM-i_001.jpg/640px-BYD_Qin_L_DM-i_001.jpg",
        "BYD Yuan Plus (Atto 3)" to "${wikimedia}a/a2/BYD_Atto_3_002.jpg/640px-BYD_Atto_3_002.jpg",
        "BYD Yuan Up" to "${wikimedia}0/05/BYD_Yuan_Up_001.jpg/640px-BYD_Yuan_Up_001.jpg",
        "BYD Dolphin" to "${wikimedia}e/e0/BYD_Dolphin_002.jpg/640px-BYD_Dolphin_002.jpg",
        "BYD Seagull" to "${wikimedia}4/4b/BYD_Seagull_002.jpg/640px-BYD_Seagull_002.jpg",
        "BYD Song Pro DM-i" to "${wikimedia}7/7d/BYD_Song_Pro_DM-i_001.jpg/640px-BYD_Song_Pro_DM-i_001.jpg",
        "BYD Song L" to "${wikimedia}6/62/BYD_Song_L_001.jpg/640px-BYD_Song_L_001.jpg",
        "BYD Destroyer 05" to "${wikimedia}2/2c/BYD_Destroyer_05_002.jpg/640px-BYD_Destroyer_05_002.jpg",
        "BYD Frigate 07" to "${wikimedia}b/b3/BYD_Frigate_07_002.jpg/640px-BYD_Frigate_07_002.jpg",
        "BYD Yangwang U8" to "${wikimedia}f/f8/Yangwang_U8_002.jpg/640px-Yangwang_U8_002.jpg",
        "BYD Fangchengbao Bao 5" to "${wikimedia}a/a7/Fangchengbao_Bao_5_001.jpg/640px-Fangchengbao_Bao_5_001.jpg",
        "BYD Denza D9" to "${wikimedia}4/47/Denza_D9_002.jpg/640px-Denza_D9_002.jpg"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        val prefs = getSharedPreferences("byd_prefs", Context.MODE_PRIVATE)
        val savedName = prefs.getString("car_name", bydModels[0].first) ?: bydModels[0].first
        val savedUrl = prefs.getString("car_url", bydModels[0].second) ?: bydModels[0].second

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#050508")); setPadding(20, 14, 20, 14) }
        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(14, 0, 14, 8) }
        clockText = TextView(this).apply { textSize = 26f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        weatherText = TextView(this).apply { text = "  •  🌤️ إربد"; textSize = 18f; setTextColor(Color.parseColor("#EF4444")); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        carSelectBtn = TextView(this).apply {
            text = "🚗 $savedName ▾"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1C1917", "#DC2626"); setPadding(18, 10, 18, 10); setOnClickListener { showCarSelector() }
        }
        topBar.addView(clockText); topBar.addView(weatherText); topBar.addView(carSelectBtn)

        val cockpit = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        speedDial = RedDialView(this, false).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f) }
        val centerBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.40f) }
        road3D = Road3DView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        statusText = TextView(this).apply { text = "● السحابة: متصل ومؤمّن"; textSize = 13f; setTextColor(Color.parseColor("#EF4444")); gravity = Gravity.CENTER; setPadding(4, 6, 4, 8) }
        centerBox.addView(road3D); centerBox.addView(statusText)
        rpmDial = RedDialView(this, true).apply { value = 0.8f; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f) }
        cockpit.addView(speedDial); cockpit.addView(centerBox); cockpit.addView(rpmDial)

        val dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = pillBg("#121216", "#7F1D1D"); setPadding(12, 8, 12, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 96) }
        setupDock(dock)

        root.addView(topBar); root.addView(cockpit); root.addView(dock); setContentView(root)
        loadCarPhoto(savedUrl)
        startClock(); setupGPS(); startCloudSync()
    }
    private fun loadCarPhoto(imgUrl: String) {
        road3D.carBitmap = null
        thread {
            try {
                val conn = URL(imgUrl).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "BYDLauncher/1.0")
                conn.connectTimeout = 6000
                val bmp = BitmapFactory.decodeStream(conn.inputStream)
                if (bmp != null) handler.post { road3D.carBitmap = bmp }
            } catch (e: Exception) {}
        }
    }

    private fun showCarSelector() {
        val names = bydModels.map { it.first }.toTypedArray()
        AlertDialog.Builder(this).setTitle("اختر طراز سيارة BYD الحقيقي").setItems(names) { _, which ->
            val (name, url) = bydModels[which]
            carSelectBtn.text = "🚗 $name ▾"
            loadCarPhoto(url)
            getSharedPreferences("byd_prefs", Context.MODE_PRIVATE).edit().putString("car_name", name).putString("car_url", url).apply()
        }.show()
    }

    private fun setupDock(dock: LinearLayout) {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        val allBtn = TextView(this).apply { text = "⊞ التطبيقات"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; background = pillBg("#991B1B", "#EF4444"); setPadding(18, 10, 18, 10); setOnClickListener { showApps(apps) } }
        dock.addView(allBtn)
        apps.take(6).forEach { info -> dock.addView(ImageView(this).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(68, 68).apply { setMargins(14, 0, 14, 0) }; setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } } }) }
    }

    private fun showApps(apps: List<android.content.pm.ResolveInfo>) {
        val pm = packageManager; val grid = GridView(this).apply { numColumns = 5; verticalSpacing = 18; horizontalSpacing = 14; setPadding(20, 20, 20, 20); setBackgroundColor(Color.parseColor("#09090B")) }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size; override fun getItem(p: Int) = apps[p]; override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, c: View?, parent: ViewGroup?): View {
                val info = apps[p]; val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
                box.addView(ImageView(this@MainActivity).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(76, 76) })
                box.addView(TextView(this@MainActivity).apply { text = info.loadLabel(pm); textSize = 12f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; maxLines = 1 })
                box.setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }; return box
            }
        }
        AlertDialog.Builder(this).setView(grid).show()
    }

    private fun pillBg(fill: String, stroke: String) = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = 22f; setColor(Color.parseColor(fill)); setStroke(2, Color.parseColor(stroke)) }
    private fun startClock() { val tf = SimpleDateFormat("HH:mm", Locale.ENGLISH); handler.post(object : Runnable { override fun run() { clockText.text = tf.format(Date()); handler.postDelayed(this, 1000) } }) }

    private fun startCloudSync() {
        val dbUrl = "https://" + "byd-remote-default-rtdb" + ".firebaseio.com"
        thread {
            while (true) {
                try {
                    val conn = URL("$dbUrl/car/command.json").openConnection() as HttpURLConnection; conn.connectTimeout = 4000
                    val cmd = conn.inputStream.bufferedReader().readText().trim().replace(34.toChar().toString(), "")
                    val post = URL("$dbUrl/car/status.json").openConnection() as HttpURLConnection; post.requestMethod = "PUT"; post.doOutput = true
                    post.outputStream.write(("{\"speed\":" + currentSpeed + ",\"lat\":" + lastLat + ",\"lng\":" + lastLng + ",\"online\":true}").toByteArray()); post.responseCode
                    handler.post {
                        statusText.text = if (cmd != "null" && cmd.isNotEmpty()) "أمر نشط: $cmd" else "● السحابة: متصل ومؤمّن"
                        if (cmd != lastExecutedCmd) {
                            lastExecutedCmd = cmd; road3D.isGuarding = cmd.contains("الحراسة")
                            if (cmd != "null" && cmd.isNotEmpty()) {
                                tts?.speak(cmd, TextToSpeech.QUEUE_FLUSH, null, null)
                                if (cmd.contains("الحراسة")) { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); try { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) } catch (e: Exception) {} }
                            } else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                } catch (e: Exception) {}; Thread.sleep(2500)
            }
        }
    }

    private fun setupGPS() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 101); return }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try { (lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER))?.let { onLocationChanged(it) }; lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, this); lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 500L, 0f, this) } catch (e: Exception) {}
    }

    override fun onLocationChanged(loc: Location) {
        currentSpeed = (loc.speed * 3.6).toInt(); lastLat = loc.latitude; lastLng = loc.longitude
        speedDial.value = currentSpeed.toFloat(); road3D.speedKmh = currentSpeed
        rpmDial.value = if (currentSpeed == 0) 0.8f else (1.2f + (currentSpeed % 45) * 0.12f).coerceAtMost(7.5f)
        if (loc.hasBearing()) {
            if (lastBearing >= 0f) {
                var diff = loc.bearing - lastBearing
                if (diff > 180f) diff -= 360f; if (diff < -180f) diff += 360f
                road3D.curveOffset = (diff * 4.5f).coerceIn(-140f, 140f)
            }
            lastBearing = loc.bearing
        }
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "https://open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { weatherText.text = "  •  🌡️ $temp°C" } } catch (e: Exception) { weatherFetched = false } } }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
