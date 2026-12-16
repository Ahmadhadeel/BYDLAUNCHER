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
    var modelKey = "SONG_PLUS"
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

        val horizonY = h * 0.32f; val vanishX = (w * 0.5f) + curveOffset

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

        drawRealBydModel(canvas, w, h)
    }

    private fun drawRealBydModel(canvas: Canvas, w: Float, h: Float) {
        val cx = w * 0.5f; val baseY = h * 0.82f
        val ledColor = if (isGuarding) Color.parseColor("#FACC15") else Color.parseColor("#FF1E1E")

        paint.style = Paint.Style.FILL; paint.color = Color.argb(200, 0, 0, 0)
        canvas.drawOval(RectF(cx - w * 0.28f, baseY - h * 0.02f, cx + w * 0.28f, baseY + h * 0.08f), paint)

        when (modelKey) {
            "SEAL", "SEAL_GT", "QIN_L" -> {
                drawWheels(canvas, w, cx, baseY, w * 0.25f, h * 0.08f)
                val body = Path().apply {
                    moveTo(cx - w * 0.26f, baseY + h * 0.02f); lineTo(cx - w * 0.23f, baseY - h * 0.09f)
                    quadTo(cx - w * 0.14f, baseY - h * 0.17f, cx - w * 0.11f, baseY - h * 0.17f)
                    lineTo(cx + w * 0.11f, baseY - h * 0.17f); quadTo(cx + w * 0.14f, baseY - h * 0.17f, cx + w * 0.23f, baseY - h * 0.09f)
                    lineTo(cx + w * 0.26f, baseY + h * 0.02f); close()
                }
                paint.shader = LinearGradient(0f, baseY - h * 0.17f, 0f, baseY, Color.parseColor("#3F3F46"), Color.parseColor("#09090B"), Shader.TileMode.CLAMP)
                canvas.drawPath(body, paint); paint.shader = null
                if (modelKey == "SEAL_GT") {
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = 5f; paint.color = Color.parseColor("#EF4444")
                    canvas.drawLine(cx - w * 0.18f, baseY - h * 0.11f, cx + w * 0.18f, baseY - h * 0.11f, paint)
                }
                paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#18181B")
                canvas.drawPath(Path().apply { moveTo(cx - w * 0.16f, baseY - h * 0.095f); lineTo(cx - w * 0.10f, baseY - h * 0.155f); lineTo(cx + w * 0.10f, baseY - h * 0.155f); lineTo(cx + w * 0.16f, baseY - h * 0.095f); close() }, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f; paint.color = ledColor
                canvas.drawLine(cx - w * 0.22f, baseY - h * 0.05f, cx + w * 0.22f, baseY - h * 0.05f, paint)
                canvas.drawCircle(cx - w * 0.19f, baseY - h * 0.05f, 6f, paint); canvas.drawCircle(cx + w * 0.19f, baseY - h * 0.05f, 6f, paint)
                paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#DC2626")
                canvas.drawRect(cx - w * 0.15f, baseY + h * 0.005f, cx + w * 0.15f, baseY + h * 0.02f, paint)
            }
            "HAN", "QIN_PLUS", "DESTROYER" -> {
                drawWheels(canvas, w, cx, baseY, w * 0.25f, h * 0.08f)
                val body = Path().apply {
                    moveTo(cx - w * 0.25f, baseY + h * 0.02f); lineTo(cx - w * 0.22f, baseY - h * 0.10f)
                    lineTo(cx - w * 0.13f, baseY - h * 0.18f); lineTo(cx + w * 0.13f, baseY - h * 0.18f)
                    lineTo(cx + w * 0.22f, baseY - h * 0.10f); lineTo(cx + w * 0.25f, baseY + h * 0.02f); close()
                }
                paint.shader = LinearGradient(0f, baseY - h * 0.18f, 0f, baseY, Color.parseColor("#27272A"), Color.parseColor("#09090B"), Shader.TileMode.CLAMP)
                canvas.drawPath(body, paint); paint.shader = null
                paint.color = Color.parseColor("#18181B")
                canvas.drawPath(Path().apply { moveTo(cx - w * 0.16f, baseY - h * 0.105f); lineTo(cx - w * 0.11f, baseY - h * 0.165f); lineTo(cx + w * 0.11f, baseY - h * 0.165f); lineTo(cx + w * 0.16f, baseY - h * 0.105f); close() }, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 7f; paint.color = ledColor
                canvas.drawLine(cx - w * 0.21f, baseY - h * 0.055f, cx + w * 0.21f, baseY - h * 0.055f, paint)
                paint.strokeWidth = 3f
                canvas.drawLine(cx - w * 0.18f, baseY - h * 0.07f, cx - w * 0.14f, baseY - h * 0.04f, paint)
                canvas.drawLine(cx + w * 0.18f, baseY - h * 0.07f, cx + w * 0.14f, baseY - h * 0.04f, paint)
            }
            "OFFROAD" -> {
                drawWheels(canvas, w, cx, baseY, w * 0.24f, h * 0.10f)
                val body = Path().apply {
                    moveTo(cx - w * 0.23f, baseY + h * 0.01f); lineTo(cx - w * 0.22f, baseY - h * 0.14f)
                    lineTo(cx - w * 0.18f, baseY - h * 0.24f); lineTo(cx + w * 0.18f, baseY - h * 0.24f)
                    lineTo(cx + w * 0.22f, baseY - h * 0.14f); lineTo(cx + w * 0.23f, baseY + h * 0.01f); close()
                }
                paint.shader = LinearGradient(0f, baseY - h * 0.24f, 0f, baseY, Color.parseColor("#3F3F46"), Color.parseColor("#09090B"), Shader.TileMode.CLAMP)
                canvas.drawPath(body, paint); paint.shader = null
                paint.color = Color.parseColor("#18181B")
                canvas.drawRect(cx - w * 0.15f, baseY - h * 0.22f, cx + w * 0.15f, baseY - h * 0.14f, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 7f; paint.color = ledColor
                canvas.drawLine(cx - w * 0.20f, baseY - h * 0.18f, cx - w * 0.20f, baseY - h * 0.04f, paint)
                canvas.drawLine(cx + w * 0.20f, baseY - h * 0.18f, cx + w * 0.20f, baseY - h * 0.04f, paint)
                paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#18181B")
                canvas.drawRoundRect(RectF(cx - w * 0.085f, baseY - h * 0.15f, cx + w * 0.085f, baseY - h * 0.01f), 14f, 14f, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f; paint.color = Color.parseColor("#EF4444")
                canvas.drawRoundRect(RectF(cx - w * 0.085f, baseY - h * 0.15f, cx + w * 0.085f, baseY - h * 0.01f), 14f, 14f, paint)
            }
            "COMPACT" -> {
                drawWheels(canvas, w, cx, baseY, w * 0.20f, h * 0.08f)
                val body = Path().apply {
                    moveTo(cx - w * 0.20f, baseY + h * 0.02f); lineTo(cx - w * 0.18f, baseY - h * 0.11f)
                    lineTo(cx - w * 0.13f, baseY - h * 0.20f); lineTo(cx + w * 0.13f, baseY - h * 0.20f)
                    lineTo(cx + w * 0.18f, baseY - h * 0.11f); lineTo(cx + w * 0.20f, baseY + h * 0.02f); close()
                }
                paint.shader = LinearGradient(0f, baseY - h * 0.20f, 0f, baseY, Color.parseColor("#3F3F46"), Color.parseColor("#09090B"), Shader.TileMode.CLAMP)
                canvas.drawPath(body, paint); paint.shader = null
                paint.color = Color.parseColor("#18181B")
                canvas.drawPath(Path().apply { moveTo(cx - w * 0.14f, baseY - h * 0.115f); lineTo(cx - w * 0.11f, baseY - h * 0.185f); lineTo(cx + w * 0.11f, baseY - h * 0.185f); lineTo(cx + w * 0.14f, baseY - h * 0.115f); close() }, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f; paint.color = ledColor
                canvas.drawLine(cx - w * 0.17f, baseY - h * 0.06f, cx + w * 0.17f, baseY - h * 0.06f, paint)
            }
            else -> {
                drawWheels(canvas, w, cx, baseY, w * 0.23f, h * 0.09f)
                val body = Path().apply {
                    moveTo(cx - w * 0.24f, baseY + h * 0.02f); lineTo(cx - w * 0.21f, baseY - h * 0.11f)
                    lineTo(cx - w * 0.15f, baseY - h * 0.21f); lineTo(cx + w * 0.15f, baseY - h * 0.21f)
                    lineTo(cx + w * 0.21f, baseY - h * 0.11f); lineTo(cx + w * 0.24f, baseY + h * 0.02f); close()
                }
                paint.shader = LinearGradient(0f, baseY - h * 0.21f, 0f, baseY, Color.parseColor("#3F3F46"), Color.parseColor("#09090B"), Shader.TileMode.CLAMP)
                canvas.drawPath(body, paint); paint.shader = null
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 5f; paint.color = Color.parseColor("#EF4444")
                canvas.drawLine(cx - w * 0.16f, baseY - h * 0.21f, cx + w * 0.16f, baseY - h * 0.21f, paint)
                paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#18181B")
                canvas.drawPath(Path().apply { moveTo(cx - w * 0.17f, baseY - h * 0.115f); lineTo(cx - w * 0.13f, baseY - h * 0.195f); lineTo(cx + w * 0.13f, baseY - h * 0.195f); lineTo(cx + w * 0.17f, baseY - h * 0.115f); close() }, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 8f; paint.color = ledColor
                canvas.drawLine(cx - w * 0.20f, baseY - h * 0.06f, cx + w * 0.20f, baseY - h * 0.06f, paint)
            }
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawWheels(canvas: Canvas, w: Float, cx: Float, baseY: Float, offsetW: Float, wheelH: Float) {
        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#09090B")
        canvas.drawRoundRect(RectF(cx - offsetW, baseY - wheelH * 0.4f, cx - offsetW + w * 0.065f, baseY + wheelH * 0.6f), 8f, 8f, paint)
        canvas.drawRoundRect(RectF(cx + offsetW - w * 0.065f, baseY - wheelH * 0.4f, cx + offsetW, baseY + wheelH * 0.6f), 8f, 8f, paint)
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

    private val bydModels = listOf(
        "BYD Song Plus DM-i / EV" to "SONG_PLUS", "BYD Seal EV / DM-i" to "SEAL", "BYD Seal 06 GT" to "SEAL_GT",
        "BYD Seal U" to "SONG_PLUS", "BYD Sealion 07" to "SONG_PLUS", "BYD Han EV / DM-i" to "HAN",
        "BYD Tang EV / DM-p" to "SONG_PLUS", "BYD Qin Plus DM-i / EV" to "QIN_PLUS", "BYD Qin L DM-i" to "QIN_L",
        "BYD Yuan Plus (Atto 3)" to "SONG_PLUS", "BYD Yuan Up" to "COMPACT", "BYD Dolphin" to "COMPACT",
        "BYD Seagull" to "COMPACT", "BYD Song Pro DM-i" to "SONG_PLUS", "BYD Song L" to "SONG_PLUS",
        "BYD Destroyer 05" to "DESTROYER", "BYD Frigate 07" to "SONG_PLUS", "BYD Yangwang U8" to "OFFROAD",
        "BYD Fangchengbao Bao 5" to "OFFROAD", "BYD Denza D9" to "OFFROAD"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        val prefs = getSharedPreferences("byd_prefs", Context.MODE_PRIVATE)
        val savedName = prefs.getString("car_name", "BYD Song Plus DM-i / EV") ?: "BYD Song Plus DM-i / EV"
        val savedKey = prefs.getString("car_key", "SONG_PLUS") ?: "SONG_PLUS"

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
        speedDial = RedDialView(this, false).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.32f) }
        val centerBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.36f) }
        road3D = Road3DView(this).apply { modelKey = savedKey; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        statusText = TextView(this).apply { text = "● السحابة: متصل ومؤمّن"; textSize = 13f; setTextColor(Color.parseColor("#EF4444")); gravity = Gravity.CENTER; setPadding(4, 6, 4, 8) }
        centerBox.addView(road3D); centerBox.addView(statusText)
        rpmDial = RedDialView(this, true).apply { value = 0.8f; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.32f) }
        cockpit.addView(speedDial); cockpit.addView(centerBox); cockpit.addView(rpmDial)

        val dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = pillBg("#121216", "#7F1D1D"); setPadding(12, 8, 12, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 96) }
        setupDock(dock)

        root.addView(topBar); root.addView(cockpit); root.addView(dock); setContentView(root)
        startClock(); setupGPS(); startCloudSync()
    }
    private fun showCarSelector() {
        val names = bydModels.map { it.first }.toTypedArray()
        AlertDialog.Builder(this).setTitle("اختر طراز سيارة BYD").setItems(names) { _, which ->
            val (name, key) = bydModels[which]
            carSelectBtn.text = "🚗 $name ▾"; road3D.modelKey = key
            getSharedPreferences("byd_prefs", Context.MODE_PRIVATE).edit().putString("car_name", name).putString("car_key", key).apply()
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
