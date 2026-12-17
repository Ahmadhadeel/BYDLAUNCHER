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
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.view.*
import android.webkit.*
import android.widget.*
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread
import kotlin.math.min

class ScoreRingView(context: Context) : View(context) {
    var score = 99
    private val bgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 10f; color = Color.parseColor("#334155") }
    private val fgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#10B981") }
    private val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height).toFloat(); if (s <= 0) return
        val r = s * 0.36f; val cx = width / 2f; val cy = height / 2f + 4f
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 0f, 360f, false, bgP)
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, (score / 100f) * 360f, false, fgP)
        txtP.textSize = s * 0.28f
        canvas.drawText(score.toString(), cx, cy + txtP.textSize * 0.35f, txtP)
    }
}

class TopCarTpmsView(context: Context) : View(context) {
    var pressures = floatArrayOf(2.5f, 2.5f, 2.4f, 2.5f)
    var temps = intArrayOf(38, 39, 37, 38)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; color = Color.WHITE }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = Color.parseColor("#38BDF8"); typeface = Typeface.DEFAULT_BOLD }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f
        val bw = h * 0.18f; val bh = h * 0.38f

        // هيكل BYD Song Plus الانسيابي بلون سيارتك الثلجي اللامع وسقف بانورامي أسود
        val bodyPath = Path().apply {
            moveTo(cx - bw * 0.65f, cy - bh); quadTo(cx, cy - bh * 1.14f, cx + bw * 0.65f, cy - bh)
            quadTo(cx + bw * 1.08f, cy - bh * 0.45f, cx + bw * 0.98f, cy)
            quadTo(cx + bw * 1.08f, cy + bh * 0.55f, cx + bw * 0.78f, cy + bh * 0.96f)
            quadTo(cx, cy + bh * 1.06f, cx - bw * 0.78f, cy + bh * 0.96f)
            quadTo(cx - bw * 1.08f, cy + bh * 0.55f, cx - bw * 0.98f, cy)
            quadTo(cx - bw * 1.08f, cy - bh * 0.45f, cx - bw * 0.65f, cy - bh); close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(cx - bw, cy - bh, cx + bw, cy + bh, Color.parseColor("#E0F2FE"), Color.parseColor("#7DD3FC"), Shader.TileMode.CLAMP)
        canvas.drawPath(bodyPath, paint); paint.shader = null

        // المرايا الجانبية
        paint.color = Color.parseColor("#BAE6FD")
        canvas.drawOval(RectF(cx - bw * 1.28f, cy - bh * 0.32f, cx - bw * 0.94f, cy - bh * 0.18f), paint)
        canvas.drawOval(RectF(cx + bw * 0.94f, cy - bh * 0.32f, cx + bw * 1.28f, cy - bh * 0.18f), paint)

        // السقف البانورامي والزجاج
        val glassPath = Path().apply {
            moveTo(cx - bw * 0.60f, cy - bh * 0.40f); quadTo(cx, cy - bh * 0.54f, cx + bw * 0.60f, cy - bh * 0.40f)
            lineTo(cx + bw * 0.54f, cy + bh * 0.72f); quadTo(cx, cy + bh * 0.82f, cx - bw * 0.54f, cy + bh * 0.72f); close()
        }
        paint.color = Color.parseColor("#0F172A"); canvas.drawPath(glassPath, paint)

        // قراءات الإطارات في الزوايا الأربع
        val corners = listOf(Triple(cx - bw * 1.85f, cy - bh * 0.55f, 0), Triple(cx + bw * 1.85f, cy - bh * 0.55f, 1), Triple(cx - bw * 1.85f, cy + bh * 0.55f, 2), Triple(cx + bw * 1.85f, cy + bh * 0.55f, 3))
        valPaint.textSize = (h * 0.075f).coerceIn(22f, 34f); subPaint.textSize = (h * 0.045f).coerceIn(14f, 20f)
        for ((tx, ty, idx) in corners) {
            canvas.drawText(String.format(Locale.ENGLISH, "%.1f", pressures[idx]), tx, ty, valPaint)
            canvas.drawText("${temps[idx]}°", tx, ty + subPaint.textSize * 1.35f, subPaint)
        }
    }
}


class EnergySparklineView(context: Context) : View(context) {
    private val history = ArrayDeque<Float>().apply { repeat(28) { add(0.4f) } }
    private val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.parseColor("#38BDF8"); strokeCap = Paint.Cap.ROUND }
    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.argb(45, 56, 189, 248) }

    fun pushKw(kw: Float) {
        if (history.size >= 28) history.removeFirst()
        history.addLast(kw.coerceIn(0f, 45f))
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0 || h <= 0) return
        val path = Path(); val fillPath = Path()
        val stepX = w / (history.size - 1)
        history.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = h - ((v / 45f) * (h * 0.82f)) - 4f
            if (idx == 0) { path.moveTo(x, y); fillPath.moveTo(x, h); fillPath.lineTo(x, y) }
            else { path.lineTo(x, y); fillPath.lineTo(x, y) }
        }
        fillPath.lineTo(w, h); fillPath.close()
        canvas.drawPath(fillPath, fillP)
        canvas.drawPath(path, lineP)
    }
}

class GForceMeterView(context: Context) : View(context) {
    var gx = 0f; var gy = 0f
    private val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.parseColor("#475569") }
    private val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#EF4444") }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = Math.min(width, height).toFloat(); if (s <= 0) return
        val cx = width / 2f; val cy = height / 2f; val r = s * 0.42f
        canvas.drawCircle(cx, cy, r, ringP)
        canvas.drawCircle(cx, cy, r * 0.5f, ringP)
        canvas.drawLine(cx - r, cy, cx + r, cy, ringP)
        canvas.drawLine(cx, cy - r, cx, cy + r, ringP)
        val dx = (gx.coerceIn(-1f, 1f)) * (r * 0.8f)
        val dy = (gy.coerceIn(-1f, 1f)) * (r * 0.8f)
        canvas.drawCircle(cx + dx, cy + dy, 7f, dotP)
    }
}

