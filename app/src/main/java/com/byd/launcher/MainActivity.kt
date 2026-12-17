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
import android.webkit.WebView
import android.webkit.WebSettings
import android.webkit.JavascriptInterface
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin


class TpmsVisualView(context: Context) : View(context) {
    var pressures = floatArrayOf(2.5f, 2.5f, 2.5f, 2.5f)
        set(v) { field = v; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f
        val bodyW = h * 0.24f; val bodyH = h * 0.42f

        // 1. محاور العجلات والإطارات الأربعة العريضة
        val frontY = cy - bodyH * 0.56f; val rearY = cy + bodyH * 0.56f
        val axleX = bodyW * 1.18f
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.parseColor("#334155")
        canvas.drawLine(cx - axleX, frontY, cx + axleX, frontY, paint)
        canvas.drawLine(cx - axleX, rearY, cx + axleX, rearY, paint)

        val wheelW = bodyW * 0.32f; val wheelH = bodyH * 0.34f
        val positions = listOf(
            Triple(cx - axleX, frontY, 0), Triple(cx + axleX, frontY, 1),
            Triple(cx - axleX, rearY, 2),  Triple(cx + axleX, rearY, 3)
        )

        txtPaint.textSize = (h * 0.135f).coerceIn(18f, 28f)
        for ((wx, wy, idx) in positions) {
            val pVal = pressures[idx]
            val isOk = pVal >= 2.1f
            val color = if (isOk) Color.parseColor("#10B981") else Color.parseColor("#EF4444")

            paint.style = Paint.Style.FILL; paint.color = color
            canvas.drawRoundRect(RectF(wx - wheelW / 2f, wy - wheelH / 2f, wx + wheelW / 2f, wy + wheelH / 2f), 7f, 7f, paint)

            val isLeft = idx % 2 == 0
            val tx = if (isLeft) wx - bodyW * 1.15f else wx + bodyW * 1.15f
            txtPaint.color = color
            canvas.drawText(String.format(Locale.ENGLISH, "%.1f", pVal), tx, wy + txtPaint.textSize * 0.35f, txtPaint)
        }

        // 2. هيكل BYD Seal U الانسيابي من الأعلى (Top-Down Aerodynamic Silhouette)
        val carPath = Path().apply {
            moveTo(cx - bodyW * 0.65f, cy - bodyH)
            quadTo(cx, cy - bodyH * 1.15f, cx + bodyW * 0.65f, cy - bodyH) // مقدمة منحنية
            quadTo(cx + bodyW * 1.05f, cy - bodyH * 0.45f, cx + bodyW * 0.98f, cy) // رفرف أمامي
            quadTo(cx + bodyW * 1.05f, cy + bodyH * 0.55f, cx + bodyW * 0.78f, cy + bodyH * 0.96f) // رفرف خلفي
            quadTo(cx, cy + bodyH * 1.06f, cx - bodyW * 0.78f, cy + bodyH * 0.96f) // مؤخرة انسيابية
            quadTo(cx - bodyW * 1.05f, cy + bodyH * 0.55f, cx - bodyW * 0.98f, cy)
            quadTo(cx - bodyW * 1.05f, cy - bodyH * 0.45f, cx - bodyW * 0.65f, cy - bodyH)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(cx - bodyW, cy - bodyH, cx + bodyW, cy + bodyH, Color.parseColor("#334155"), Color.parseColor("#0F172A"), Shader.TileMode.CLAMP)
        canvas.drawPath(carPath, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.5f; paint.color = Color.parseColor("#EF4444")
        canvas.drawPath(carPath, paint)

        // 3. المرايا الجانبية
        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#475569")
        canvas.drawOval(RectF(cx - bodyW * 1.22f, cy - bodyH * 0.35f, cx - bodyW * 0.92f, cy - bodyH * 0.22f), paint)
        canvas.drawOval(RectF(cx + bodyW * 0.92f, cy - bodyH * 0.35f, cx + bodyW * 1.22f, cy - bodyH * 0.22f), paint)

        // 4. الزجاج الأمامي والسقف البانورامي والزجاج الخلفي
        val glassPath = Path().apply {
            moveTo(cx - bodyW * 0.58f, cy - bodyH * 0.42f)
            quadTo(cx, cy - bodyH * 0.55f, cx + bodyW * 0.58f, cy - bodyH * 0.42f)
            lineTo(cx + bodyW * 0.54f, cy + bodyH * 0.68f)
            quadTo(cx, cy + bodyH * 0.78f, cx - bodyW * 0.54f, cy + bodyH * 0.68f)
            close()
        }
        paint.color = Color.parseColor("#090D16")
        canvas.drawPath(glassPath, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f; paint.color = Color.parseColor("#38BDF8")
        canvas.drawPath(glassPath, paint)

        // 5. إضاءة LED الأمامية والخلفية
        paint.strokeWidth = 4f; paint.color = Color.WHITE
        canvas.drawLine(cx - bodyW * 0.62f, cy - bodyH * 0.96f, cx - bodyW * 0.28f, cy - bodyH * 1.02f, paint)
        canvas.drawLine(cx + bodyW * 0.28f, cy - bodyH * 1.02f, cx + bodyW * 0.62f, cy - bodyH * 0.96f, paint)

        paint.color = Color.parseColor("#FF1E1E")
        canvas.drawLine(cx - bodyW * 0.68f, cy + bodyH * 0.95f, cx + bodyW * 0.68f, cy + bodyH * 0.95f, paint)
    }
}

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
        val cx = w / 2f; val cy = h / 2f + size * 0.04f; val r = size * 0.34f
        val maxVal = if (isRpm) 8f else 240f
        bgArc.strokeWidth = size * 0.055f; valArc.strokeWidth = size * 0.055f
        valArc.color = if (isRpm) Color.parseColor("#F97316") else Color.parseColor("#EF4444")
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(rect, 135f, 270f, false, bgArc)
        canvas.drawArc(rect, 135f, (value.coerceIn(0f, maxVal) / maxVal) * 270f, false, valArc)
        val steps = if (isRpm) 16 else 24
        textPaint.textSize = size * 0.045f
        for (i in 0..steps) {
            val deg = 135.0 + (i.toDouble() / steps) * 270.0; val rad = Math.toRadians(deg)
            val major = if (isRpm) i % 2 == 0 else i % 4 == 0
            val sR = r + size * 0.038f; val eR = r + size * (if (major) 0.068f else 0.05f)
            tickPaint.strokeWidth = size * (if (major) 0.009f else 0.004f); tickPaint.color = Color.parseColor("#7F1D1D")
            canvas.drawLine((cx + sR * cos(rad)).toFloat(), (cy + sR * sin(rad)).toFloat(), (cx + eR * cos(rad)).toFloat(), (cy + eR * sin(rad)).toFloat(), tickPaint)
            if (major) {
                val tR = r + size * 0.105f; textPaint.color = Color.parseColor("#FCA5A5")
                canvas.drawText(if (isRpm) (i / 2).toString() else (i * 10).toString(), (cx + tR * cos(rad)).toFloat(), (cy + tR * sin(rad)).toFloat() + textPaint.textSize * 0.35f, textPaint)
            }
        }
        textPaint.textSize = size * 0.22f; textPaint.color = Color.WHITE
        canvas.drawText(if (isRpm) String.format(Locale.ENGLISH, "%.1f", value) else value.toInt().toString(), cx, cy + size * 0.06f, textPaint)
        textPaint.textSize = size * 0.06f; textPaint.color = Color.parseColor("#EF4444")
        canvas.drawText(if (isRpm) "RPM x1000" else "KM/H", cx, cy + size * 0.18f, textPaint)
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var speedDial: RedDialView
    private lateinit var batPercentText: TextView
    private lateinit var rangeText: TextView
    private lateinit var powerKwText: TextView
    private lateinit var tripDistText: TextView
    private lateinit var avgConsText: TextView
    private lateinit var batBarFill: View
    private var tripKm = 0.0
    private var lastLoc: Location? = null
    private var batPct = 88
    private var cabinTemp = 22
    private var outsideTempStr = "--°C"
    private lateinit var envInfoText: TextView
    private lateinit var compassText: TextView
    private lateinit var cabinTempText: TextView
    private var acPower = true
    private var acAuto = true
    private var fanLevel = 3
    private var airModeIdx = 0
    private val fanBars = mutableListOf<View>()
    private val modeBtns = mutableListOf<TextView>()
    private var frontDefrost = false
    private var rearMirrorHeat = false
    private var airRecirc = true
    private var driverSeatState = 0 // 0=Off, 1=Cool, 2=Heat
    private var passSeatState = 0
    private var steeringHeat = false
    private lateinit var carWeb: WebView
    private var winOpen = false; private var doorsOpen = false; private var lightsOn = false
    private lateinit var clockText: TextView
    private lateinit var weatherText: TextView
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var lastExecutedCmd = ""; private var weatherFetched = false
    private var acOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#050508")); setPadding(18, 12, 18, 12) }

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(14, 0, 14, 6) }
        clockText = TextView(this).apply { textSize = 26f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        weatherText = TextView(this).apply {
            text = "  •  🌍 خارجي: --°C  |  🏠 داخلي: 22°C"
            textSize = 14f; setTextColor(Color.parseColor("#F8FAFC")); typeface = Typeface.DEFAULT_BOLD
            setPadding(12, 0, 12, 0)
        }
        envInfoText = TextView(this).apply {
            text = "🍃 PM2.5: 12 (ممتاز)"
            textSize = 13f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        compassText = TextView(this).apply {
            text = "🧭 شمال (N) 0°"
            textSize = 13f; setTextColor(Color.parseColor("#FCA5A5")); typeface = Typeface.DEFAULT_BOLD
            background = pillBg("#1C1917", "#DC2626"); setPadding(14, 7, 14, 7)
        }
        topBar.addView(clockText); topBar.addView(weatherText); topBar.addView(envInfoText); topBar.addView(compassText)

        val cockpit = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        val leftColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f)
        }
        speedDial = RedDialView(this, false).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.50f)
        }

        // صندوق وحدة التكييف الفاخرة
        val hvacBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#11141D"), Color.parseColor("#080A0F"))).apply {
                cornerRadius = 26f; setStroke(1, Color.parseColor("#2A3241"))
            }
            setPadding(12, 10, 12, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.52f).apply { setMargins(0, 6, 0, 0) }
        }

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(2, 2, 2, 6) }
        val acBtn = cleanPill("A/C", true, "#0284C7") { b -> acPower = !acPower; setCleanStyle(b, acPower, "#0284C7"); triggerAction(if (acPower) "تشغيل التكييف" else "إطفاء التكييف") }
        val autoBtn = cleanPill("AUTO", true, "#10B981") { b -> acAuto = !acAuto; setCleanStyle(b, acAuto, "#10B981"); triggerAction(if (acAuto) "وضع التكييف التلقائي" else "وضع التكييف اليدوي") }

        val tempPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = 20f; setColor(Color.parseColor("#05070B")); setStroke(1, Color.parseColor("#1E293B")) }
            setPadding(6, 2, 6, 2)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.9f).apply { setMargins(6, 0, 6, 0) }
        }
        val mBtn = TextView(this).apply { text = "−"; textSize = 18f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(14, 2, 14, 2); setOnClickListener { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); updateClimateUI() } }
        cabinTempText = TextView(this).apply { text = "${cabinTemp}°"; textSize = 22f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.create("sans-serif-light", Typeface.BOLD); gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val pBtn = TextView(this).apply { text = "+"; textSize = 18f; setTextColor(Color.parseColor("#EF4444")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(14, 2, 14, 2); setOnClickListener { cabinTemp = (cabinTemp + 1).coerceAtMost(30); updateClimateUI() } }
        tempPill.addView(mBtn); tempPill.addView(cabinTempText); tempPill.addView(pBtn)
        row1.addView(acBtn); row1.addView(tempPill); row1.addView(autoBtn)

        val rowGlass = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 2, 0, 6) }
        val frontGlassBtn = cleanPill("الزجاج الأمامي", false, "#F59E0B") { b -> frontDefrost = !frontDefrost; setCleanStyle(b, frontDefrost, "#F59E0B"); triggerAction(if (frontDefrost) "تشغيل إزالة ضباب الزجاج الأمامي" else "إيقاف تدفئة الزجاج الأمامي") }
        val rearMirrorBtn = cleanPill("الخلفي + المرايا", false, "#F59E0B") { b -> rearMirrorHeat = !rearMirrorHeat; setCleanStyle(b, rearMirrorHeat, "#F59E0B"); triggerAction(if (rearMirrorHeat) "تشغيل تدفئة الزجاج الخلفي والمرايا" else "إيقاف تدفئة الزجاج الخلفي والمرايا") }
        val loopBtn = cleanPill("تدوير داخلي", true, "#0284C7") { b -> airRecirc = !airRecirc; setCleanStyle(b, airRecirc, "#0284C7"); triggerAction(if (airRecirc) "تفعيل تدوير الهواء الداخلي" else "فتح تهوية الهواء الخارجي") }
        rowGlass.addView(frontGlassBtn); rowGlass.addView(rearMirrorBtn); rowGlass.addView(loopBtn)

        val rowFan = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(4, 2, 4, 6) }
        val fanDown = TextView(this).apply { text = "FAN −"; textSize = 10f; setTextColor(Color.parseColor("#94A3B8")); typeface = Typeface.DEFAULT_BOLD; setPadding(8, 4, 8, 4); setOnClickListener { fanLevel = (fanLevel - 1).coerceAtLeast(1); updateFanBars(); triggerAction("سرعة المروحة $fanLevel") } }
        val barsContainer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, 8, 1f).apply { setMargins(6, 0, 6, 0) } }
        fanBars.clear()
        for (i in 1..7) {
            val bar = View(this).apply { background = GradientDrawable().apply { cornerRadius = 6f; setColor(Color.parseColor(if (i <= fanLevel) "#38BDF8" else "#1E293B")) }; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(2, 0, 2, 0) } }
            fanBars.add(bar); barsContainer.addView(bar)
        }
        val fanUp = TextView(this).apply { text = "FAN +"; textSize = 10f; setTextColor(Color.parseColor("#94A3B8")); typeface = Typeface.DEFAULT_BOLD; setPadding(8, 4, 8, 4); setOnClickListener { fanLevel = (fanLevel + 1).coerceAtMost(7); updateFanBars(); triggerAction("سرعة المروحة $fanLevel") } }
        rowFan.addView(fanDown); rowFan.addView(barsContainer); rowFan.addView(fanUp)

        val rowSeats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val drvSeatBtn = cleanPill("مقعد السائق", false, "#0284C7") { b -> driverSeatState = (driverSeatState + 1) % 3; val (lbl, col, act) = when (driverSeatState) { 1 -> Triple("تبريد السائق", "#0284C7", "تشغيل تبريد مقعد السائق"); 2 -> Triple("تدفئة السائق", "#DC2626", "تشغيل تدفئة مقعد السائق"); else -> Triple("مقعد السائق", "#161B26", "إيقاف مقعد السائق") }; b.text = lbl; setCleanStyle(b, driverSeatState != 0, col); triggerAction(act) }
        val steerBtn = cleanPill("تدفئة المقود", false, "#DC2626") { b -> steeringHeat = !steeringHeat; setCleanStyle(b, steeringHeat, "#DC2626"); triggerAction(if (steeringHeat) "تشغيل تدفئة المقود" else "إيقاف تدفئة المقود") }
        val pasSeatBtn = cleanPill("مقعد الراكب", false, "#0284C7") { b -> passSeatState = (passSeatState + 1) % 3; val (lbl, col, act) = when (passSeatState) { 1 -> Triple("تبريد الراكب", "#0284C7", "تشغيل تبريد مقعد الراكب"); 2 -> Triple("تدفئة الراكب", "#DC2626", "تشغيل تدفئة مقعد الراكب"); else -> Triple("مقعد الراكب", "#161B26", "إيقاف مقعد الراكب") }; b.text = lbl; setCleanStyle(b, passSeatState != 0, col); triggerAction(act) }
        rowSeats.addView(drvSeatBtn); rowSeats.addView(steerBtn); rowSeats.addView(pasSeatBtn)

        hvacBox.addView(row1); hvacBox.addView(rowGlass); hvacBox.addView(rowFan); hvacBox.addView(rowSeats)
        leftColumn.addView(speedDial); leftColumn.addView(hvacBox)

        val centerBox = RelativeLayout(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.40f) }
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        carWeb = WebView(this).apply {
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.parseColor("#050508"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            addJavascriptInterface(object {
                @JavascriptInterface
                fun onPartTouched(part: String) { handler.post { showPartControlMenu(part) } }
            }, "AndroidBridge")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    return assetLoader.shouldInterceptRequest(request.url)
                }
            }
            loadUrl("https://" + "appassets.androidplatform.net" + "/assets/car3d.html")
        }
        centerBox.addView(carWeb)

        val hudBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = pillBg("#CC121216", "#EF4444"); setPadding(10, 8, 10, 8)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); addRule(RelativeLayout.CENTER_HORIZONTAL); setMargins(0, 0, 0, 10)
            }
        }
        hudBar.addView(createHudToggle("🪟 مغلقة") { btn -> winOpen = !winOpen; sync3D(); updateBtn(btn, winOpen, "🪟 مفتوحة", "🪟 مغلقة"); triggerAction(if (winOpen) "فتح النوافذ" else "إغلاق النوافذ") })
        hudBar.addView(createHudToggle("🔒 مقفل") { btn -> doorsOpen = !doorsOpen; sync3D(); updateBtn(btn, doorsOpen, "🔓 مفتوحة", "🔒 مقفل"); triggerAction(if (doorsOpen) "فتح الأبواب" else "قفل الأبواب") })
        hudBar.addView(createHudToggle("💡 مطفأة") { btn -> lightsOn = !lightsOn; sync3D(); updateBtn(btn, lightsOn, "💡 مضاءة", "💡 مطفأة"); triggerAction(if (lightsOn) "تشغيل المصابيح" else "إطفاء المصابيح") })
        hudBar.addView(createHudToggle("❄️ التكييف") { btn -> acOn = !acOn; updateBtn(btn, acOn, "❄️ يعمل", "❄️ متوقف"); triggerAction(if (acOn) "تشغيل التكييف" else "إيقاف التكييف") })
        centerBox.addView(hudBar)

        val evPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg("#CC111827", "#EF4444")
            setPadding(16, 14, 16, 14)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.30f)
        }

        val evHeader = TextView(this).apply {
            text = "⚡ طاقة البطارية والرحلة"
            textSize = 14f; setTextColor(Color.parseColor("#FCA5A5")); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 10)
        }

        // صف نسبة البطارية والمدى المتبقي
        val batRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        batPercentText = TextView(this).apply {
            text = "$batPct%"; textSize = 28f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        rangeText = TextView(this).apply {
            text = "${(batPct * 5.2).toInt()} KM"; textSize = 18f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        }
        batRow.addView(batPercentText); batRow.addView(rangeText)

        // شريط البطارية البصري
        val batBarBg = FrameLayout(this).apply {
            background = pillBg("#1E293B", "#334155")
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 16).apply { setMargins(0, 6, 0, 12) }
        }
        batBarFill = View(this).apply {
            background = pillBg("#10B981", "#34D399")
            layoutParams = FrameLayout.LayoutParams((220 * (batPct / 100f)).toInt(), ViewGroup.LayoutParams.MATCH_PARENT)
        }
        batBarBg.addView(batBarFill)

        // صندوق استهلاك الطاقة اللحظي (kW)
        val powerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = pillBg("#090D16", "#334155"); setPadding(10, 10, 10, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
        }
        val pwrLbl = TextView(this).apply { text = "الاستهلاك اللحظي (POWER)"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) }
        powerKwText = TextView(this).apply { text = "0.0 kW"; textSize = 24f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }
        powerBox.addView(pwrLbl); powerBox.addView(powerKwText)

        // صندوق مسافة الرحلة ومتوسط الاستهلاك
        val tripBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = pillBg("#090D16", "#334155"); setPadding(8, 8, 8, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val tripHeaderRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        tripDistText = TextView(this).apply {
            text = "الرحلة: 0.0 KM"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val resetBtn = TextView(this).apply {
            text = "↺ تصفير"; textSize = 11f; setTextColor(Color.parseColor("#FCA5A5"))
            background = pillBg("#1C1917", "#7F1D1D"); setPadding(10, 4, 10, 4)
            setOnClickListener { tripKm = 0.0; tripDistText.text = "الرحلة: 0.0 KM"; triggerAction("تم تصفير بيانات الرحلة") }
        }
        tripHeaderRow.addView(tripDistText); tripHeaderRow.addView(resetBtn)

        avgConsText = TextView(this).apply {
            text = "المعدل: 14.2 kWh  •  ضغط الإطارات (BAR)"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER; setPadding(0, 2, 0, 2)
        }
        val tpmsView = TpmsVisualView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        tripBox.addView(tripHeaderRow); tripBox.addView(avgConsText); tripBox.addView(tpmsView)

        evPanel.addView(evHeader); evPanel.addView(batRow); evPanel.addView(batBarBg); evPanel.addView(powerBox); evPanel.addView(tripBox)
        cockpit.addView(leftColumn); cockpit.addView(centerBox); cockpit.addView(evPanel)

        val dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = pillBg("#121216", "#7F1D1D"); setPadding(12, 8, 12, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 90) }
        setupDock(dock)

        root.addView(topBar); root.addView(cockpit); root.addView(dock); setContentView(root)
        startClock(); setupGPS(); startCloudSync()
    }


    private fun showPartControlMenu(part: String) {
        when (part) {
            "ROOF" -> {
                val opts = arrayOf("☀️ فتح الستارة البانورامية", "🌑 إغلاق الستارة البانورامية", "🪟 فتح فتحة السقف بالكامل", "🔒 إغلاق فتحة السقف", "💨 تهوية فتحة السقف (Tilt)")
                AlertDialog.Builder(this).setTitle("التحكم بالسقف البانورامي والستارة").setItems(opts) { _, w ->
                    val lvl = when (w) { 2 -> 2; 0, 4 -> 1; else -> 0 }
                    carWeb.evaluateJavascript("setSunroofState($lvl);", null)
                    triggerAction(opts[w])
                }.show()
            }
            "TRUNK" -> {
                val opts = arrayOf("📦 فتح الصندوق الخلفي بالكامل", "🔒 إغلاق الصندوق الخلفي", "📐 فتح الصندوق الخلفي جزئياً (50%)")
                AlertDialog.Builder(this).setTitle("التحكم بالصندوق الخلفي الكهربائي").setItems(opts) { _, w ->
                    triggerAction(opts[w])
                }.show()
            }
            else -> {
                val winName = when (part) {
                    "FRONT_LEFT" -> "النافذة الأمامية اليسرى (السائق)"
                    "FRONT_RIGHT" -> "النافذة الأمامية اليمنى (الراكب)"
                    "REAR_LEFT" -> "النافذة الخلفية اليسرى"
                    else -> "النافذة الخلفية اليمنى"
                }
                val opts = arrayOf(
                    "🪟 فتح $winName",
                    "🔒 إغلاق $winName",
                    "💨 تهوية $winName (15%)",
                    "🔓 فتح جميع النوافذ الأربع",
                    "🛡️ إغلاق جميع النوافذ الأربع"
                )
                AlertDialog.Builder(this).setTitle(winName).setItems(opts) { _, w ->
                    val openVisual = (w == 0 || w == 2 || w == 3)
                    carWeb.evaluateJavascript("setSunroofState(${if (openVisual) 1 else 0});", null)
                    triggerAction(opts[w])
                }.show()
            }
        }
    }



    private fun hvacPill(label: String, active: Boolean, onClick: (TextView) -> Unit): TextView {
        return TextView(this).apply {
            text = label; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(6, 8, 6, 8)
            background = pillBg(if (active) "#0284C7" else "#1E293B", if (active) "#38BDF8" else "#475569")
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
            setOnClickListener { onClick(this) }
        }
    }

    private fun stylePill(btn: TextView, active: Boolean, activeColor: String) {
        btn.background = pillBg(if (active) activeColor else "#1E293B", if (active) "#F8FAFC" else "#475569")
    }


    private fun cleanPill(label: String, active: Boolean, glowHex: String, onClick: (TextView) -> Unit): TextView {
        return TextView(this).apply {
            text = label; textSize = 10.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(4, 8, 4, 8)
            setCleanStyle(this, active, glowHex)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
            setOnClickListener { onClick(this) }
        }
    }

    private fun setCleanStyle(btn: TextView, active: Boolean, glowHex: String) {
        val c = Color.parseColor(glowHex)
        val fill = if (active) Color.argb(65, Color.red(c), Color.green(c), Color.blue(c)) else Color.parseColor("#131722")
        val stroke = if (active) c else Color.parseColor("#262E3D")
        btn.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE; cornerRadius = 16f; setColor(fill); setStroke(2, stroke)
        }
        btn.setTextColor(if (active) Color.WHITE else Color.parseColor("#94A3B8"))
    }

    private fun updateFanBars() {
        fanBars.forEachIndexed { idx, view ->
            val active = (idx + 1) <= fanLevel
            view.background = GradientDrawable().apply { cornerRadius = 6f; setColor(Color.parseColor(if (active) "#38BDF8" else "#1E293B")) }
        }
    }

    private fun updateClimateUI() {
        cabinTempText.text = "${cabinTemp}°"
        val tempColor = when {
            cabinTemp <= 21 -> "#38BDF8"
            cabinTemp >= 25 -> "#EF4444"
            else -> "#10B981"
        }
        cabinTempText.setTextColor(Color.parseColor(tempColor))
        weatherText.text = "  •  🌍 خارجي: $outsideTempStr  |  🏠 داخلي: $cabinTemp°C"
        triggerAction("ضبط حرارة المقصورة على $cabinTemp درجة")
    }

    private fun sync3D() {
        carWeb.evaluateJavascript("setCarState($winOpen, $doorsOpen, $lightsOn, $currentSpeed);", null)
    }

    private fun createHudToggle(initial: String, onClick: (TextView) -> Unit) = TextView(this).apply {
        text = initial; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        background = pillBg("#1C1917", "#475569"); setPadding(14, 10, 14, 10)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(5, 0, 5, 0) }
        setOnClickListener { onClick(this) }
    }

    private fun updateBtn(btn: TextView, active: Boolean, onText: String, offText: String) {
        btn.text = if (active) onText else offText
        btn.background = pillBg(if (active) "#991B1B" else "#1C1917", if (active) "#EF4444" else "#475569")
    }

    private fun triggerAction(msg: String) {
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null)
        sendBroadcast(Intent("com.byd.action.CONTROL").putExtra("cmd", msg))
    }

    private fun setupDock(dock: LinearLayout) {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        val allBtn = TextView(this).apply { text = "⊞ التطبيقات"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; background = pillBg("#991B1B", "#EF4444"); setPadding(18, 10, 18, 10); setOnClickListener { showApps(apps) } }
        dock.addView(allBtn)
        apps.take(6).forEach { info -> dock.addView(ImageView(this).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(64, 64).apply { setMargins(14, 0, 14, 0) }; setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } } }) }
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
                        if (cmd != lastExecutedCmd) {
                            lastExecutedCmd = cmd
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
        speedDial.value = currentSpeed.toFloat(); sync3D()
        if (lastLoc != null && currentSpeed > 2) {
            tripKm += (lastLoc!!.distanceTo(loc) / 1000.0)
            tripDistText.text = String.format(Locale.ENGLISH, "المسافة: %.1f KM", tripKm)
        }
        lastLoc = loc
        val kw = if (currentSpeed == 0) 0.4 else (currentSpeed * 0.28)
        powerKwText.text = String.format(Locale.ENGLISH, "%.1f kW", kw)
        powerKwText.setTextColor(Color.parseColor(if (kw > 25.0) "#EF4444" else "#38BDF8"))
        if (loc.hasBearing()) {
            val b = loc.bearing.toInt()
            val dir = when {
                b >= 338 || b < 23 -> "شمال (N)"
                b < 68 -> "شمال شرق (NE)"
                b < 113 -> "شرق (E)"
                b < 158 -> "جنوب شرق (SE)"
                b < 203 -> "جنوب (S)"
                b < 248 -> "جنوب غرب (SW)"
                b < 293 -> "غرب (W)"
                else -> "شمال غرب (NW)"
            }
            compassText.text = "🧭 $dir $b°"
        }
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "api." + "open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { outsideTempStr = "$temp°C"; weatherText.text = "  •  🌍 خارجي: $outsideTempStr  |  🏠 داخلي: $cabinTemp°C" } } catch (e: Exception) { weatherFetched = false } } }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