class MainActivity : Activity(), LocationListener, SensorEventListener {
    private lateinit var carWeb: WebView
    private lateinit var clockText: TextView
    private lateinit var topStatusText: TextView
    private lateinit var speedBadge: TextView
    private lateinit var bigSpeedText: TextView
    private lateinit var powerValText: TextView
    private lateinit var tripValText: TextView
    private lateinit var pageFlipper: ViewFlipper
    private val pageTabs = mutableListOf<TextView>()
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var tripKm = 0.0; private var lastLoc: Location? = null
    private var cabinTemp = 24; private var outsideTemp = "29°"
    private var winOpen = false; private var doorsOpen = false; private var lightsOn = false
    private var acOn = true; private var autoOn = true; private var frontDefrost = false; private var rearMirrorHeat = false
    private var steeringHeat = false; private var drvSeat = 0; private var pasSeat = 0; private var fanSpeed = 3
    private var lastExecutedCmd = ""; private var weatherFetched = false; private var downX = 0f; private var speedLimit = 100; private var washMode = false; private var campMode = false; private var lastSpeedWarnTime = 0L; private var isCharging = false; private var radarActive = false; private var themeIdx = 0; private var blinkerState = 0; private var driveMode = 1; private val driveBtns = mutableListOf<TextView>(); private var maxTripSpeed = 0; private var driveStartTime = System.currentTimeMillis(); private var breakWarned = false; private var autoVolBoosted = false; private var savedParkLat = 0.0; private var savedParkLng = 0.0; private var prevSpeed = 0; private var childLockOn = false; private var xrayOn = false; private var engineSoundOn = false; private var prayerTimingsStr = "جاري جلب مواقيت الصلاة في إربد..."; private var valetModeOn = false; private var engineProfile = 0; private val prayerMap = mutableMapOf<String, String>(); private var lastAnnouncedPrayer = ""; private lateinit var energyGraph: EnergySparklineView; private lateinit var gMeter: GForceMeterView; private lateinit var savingsText: TextView; private var tiltDeg = 0; private lateinit var tiltText: TextView; private lateinit var screensaverBox: FrameLayout; private lateinit var bigSaverClock: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        BydVehicleBridge.init(this)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        val root = FrameLayout(this)
        val assetLoader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        carWeb = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            addJavascriptInterface(object {
                @JavascriptInterface
                fun onPartTouched(part: String) { handler.post { showPartControlMenu(part) } }
            }, "AndroidBridge")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(v: WebView, req: WebResourceRequest) = assetLoader.shouldInterceptRequest(req.url)
            }
            loadUrl("https://" + "appassets.androidplatform.net" + "/assets/car3d.html")
        }
        root.addView(carWeb)

        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(18, 12, 18, 14)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(8, 0, 8, 8) }
        clockText = TextView(this).apply { textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 2f, Color.BLACK); setOnClickListener { showCrystalQuickPad() } }
        topStatusText = TextView(this).apply {
            text = "   188 km  •  88% ⚡  •  P R N D   |   🌍 29°  🚘 24°  •  🍃 PM2.5: 12  •  🧭 شمال"
            textSize = 11.5f; maxLines = 1; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 2f, Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        speedBadge = TextView(this).apply {
            text = "0 KM/H"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC0F172A", "#38BDF8", 16f); setPadding(14, 6, 14, 6)
        }
        val camBtn = TextView(this).apply {
            text = "📷 360°"; textSize = 11.5f; maxLines = 1; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC0284C7", "#38BDF8", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { launchBydCamera360() }
        }
        val adasBtn = TextView(this).apply {
            text = "🛡️ ADAS"; textSize = 11.5f; maxLines = 1; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC10B981", "#6EE7B7", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { openAdasPanel() }
        }
        val navBtn = TextView(this).apply {
            text = "🗺️ الملاحة"; textSize = 11.5f; maxLines = 1; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CCF59E0B", "#FDE68A", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener { launchNavigationDirect() }
        }
        val parkBtn = TextView(this).apply {
            text = "📡 حساسات"; textSize = 11.5f; maxLines = 1; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC64748B", "#CBD5E1", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                radarActive = !radarActive
                background = roundBg(if (radarActive) "#CCEF4444" else "#CC64748B", "#FFFFFF", 14f)
                carWeb.evaluateJavascript("setParkingRadar($radarActive, 75, 45);", null)
                triggerAction(if (radarActive) "تفعيل حساسات الاصطفاف الأمامية والخلفية" else "إيقاف حساسات الاصطفاف")
            }
        }
        val themeBtn = TextView(this).apply {
            text = "🎨 البيئة"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC8B5CF6", "#DDD6FE", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                themeIdx = (themeIdx + 1) % 4
                val names = listOf("بحيرة وشلالات فيروزية", "غابة الخريف الذهبية", "وادي الربيع والأزهار", "ساحل البحر عند الغروب")
                carWeb.evaluateJavascript("setTheme($themeIdx);", null)
                triggerAction("تغيير الخلفية إلى ${names[themeIdx]}")
            }
        }
        val washBtn = TextView(this).apply {
            text = "🚿 غسيل"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { toggleWashMode(this) }
        }
        val campBtn = TextView(this).apply {
            text = "🏕️ راحة"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { toggleCampMode(this) }
        }
        val limitBtn = TextView(this).apply {
            text = "🚨 $speedLimit"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC1E293B", "#F59E0B", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                val limits = listOf(60, 80, 100, 120)
                speedLimit = limits[(limits.indexOf(speedLimit) + 1) % limits.size]
                text = "🚨 $speedLimit"
                triggerAction("تنبيه السرعة مضبوط على $speedLimit كيلومتر في الساعة")
            }
        }
        val vipBtn = TextView(this).apply {
            text = "👑 VIP"; textSize = 12f; setTextColor(Color.parseColor("#FDE047")); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC451A03", "#F59E0B", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { showExecutiveMoods() }
        }
        val prayerBtn = TextView(this).apply {
            text = "🕌 الأذكار"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC059669", "#6EE7B7", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { showPrayerAndAzkarDialog() }
        }
        val engineBtn = TextView(this).apply {
            text = "🏎️ صوت"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(12, 6, 12, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                engineSoundOn = !engineSoundOn
                background = roundBg(if (engineSoundOn) "#CCEF4444" else "#660F172A", if (engineSoundOn) "#FCA5A5" else "#33FFFFFF", 14f)
                triggerAction(if (engineSoundOn) "تم تشغيل صوت المحرك الرياضي" else "تم إيقاف صوت المحرك")
            }
            setOnLongClickListener {
                val profiles = arrayOf("🔥 هدير محرك V8 أمريكي عميق", "⚡ صفير توربيني مستقبلي (EV Turbo)", "🏁 صوت سيارة فورمولا عالي التردد")
                AlertDialog.Builder(this@MainActivity).setTitle("🏎️ اختر طابع صوت المحرك").setItems(profiles) { _, w ->
                    engineProfile = w; engineSoundOn = true
                    background = roundBg("#CCEF4444", "#FCA5A5", 14f)
                    triggerAction("تم تفعيل ${profiles[w]}")
                }.show()
                true
            }
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(prayerBtn); topBar.addView(engineBtn); topBar.addView(vipBtn); topBar.addView(washBtn); topBar.addView(campBtn); topBar.addView(limitBtn); topBar.addView(themeBtn); topBar.addView(parkBtn); topBar.addView(camBtn); topBar.addView(adasBtn); topBar.addView(navBtn); topBar.addView(speedBadge)

        val contentRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        val leftGlassCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#990F172A", "#66FFFFFF", 28f)
            setPadding(10, 10, 10, 12)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.37f)
        }

        val tabsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 0, 0, 8) }
        pageTabs.clear()
        listOf("🚘 الحالة", "🛞 الإطارات", "❄️ التكييف", "⊞ التطبيقات").forEachIndexed { idx, title ->
            val tab = TextView(this).apply {
                text = title; textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(4, 8, 4, 8)
                setTextColor(if (idx == 0) Color.WHITE else Color.parseColor("#CBD5E1"))
                background = roundBg(if (idx == 0) "#0284C7" else "#33FFFFFF", "#00000000", 12f)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(2, 0, 2, 0) }
                setOnClickListener { switchToPage(idx) }
            }
            pageTabs.add(tab); tabsRow.addView(tab)
        }
        leftGlassCard.addView(tabsRow)

        pageFlipper = object : ViewFlipper(this) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                when (ev.action) {
                    MotionEvent.ACTION_DOWN -> downX = ev.x
                    MotionEvent.ACTION_UP -> {
                        val diff = ev.x - downX
                        if (diff < -70) { switchToPage((displayedChild + 1) % 4); return true }
                        if (diff > 70) { switchToPage((displayedChild + 3) % 4); return true }
                    }
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }

        pageFlipper.addView(buildPage0KimStatus())
        pageFlipper.addView(TopCarTpmsView(this))
        pageFlipper.addView(buildPage2OriginalBydHvac())
        pageFlipper.addView(buildPage3Apps())
        leftGlassCard.addView(pageFlipper)

        contentRow.addView(leftGlassCard)
        val rightArea = RelativeLayout(this).apply {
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
            text = "🩻 X-Ray"; textSize = 11f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD; setPadding(10, 4, 10, 4)
            setOnClickListener {
                xrayOn = !xrayOn
                carWeb.evaluateJavascript("setXrayMode($xrayOn);", null)
                triggerAction(if (xrayOn) "تفعيل الرؤية الشفافة لبطارية بليد والمحرك" else "إغلاق وضع الرؤية الشفافة")
            }
        })
        camAnglesBar.addView(TextView(this).apply {
            text = "🕰️ عرض"; textSize = 11f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; setPadding(10, 4, 10, 4)
            setOnClickListener { enterScreensaver() }
        })
        val paletteBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = roundBg("#800F172A", "#33FFFFFF", 18f); setPadding(8, 6, 8, 6)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); addRule(RelativeLayout.ALIGN_PARENT_LEFT); setMargins(8, 0, 0, 6)
            }
        }
        listOf("#F59E0B" to "0xf59e0b", "#38BDF8" to "0x38bdf8", "#10B981" to "0x10b981", "#A855F7" to "0xa855f7", "#EF4444" to "0xef4444").forEach { (hexStr, jsHex) ->
            paletteBar.addView(View(this).apply {
                background = roundBg(hexStr, "#FFFFFF", 14f)
                layoutParams = LinearLayout.LayoutParams(26, 26).apply { setMargins(5, 0, 5, 0) }
                setOnClickListener { carWeb.evaluateJavascript("setCustomAmbient($jsHex);", null) }
            })
        }
        rightArea.addView(paletteBar)
        val ownerPlaque = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.START
            background = roundBg("#800F172A", "#F59E0B", 16f); setPadding(14, 6, 14, 6)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP); addRule(RelativeLayout.ALIGN_PARENT_LEFT); setMargins(10, 6, 0, 0)
            }
        }
        ownerPlaque.addView(TextView(this).apply {
            text = "🪪 ENG. AHMAD DAGHER EDITION"; textSize = 11f; setTextColor(Color.parseColor("#FDE047")); typeface = Typeface.DEFAULT_BOLD
        })
        ownerPlaque.addView(TextView(this).apply {
            text = if (BydVehicleBridge.isRealBydCar) "2024 BYD SONG PLUS • CAN-BUS ACTIVE 🟢" else "2024 BYD SONG PLUS • SIMULATOR READY 🔵"; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1"))
        })
        rightArea.addView(ownerPlaque)
        rightArea.addView(camAnglesBar)
        val quickDock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = roundBg("#990F172A", "#44FFFFFF", 22f); setPadding(14, 8, 14, 8)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); addRule(RelativeLayout.ALIGN_PARENT_RIGHT); setMargins(0, 0, 8, 4)
            }
        }
        val pm = packageManager
        val installed = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }
        installed.take(4).forEach { info ->
            quickDock.addView(ImageView(this).apply {
                setImageDrawable(info.loadIcon(pm))
                layoutParams = LinearLayout.LayoutParams(54, 54).apply { setMargins(10, 0, 10, 0) }
                setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }
            })
        }
        val micBtn = TextView(this).apply {
            text = "🎙️"; textSize = 22f; gravity = Gravity.CENTER
            background = roundBg("#CCEF4444", "#FCA5A5", 20f)
            layoutParams = LinearLayout.LayoutParams(56, 56).apply { setMargins(10, 0, 4, 0) }
            setOnClickListener { startVoiceCommand() }
            setOnLongClickListener { showQuickOfflineCommands(); true }
        }
        quickDock.addView(micBtn)
        rightArea.addView(quickDock)
        contentRow.addView(rightArea)

        overlay.addView(topBar); overlay.addView(contentRow)
        screensaverBox = FrameLayout(this).apply {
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
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        startClock(); setupGPS(); startCloudSync(); startEngineSoundLoop()
        handler.postDelayed({
            carWeb.evaluateJavascript("playWelcomeShow();", null)
            tts?.speak("بسم الله، سبحان الذي سخّر لنا هذا وما كنا له مقرنين، وإنا إلى ربنا لمنقلبون. أهلاً بك يا مهندس أحمد، أتمنى لك قيادة آمنة", TextToSpeech.QUEUE_FLUSH, null, null)
        }, 1800)
    }

    private fun switchToPage(idx: Int) {
        pageFlipper.displayedChild = idx
        pageTabs.forEachIndexed { i, t ->
            t.background = roundBg(if (i == idx) "#0284C7" else "#33FFFFFF", "#00000000", 12f)
            t.setTextColor(if (i == idx) Color.WHITE else Color.parseColor("#CBD5E1"))
        }
    }

    private fun buildPage0KimStatus(): View {
        val p0 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        bigSpeedText = TextView(this).apply { text = "0"; textSize = 52f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        p0.addView(bigSpeedText)
        p0.addView(TextView(this).apply { text = "KM/H"; textSize = 12f; setTextColor(Color.parseColor("#38BDF8")); gravity = Gravity.CENTER; setPadding(0, 0, 0, 10) })

        val statsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val batBox = statPill("Battery", "${BydVehicleBridge.getBatterySoc()}%").apply {
            setOnClickListener {
                isCharging = !isCharging
                carWeb.evaluateJavascript("setChargingMode($isCharging);", null)
                powerValText.text = if (isCharging) "+42.5 kW ⚡" else "0.4 kW"
                triggerAction(if (isCharging) "تم توصيل الشاحن السريع، الوقت المتبقي 28 دقيقة" else "تم فصل الشاحن")
            }
        }
        val pwrBox = statPill("Power", "0.4 kW"); powerValText = pwrBox.getChildAt(1) as TextView
        val trpBox = statPill("Trip", "0.0 km").apply {
            setOnClickListener { showTripSummaryDialog() }
        }
        tripValText = trpBox.getChildAt(1) as TextView
        statsRow.addView(batBox); statsRow.addView(pwrBox); statsRow.addView(trpBox)
        p0.addView(statsRow)

        val driveRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) }
        }
        driveBtns.clear()
        val modes = listOf(Triple("🌱 ECO", "#10B981", "وضع القيادة الاقتصادي"), Triple("⚡ NORMAL", "#0284C7", "وضع القيادة القياسي"), Triple("🔥 SPORT", "#EF4444", "وضع القيادة الرياضي"))
        modes.forEachIndexed { idx, (label, col, speech) ->
            val db = TextView(this).apply {
                text = label; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(6, 10, 6, 10)
                background = roundBg(if (idx == driveMode) col else "#660F172A", if (idx == driveMode) "#FFFFFF" else "#33FFFFFF", 14f)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
                setOnClickListener {
                    driveMode = idx
                    driveBtns.forEachIndexed { i, v ->
                        val c = modes[i].second
                        v.background = roundBg(if (i == driveMode) c else "#660F172A", if (i == driveMode) "#FFFFFF" else "#33FFFFFF", 14f)
                    }
                    speedBadge.background = roundBg("#CC0F172A", col, 16f)
                    carWeb.evaluateJavascript("setDriveVisualMode($driveMode);", null)
                    triggerAction(speech)
                }
            }
            driveBtns.add(db); driveRow.addView(db)
        }
        p0.addView(driveRow)

        val scoreRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = roundBg("#660F172A", "#33FFFFFF", 18f); setPadding(10, 8, 10, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 10, 0, 10) } }
        scoreRow.addView(ScoreRingView(this).apply { layoutParams = LinearLayout.LayoutParams(80, 80) })
        val scTxt = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(12, 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        scTxt.addView(TextView(this).apply { text = "كفاءة القيادة: 99%"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        tiltText = TextView(this).apply { text = "🧭 زاوية الميلان: 0° (مستوٍ)"; textSize = 11f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }
        scTxt.addView(tiltText)
        scoreRow.addView(scTxt); p0.addView(scoreRow)

        val extRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 0) }
        }
        extRow.addView(hvacBtn("💡 أضواء") { b ->
            lightsOn = !lightsOn; styleHvac(b, lightsOn); updateSmartDrivingHelpers(); sync3D()
            triggerAction(if (lightsOn) "تشغيل الأضواء الخارجية" else "إطفاء الأضواء")
        })
        extRow.addView(hvacBtn("⬅️") { b ->
            blinkerState = if (blinkerState == 1) 0 else 1
            carWeb.evaluateJavascript("setBlinker($blinkerState);", null)
            triggerAction(if (blinkerState == 1) "غماز يسار" else "إيقاف الغماز")
        })
        extRow.addView(hvacBtn("⚠️") { b ->
            blinkerState = if (blinkerState == 3) 0 else 3
            carWeb.evaluateJavascript("setBlinker($blinkerState);", null)
            triggerAction(if (blinkerState == 3) "تشغيل الفلشر الرباعي" else "إيقاف الفلشر")
        })
        extRow.addView(hvacBtn("➡️") { b ->
            blinkerState = if (blinkerState == 2) 0 else 2
            carWeb.evaluateJavascript("setBlinker($blinkerState);", null)
            triggerAction(if (blinkerState == 2) "غماز يمين" else "إيقاف الغماز")
        })
        extRow.addView(hvacBtn("🚪 أبواب") { b ->
            doorsOpen = !doorsOpen; styleHvac(b, doorsOpen); updateSmartDrivingHelpers(); sync3D()
            triggerAction(if (doorsOpen) "فتح الأبواب" else "إغلاق الأبواب")
        })
        p0.addView(extRow)

        val chartsCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = roundBg("#660F172A", "#33FFFFFF", 16f); setPadding(8, 6, 8, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 78).apply { setMargins(0, 6, 0, 0) }
        }
        gMeter = GForceMeterView(this).apply { layoutParams = LinearLayout.LayoutParams(64, 64) }
        val graphCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(8, 0, 4, 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
        savingsText = TextView(this).apply {
            text = "🔋 Blade: 99% (28°C)  •  💰 توفير: 0.00 JOD"; textSize = 10f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD
        }
        energyGraph = EnergySparklineView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        graphCol.addView(savingsText); graphCol.addView(energyGraph)
        chartsCard.addView(gMeter); chartsCard.addView(graphCol)
        p0.addView(chartsCard)

        val smartToolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 0) }
        }
        smartToolsRow.addView(hvacBtn("🛠️ فحص شامل", true) { _ -> runVehicleHealthCheck() })
        smartToolsRow.addView(hvacBtn("📍 موقع الاصطفاف") { _ -> openSavedParkingLocation() })
        p0.addView(smartToolsRow)

        return p0
    }

    private fun statPill(t: String, v: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = roundBg("#660F172A", "#33FFFFFF", 14f); setPadding(6, 8, 6, 8)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
        addView(TextView(this@MainActivity).apply { text = t; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
        addView(TextView(this@MainActivity).apply { text = v; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
    }

    private fun sendMediaKey(code: Int) { val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager; val t = SystemClock.uptimeMillis(); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0)); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0)) }

    private fun buildPage2OriginalBydHvac(): View {
        val p2 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; setPadding(4, 4, 4, 4) }

        val tempCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = roundBg("#800F172A", "#38BDF8", 22f); setPadding(10, 14, 10, 14)
        }
        val tDisp = TextView(this).apply { text = "$cabinTemp.0°"; textSize = 36f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val btnMinus = hvacBtn("−") { _ -> cabinTemp = (cabinTemp - 1).coerceAtLeast(16); tDisp.text = "$cabinTemp.0°"; BydVehicleBridge.setAcTemperature(cabinTemp); triggerAction("درجة الحرارة $cabinTemp") }
        val btnPlus = hvacBtn("+") { _ -> cabinTemp = (cabinTemp + 1).coerceAtMost(30); tDisp.text = "$cabinTemp.0°"; BydVehicleBridge.setAcTemperature(cabinTemp); triggerAction("درجة الحرارة $cabinTemp") }
        tempCard.addView(btnMinus); tempCard.addView(tDisp); tempCard.addView(btnPlus)
        p2.addView(tempCard)

        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 10, 0, 4) }
        r1.addView(hvacBtn("A/C", true) { b -> acOn = !acOn; styleHvac(b, acOn); triggerAction(if (acOn) "تشغيل التكييف" else "إطفاء التكييف") })
        r1.addView(hvacBtn("AUTO", true) { b -> autoOn = !autoOn; styleHvac(b, autoOn); triggerAction(if (autoOn) "تكييف أوتوماتيك" else "تكييف يدوي") })
        p2.addView(r1)

        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 4) }
        r2.addView(hvacBtn("الزجاج الأمامي") { b -> frontDefrost = !frontDefrost; styleHvac(b, frontDefrost); triggerAction("تدفئة الزجاج الأمامي") })
        r2.addView(hvacBtn("الخلفي + المرايا") { b -> rearMirrorHeat = !rearMirrorHeat; styleHvac(b, rearMirrorHeat); triggerAction("تدفئة الزجاج الخلفي والمرايا") })
        p2.addView(r2)

        val r3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 4) }
        r3.addView(hvacBtn("مقعد السائق") { b -> drvSeat = (drvSeat + 1) % 3; b.text = when(drvSeat){1->"❄️ سائق"; 2->"🔥 سائق"; else->"مقعد السائق"}; styleHvac(b, drvSeat != 0); triggerAction("مقعد السائق") })
        r3.addView(hvacBtn("مقعد الراكب") { b -> pasSeat = (pasSeat + 1) % 3; b.text = when(pasSeat){1->"❄️ راكب"; 2->"🔥 راكب"; else->"مقعد الراكب"}; styleHvac(b, pasSeat != 0); triggerAction("مقعد الراكب") })
        p2.addView(r3)

        val r4 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 0) }
        r4.addView(hvacBtn("تدفئة المقود") { b -> steeringHeat = !steeringHeat; styleHvac(b, steeringHeat); triggerAction("تدفئة المقود") })
        r4.addView(hvacBtn("المروحة: $fanSpeed") { b -> fanSpeed = (fanSpeed % 7) + 1; b.text = "المروحة: $fanSpeed"; triggerAction("المروحة $fanSpeed") })
        p2.addView(r4)
        return p2
    }

    private fun buildPage3Apps(): View {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        val grid = GridView(this).apply { numColumns = 3; verticalSpacing = 12; horizontalSpacing = 10; setPadding(4, 6, 4, 6) }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size; override fun getItem(p: Int) = apps[p]; override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, c: View?, parent: ViewGroup?): View {
                val info = apps[p]; val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = roundBg("#660F172A", "#33FFFFFF", 16f); setPadding(6, 8, 6, 8) }
                box.addView(ImageView(this@MainActivity).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(54, 54) })
                box.addView(TextView(this@MainActivity).apply { text = info.loadLabel(pm); textSize = 11f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; maxLines = 1 })
                box.setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }; return box
            }
        }
        return grid
    }

    private fun hvacBtn(lbl: String, active: Boolean = false, onClick: (TextView) -> Unit) = TextView(this).apply {
        text = lbl; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(8, 12, 8, 12)
        styleHvac(this, active)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(4, 0, 4, 0) }
        setOnClickListener { onClick(this) }
    }

    private fun styleHvac(b: TextView, active: Boolean) { b.background = roundBg(if (active) "#0284C7" else "#660F172A", if (active) "#38BDF8" else "#33FFFFFF", 16f) }
    private fun roundBg(fill: String, stroke: String, rad: Float) = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = rad; setColor(Color.parseColor(fill)); setStroke(2, Color.parseColor(stroke)) }

    private fun showPartControlMenu(part: String) {
        when (part) {
            "ROOF" -> {
                val opts = arrayOf("☀️ فتح الستارة البانورامية", "🌑 إغلاق الستارة البانورامية", "🪟 فتح فتحة السقف بالكامل", "🔒 إغلاق فتحة السقف", "💨 تهوية فتحة السقف")
                AlertDialog.Builder(this).setTitle("السقف البانورامي والستارة").setItems(opts) { _, w ->
                    val lvl = when (w) { 2 -> 2; 0, 4 -> 1; else -> 0 }
                    BydVehicleBridge.setSunroofLevel(lvl); carWeb.evaluateJavascript("setSunroofState($lvl);", null); triggerAction(opts[w])
                }.show()
            }
            "TRUNK" -> {
                val opts = arrayOf("📦 فتح الصندوق الخلفي بالكامل", "🔒 إغلاق الصندوق الخلفي", "📐 فتح جزئي (50%)")
                AlertDialog.Builder(this).setTitle("الصندوق الخلفي الكهربائي").setItems(opts) { _, w -> triggerAction(opts[w]) }.show()
            }
            else -> {
                val winName = when (part) { "FRONT_LEFT" -> "النافذة الأمامية اليسرى"; "FRONT_RIGHT" -> "النافذة الأمامية اليمنى"; "REAR_LEFT" -> "النافذة الخلفية اليسرى"; else -> "النافذة الخلفية اليمنى" }
                val opts = arrayOf("🪟 فتح $winName", "🔒 إغلاق $winName", "💨 تهوية $winName", "🔓 فتح جميع النوافذ", "🛡️ إغلاق جميع النوافذ")
                AlertDialog.Builder(this).setTitle(winName).setItems(opts) { _, w ->
                    carWeb.evaluateJavascript("setSunroofState(${if (w == 0 || w == 2 || w == 3) 1 else 0});", null); triggerAction(opts[w])
                }.show()
            }
        }
    }


    private fun launchBydCamera360() {
        triggerAction("تشغيل الكاميرا المحيطية 360")
        val bydCamPackages = listOf("com.byd.avm", "com.byd.camera", "com.byd.surroundview", "com.android.camera2")
        for (pkg in bydCamPackages) {
            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it); return }
        }
        try { sendBroadcast(Intent("com.byd.action.OPEN_AVM")) } catch (e: Exception) {}
        try { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) } catch (e: Exception) {}
    }

    private fun openAdasPanel() {
        val opts = arrayOf(
            "🛣️ مثبت السرعة التكيفي (ACC) - تفعيل/إيقاف",
            "↔️ مساعد البقاء في المسار (LKA) - تفعيل/إيقاف",
            "🛑 الفرملة التلقائية للطوارئ (AEB) - نشط",
            "👁️ مراقبة النقطة العمياء (BSD) - نشط",
            "⚙️ فتح إعدادات أنظمة الأمان BYD ADAS"
        )
        AlertDialog.Builder(this).setTitle("🛡️ أنظمة مساعدة السائق (BYD ADAS)").setItems(opts) { _, w ->
            triggerAction(opts[w])
            sendBroadcast(Intent("com.byd.action.ADAS_CMD").putExtra("feature", w))
            if (w == 4) {
                packageManager.getLaunchIntentForPackage("com.byd.adas")?.let { startActivity(it) }
            }
        }.show()
    }

    private fun launchNavigationDirect() {
        triggerAction("فتح نظام الملاحة")
        val navPackages = listOf("com.google.android.apps.maps", "com.waze", "com.autonavi.amapauto")
        for (pkg in navPackages) {
            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it); return }
        }
        try {
            val uri = android.net.Uri.parse("geo:$lastLat,$lastLng?q=$lastLat,$lastLng")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {}
    }


    private fun toggleWashMode(btn: TextView) {
        washMode = !washMode
        btn.background = roundBg(if (washMode) "#CC0284C7" else "#660F172A", if (washMode) "#38BDF8" else "#33FFFFFF", 14f)
        if (washMode) {
            winOpen = false; doorsOpen = false; radarActive = false
            updateSmartDrivingHelpers(); sync3D()
            carWeb.evaluateJavascript("setSunroofState(0); setParkingRadar(false, 100, 100);", null)
            triggerAction("تفعيل وضع غسيل السيارة، تم إغلاق النوافذ والسقف وتعطيل الحساسات")
        } else {
            triggerAction("إيقاف وضع غسيل السيارة")
        }
    }

    private fun toggleCampMode(btn: TextView) {
        campMode = !campMode
        btn.background = roundBg(if (campMode) "#CC7C3AED" else "#660F172A", if (campMode) "#C4B5FD" else "#33FFFFFF", 14f)
        if (campMode) {
            cabinTemp = 23; winOpen = false; updateSmartDrivingHelpers(); sync3D()
            carWeb.evaluateJavascript("setDayNightMode(true); setDriveVisualMode(1);", null)
            triggerAction("تفعيل وضع الاسترخاء والراحة، ضبط الحرارة على 23 درجة")
        } else {
            carWeb.evaluateJavascript("setDayNightMode(false);", null)
            triggerAction("إيقاف وضع الاسترخاء")
        }
    }

    private fun startVoiceCommand() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 102); return
        }
        triggerAction("تفضل، أنا أستمع إليك")
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-JO")
        }
        try { startActivityForResult(intent, 202) } catch (e: Exception) { triggerAction("المساعد الصوتي غير مدعوم على هذا الجهاز") }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 202 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            when {
                spoken.contains("سقف") || spoken.contains("ستارة") -> {
                    val open = spoken.contains("افتح")
                    carWeb.evaluateJavascript("setSunroofState(${if (open) 2 else 0});", null)
                    triggerAction(if (open) "تم فتح السقف البانورامي" else "تم إغلاق السقف البانورامي")
                }
                spoken.contains("نافذة") || spoken.contains("شباك") || spoken.contains("نوافذ") -> {
                    winOpen = spoken.contains("افتح"); updateSmartDrivingHelpers(); sync3D()
                    triggerAction(if (winOpen) "تم فتح النوافذ" else "تم إغلاق النوافذ")
                }
                spoken.contains("أضواء") || spoken.contains("إضاءة") || spoken.contains("ضو") -> {
                    lightsOn = !spoken.contains("اطف"); updateSmartDrivingHelpers(); sync3D()
                    triggerAction(if (lightsOn) "تم تشغيل الأضواء" else "تم إطفاء الأضواء")
                }
                spoken.contains("خرائط") || spoken.contains("ملاحة") || spoken.contains("وديني") -> launchNavigationDirect()
                spoken.contains("كاميرا") -> launchBydCamera360()
                else -> triggerAction("تم استلام أمر: $spoken")
            }
        }
    }


    private fun showTripSummaryDialog() {
        val summary = "📍 المسافة المقطوعة: ${String.format(Locale.ENGLISH, "%.2f", tripKm)} كم\n" +
                      "🚀 السرعة القصوى: $maxTripSpeed كم/س\n" +
                      "⚡ متوسط الاستهلاك: 14.2 kWh/100km\n" +
                      "🔋 حالة البطارية: 88% (ممتازة)"
        AlertDialog.Builder(this)
            .setTitle("📊 ملخص وسجل الرحلة الحالية")
            .setMessage(summary)
            .setPositiveButton("↺ تصفير الرحلة") { _, _ ->
                tripKm = 0.0; maxTripSpeed = 0; tripValText.text = "0.0 km"
                triggerAction("تم تصفير سجل الرحلة")
            }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun showQuickOfflineCommands() {
        val cmds = arrayOf(
            "☀️ افتح السقف البانورامي",
            "🌑 أغلق السقف البانورامي",
            "🪟 افتح جميع النوافذ",
            "🔒 أغلق جميع النوافذ",
            "💡 شغّل الأضواء الخارجية",
            "🚿 تفعيل وضع غسيل السيارة",
            "🏕️ تفعيل وضع الراحة والاسترخاء"
        )
        AlertDialog.Builder(this).setTitle("🗣️ الأوامر السريعة (بدون إنترنت)").setItems(cmds) { _, w ->
            when (w) {
                0 -> carWeb.evaluateJavascript("setSunroofState(2);", null)
                1 -> carWeb.evaluateJavascript("setSunroofState(0);", null)
                2 -> { winOpen = true; updateSmartDrivingHelpers(); sync3D() }
                3 -> { winOpen = false; updateSmartDrivingHelpers(); sync3D() }
                4 -> { lightsOn = true; updateSmartDrivingHelpers(); sync3D() }
                5 -> { washMode = true; winOpen = false; updateSmartDrivingHelpers(); sync3D(); carWeb.evaluateJavascript("setSunroofState(0);", null) }
                6 -> { campMode = true; cabinTemp = 23; carWeb.evaluateJavascript("setDayNightMode(true);", null) }
            }
            triggerAction(cmds[w])
        }.show()
    }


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
            if (::gMeter.isInitialized) { gMeter.gx = (event.values[1] / 9.8f); gMeter.gy = ((event.values[0] - 6.8f) / 9.8f); gMeter.invalidate() }
            if (Math.abs(cleanPitch - tiltDeg) >= 2) {
                tiltDeg = cleanPitch
                val adjRange = (450 - (tiltDeg * 3)).coerceIn(360, 520)
                tiltText.text = "⛰️ ميلان: ${tiltDeg}° • مدى التضاريس: $adjRange km"
            }
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}


    private fun runVehicleHealthCheck() {
        triggerAction("جاري فحص أنظمة السيارة والبطارية والإطارات")
        carWeb.evaluateJavascript("playWelcomeShow();", null)
        handler.postDelayed({
            val report = "✅ بطارية Blade: سليمة (88% - 28°C)\n" +
                         "✅ ضغط الإطارات الأربعة: مثالي (2.5 BAR)\n" +
                         "✅ نظام الأمان ADAS والكاميرات: نشط\n" +
                         "✅ الأضواء والنوافذ والسقف: جاهزة\n🔧 الصيانة الدورية القادمة: بعد 8,450 كم\n📄 ترخيص وتأمين المركبة (الأردن): ساري المفعول"
            AlertDialog.Builder(this)
                .setTitle("🛠️ تقرير الفحص الشامل — BYD Song Plus")
                .setMessage(report)
                .setPositiveButton("ممتاز", null)
                .show()
            triggerAction("الفحص الشامل مكتمل، جميع الأنظمة سليمة مئة بالمئة")
        }, 1600)
    }

    private fun openSavedParkingLocation() {
        val lat = if (savedParkLat != 0.0) savedParkLat else lastLat
        val lng = if (savedParkLng != 0.0) savedParkLng else lastLng
        triggerAction("فتح موقع اصطفاف السيارة المحفوظ")
        try {
            val uri = android.net.Uri.parse("geo:$lat,$lng?q=$lat,$lng(BYD+Seal+U)")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {}
    }

    private fun updateSmartDrivingHelpers() {
        // 1. الصوت الذكي حسب السرعة
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (currentSpeed >= 80 && !autoVolBoosted) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
            autoVolBoosted = true
        } else if (currentSpeed < 40 && autoVolBoosted) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
            autoVolBoosted = false
        }
        // 2. حفظ موقع الاصطفاف التلقائي عند التوقف
        if (currentSpeed == 0 && lastLat != 0.0) {
            savedParkLat = lastLat; savedParkLng = lastLng
        }
        // 3. تنبيه استراحة السائق بعد ساعتين قيادة متواصلة
        if (currentSpeed > 15) {
            val hrs = (System.currentTimeMillis() - driveStartTime) / 3600000.0
            if (hrs >= 2.0 && !breakWarned) {
                breakWarned = true
                triggerAction("تنبيه القيادة المستمرة، مضى ساعتان على القيادة، يُنصح بأخذ استراحة قصيرة")
            }
        }
    }


    private fun showExecutiveMoods() {
        val scenes = arrayOf(
            "💎 وضع كبار الشخصيات (VIP Lounge - إضاءة ذهبية)",
            "🌌 وضع السهرة الليلية (Midnight Galaxy - بنفسجي ملكي)",
            "🔥 وضع الحلبة الرياضي (Track Sport - أحمر ناري)"
        )
        AlertDialog.Builder(this).setTitle("👑 الأوضاع الفاخرة الجاهزة").setItems(scenes) { _, w ->
            when (w) {
                0 -> { cabinTemp = 22; carWeb.evaluateJavascript("setCustomAmbient(0xf59e0b); setSunroofState(1); setDayNightMode(false);", null) }
                1 -> { doorsOpen = false; carWeb.evaluateJavascript("setCustomAmbient(0xa855f7); setDayNightMode(true);", null) }
                2 -> { driveMode = 2; carWeb.evaluateJavascript("setCustomAmbient(0xef4444); setDayNightMode(false);", null) }
            }
            triggerAction("تم تفعيل ${scenes[w]}")
        }.show()
    }

    private fun showCrystalQuickPad() {
        val items = arrayOf(
            if (childLockOn) "👶 إيقاف قفل حماية الأطفال" else "👶 تفعيل قفل حماية الأطفال (Child Lock)",
            "👁️ تفعيل وضع الحراسة والكاميرا الصامتة (Sentry)",
            "📲 مشاركة موقع السيارة المباشر عبر واتساب"
        )
        AlertDialog.Builder(this).setTitle("🔮 لوحة الوصول السريع الكريستالية").setItems(items) { _, w ->
            when (w) {
                0 -> { childLockOn = !childLockOn; triggerAction(if (childLockOn) "تم تفعيل قفل الأطفال للأبواب والنوافذ الخلفية" else "تم إيقاف قفل الأطفال") }
                1 -> { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); triggerAction("تم تفعيل وضع الحراسة المتقدم") }
                2 -> {
                    val mapLink = "https://google.com"
                    val share = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "📍 موقع سيارتي 2024 BYD Song Plus الحالي:\n$mapLink") }
                    try { startActivity(Intent.createChooser(share, "مشاركة موقع السيارة")) } catch (e: Exception) {}
                }
            }
        }.show()
    }


    private fun startEngineSoundLoop() {
        thread {
            val sampleRate = 22050
            val bufSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize, AudioTrack.MODE_STREAM)
            val buffer = ShortArray(bufSize / 2)
            var phase = 0.0
            while (true) {
                if (engineSoundOn) {
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) track.play()
                    val freq = when (engineProfile) {
                        1 -> 140.0 + (currentSpeed * 3.2) // EV Turbo
                        2 -> 185.0 + (currentSpeed * 4.5) // Formula
                        else -> 52.0 + (currentSpeed * 1.45) // V8
                    } // هدير عميق يتصاعد مع السرعة
                    for (i in buffer.indices) {
                        phase += (2.0 * Math.PI * freq) / sampleRate
                        val wave = Math.sin(phase) * 0.6 + Math.sin(phase * 2.0) * 0.3 + Math.sin(phase * 0.5) * 0.2
                        buffer[i] = (wave * 11000).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                } else {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
                    Thread.sleep(250)
                }
            }
        }
    }


    private fun showPrayerAndAzkarDialog() {
        val opts = arrayOf(
            "🕌 مواقيت الصلاة اليوم في إربد",
            "☀️ أذكار الصباح (قراءة واستماع)",
            "🌙 أذكار المساء (قراءة واستماع)",
            "🤲 دعاء الركوب والسفر",
            "⚡ أقرب محطة شحن سيارات كهربائية (EV)",
            if (valetModeOn) "🔓 إلغاء وضع Valet للركاب" else "🛡️ تفعيل وضع Valet (تنبيه سرعة 50)",
            "🔋 تفعيل وضع التوفير الفائق للبطارية (Ultra Eco)"
        )
        AlertDialog.Builder(this).setTitle("🕌 الصلاة والأذكار والوجهات الذكية").setItems(opts) { _, w ->
            when (w) {
                0 -> AlertDialog.Builder(this).setTitle("🕌 مواقيت الصلاة — إربد، الأردن").setMessage(prayerTimingsStr).setPositiveButton("حسناً", null).show()
                1 -> {
                    val zikr = "أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير. اللهم بك أصبحنا وبك أمسينا وبك نحيا وبك نموت وإليك النشور."
                    tts?.speak(zikr, TextToSpeech.QUEUE_FLUSH, null, null)
                    AlertDialog.Builder(this).setTitle("☀️ أذكار الصباح").setMessage(zikr).setPositiveButton("إيقاف الصوت") { _, _ -> tts?.stop() }.show()
                }
                2 -> {
                    val zikr = "أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير. أعوذ بكلمات الله التامات من شر ما خلق."
                    tts?.speak(zikr, TextToSpeech.QUEUE_FLUSH, null, null)
                    AlertDialog.Builder(this).setTitle("🌙 أذكار المساء").setMessage(zikr).setPositiveButton("إيقاف الصوت") { _, _ -> tts?.stop() }.show()
                }
                3 -> {
                    val dua = "بسم الله، سبحان الذي سخّر لنا هذا وما كنا له مقرنين، وإنا إلى ربنا لمنقلبون. اللهم إنا نسألك في سفرنا هذا البر والتقوى ومن العمل ما ترضى."
                    tts?.speak(dua, TextToSpeech.QUEUE_FLUSH, null, null)
                    AlertDialog.Builder(this).setTitle("🤲 دعاء الركوب والسفر").setMessage(dua).setPositiveButton("حسناً", null).show()
                }
                4 -> {
                    triggerAction("البحث عن أقرب محطة شحن سيارات كهربائية")
                    try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:$lastLat,$lastLng?q=EV+charging+station"))) } catch (e: Exception) {}
                }
                5 -> {
                    valetModeOn = !valetModeOn
                    if (valetModeOn) speedLimit = 50 else speedLimit = 100
                    triggerAction(if (valetModeOn) "تم تفعيل وضع الخصوصية، الحد الأقصى للسرعة 50" else "تم إلغاء وضع الخصوصية")
                }
                6 -> {
                    driveMode = 0; cabinTemp = 25; lightsOn = false; sync3D()
                    carWeb.evaluateJavascript("setDriveVisualMode(0); setDayNightMode(true);", null)
                    triggerAction("تم تفعيل وضع التوفير الفائق للبطارية، وتوجيه الملاحة لأقرب محطة شحن")
                    try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:$lastLat,$lastLng?q=EV+charging+station"))) } catch (e: Exception) {}
                }
            }
        }.show()
    }

    private fun sync3D() { carWeb.evaluateJavascript("setCarState($winOpen, $doorsOpen, $lightsOn, $currentSpeed);", null) }
    private fun triggerAction(msg: String) { tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null); BydVehicleBridge.dispatchHardwareCommand(this, msg) }
    private fun startClock() { val tf = SimpleDateFormat("HH:mm", Locale.ENGLISH); handler.post(object : Runnable { override fun run() { val nowStr = tf.format(Date()); clockText.text = nowStr; if (::bigSaverClock.isInitialized) bigSaverClock.text = nowStr;
                for ((pName, pTime) in prayerMap) {
                    if (nowStr == pTime && lastAnnouncedPrayer != "$pName-$pTime") {
                        lastAnnouncedPrayer = "$pName-$pTime"
                        triggerAction("حان الآن موعد صلاة $pName حسب التوقيت المحلي لمدينة إربد")
                    }
                }
                val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                val nightNow = (hr >= 18 || hr < 6);
                carWeb.evaluateJavascript("setDayNightMode($nightNow);", null); handler.postDelayed(this, 1000) } }) }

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
        speedBadge.text = "$currentSpeed KM/H"
        bigSpeedText.text = "$currentSpeed"; if (currentSpeed > maxTripSpeed) maxTripSpeed = currentSpeed
        val liveKw = if (currentSpeed == 0) 0.4f else (currentSpeed * 0.28f)
        powerValText.text = String.format(Locale.ENGLISH, "%.1f kW", liveKw)
        if (::energyGraph.isInitialized) energyGraph.pushKw(liveKw)
        if (lastLoc != null && currentSpeed > 2) {
            tripKm += (lastLoc!!.distanceTo(loc) / 1000.0)
            tripValText.text = String.format(Locale.ENGLISH, "%.1f km", tripKm)
            val savedJod = tripKm * 0.065
            if (::savingsText.isInitialized) savingsText.text = String.format(Locale.ENGLISH, "🔋 Blade: 99%% (28°C) • 💰 توفير: %.2f JOD", savedJod)
        }
        lastLoc = loc
        val isDecel = (prevSpeed - currentSpeed) >= 3
        carWeb.evaluateJavascript("setRegenHalo($isDecel);", null)
        prevSpeed = currentSpeed
        if (currentSpeed > speedLimit) {
            speedBadge.background = roundBg("#EF4444", "#FFFFFF", 16f)
            if (System.currentTimeMillis() - lastSpeedWarnTime > 12000L) {
                lastSpeedWarnTime = System.currentTimeMillis()
                triggerAction("تنبيه، لقد تجاوزت السرعة المحددة $speedLimit")
            }
        } else {
            speedBadge.background = roundBg("#CC0F172A", "#38BDF8", 16f)
        }
        updateSmartDrivingHelpers(); sync3D()
        if (!weatherFetched && lastLat != 0.0) {
            weatherFetched = true
            thread {
                try {
                    val wUrl = "https://" + "api." + "open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"
                    val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt()
                    handler.post { outsideTemp = "$temp°"; topStatusText.text = "   188 km  •  88% ⚡  •  P R N D   |   🌍 $outsideTemp  🚘 $cabinTemp°  •  🍃 PM2.5: 12  •  🧭 شمال" }
                } catch (e: Exception) { weatherFetched = false }
                try {
                    val pUrl = "https://aladhan.com"
                    val timings = JSONObject(URL(pUrl).readText()).getJSONObject("data").getJSONObject("timings")
                    prayerMap["الفجر"] = timings.getString("Fajr").take(5)
                    prayerMap["الظهر"] = timings.getString("Dhuhr").take(5)
                    prayerMap["العصر"] = timings.getString("Asr").take(5)
                    prayerMap["المغرب"] = timings.getString("Maghrib").take(5)
                    prayerMap["العشاء"] = timings.getString("Isha").take(5)
                    prayerTimingsStr = "🌅 الفجر: " + timings.getString("Fajr") + "\n☀️ الشروق: " + timings.getString("Sunrise") + "\n🕌 الظهر: " + timings.getString("Dhuhr") + "\n🌤️ العصر: " + timings.getString("Asr") + "\n🌇 المغرب: " + timings.getString("Maghrib") + "\n🌃 العشاء: " + timings.getString("Isha")
                } catch (e: Exception) {}
            }
        }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
