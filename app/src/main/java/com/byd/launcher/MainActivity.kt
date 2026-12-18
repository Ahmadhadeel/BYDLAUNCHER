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
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.view.*
import android.webkit.*
import android.widget.*
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.min

class SpeedCircleView(context: Context) : View(context) {
    var speedVal = 0
    private val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.argb(90, 255, 255, 255) }
    private val innerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.argb(45, 56, 189, 248) }
    private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); textAlign = Paint.Align.CENTER }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height).toFloat(); if (s <= 0) return
        val cx = width / 2f; val cy = height / 2f; val r = s * 0.44f
        canvas.drawCircle(cx, cy, r, innerGlow)
        canvas.drawCircle(cx, cy, r, outerRing)
        numPaint.textSize = s * 0.36f
        unitPaint.textSize = s * 0.13f
        canvas.drawText(speedVal.toString(), cx, cy + numPaint.textSize * 0.22f, numPaint)
        canvas.drawText("km/h", cx, cy + numPaint.textSize * 0.56f, unitPaint)
    }
}

class MiniTopCarTpms(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f; val bw = w * 0.34f; val bh = h * 0.42f
        p.color = Color.WHITE
        canvas.drawRoundRect(RectF(cx - bw, cy - bh, cx + bw, cy + bh), 16f, 16f, p)
        p.color = Color.parseColor("#0F172A")
        canvas.drawRoundRect(RectF(cx - bw * 0.72f, cy - bh * 0.45f, cx + bw * 0.72f, cy + bh * 0.65f), 10f, 10f, p)
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var carWeb: WebView
    private lateinit var clockText: TextView
    private lateinit var speedDial: SpeedCircleView
    private lateinit var tripDistText: TextView
    private lateinit var tripTimeText: TextView; private lateinit var tripKwhText: TextView; private lateinit var currDistText: TextView; private lateinit var currKwhText: TextView
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var currentSpeed = 0; private var tripKm = 0.0; private var lastLoc: Location? = null
    private var startTimeMs = System.currentTimeMillis(); private var cabinTemp = 24; private var fanSpeed = 3; private var frontOn = false; private var defrostOn = false; private var seatMode = 0; private var doorsLocked = true; private var engineSoundOn = false; private var engineProfile = 0; private var currentGear = "P"; private val gearViews = mutableMapOf<String, TextView>(); private var currentGear = "P"; private val gearViews = mutableMapOf<String, TextView>(); private var isDayMode = false; private var manualThemeOverride = false; private lateinit var dayNightBtn: TextView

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
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(v: WebView, req: WebResourceRequest) = assetLoader.shouldInterceptRequest(req.url)
            }
            loadUrl("https://" + "appassets.androidplatform.net" + "/assets/car3d.html")
        }
        root.addView(carWeb)

        val mainLayer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(18, 10, 18, 10)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(8, 0, 8, 6) }
        clockText = TextView(this).apply { text = "7:15 AM"; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        val btLabel = TextView(this).apply {
            text = "   🎵 Bluetooth"; textSize = 13f; setTextColor(Color.parseColor("#E2E8F0")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val sysIcons = TextView(this).apply {
            text = if (BydVehicleBridge.isRealBydCar) "🟢 CAN-BUS   ᛒ   📶   👤" else "🔵 READY   ᛒ   📶   👤"
            textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        }
        dayNightBtn = TextView(this).apply {
            text = "🌙 ليل"; textSize = 11.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 4, 10, 4)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener {
                manualThemeOverride = true
                isDayMode = !isDayMode
                text = if (isDayMode) "☀️ نهار" else "🌙 ليل"
                carWeb.evaluateJavascript("setDayMode($isDayMode);", null)
                speak(if (isDayMode) "تفعيل الوضع النهاري" else "تفعيل الوضع الليلي")
            }
        }
        val engineBtn = TextView(this).apply {
            text = "🏎️ صوت"; textSize = 11.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 4, 10, 4)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                engineSoundOn = !engineSoundOn
                background = glassBg(if (engineSoundOn) "#AAEF4444" else "#551E3A5F", if (engineSoundOn) "#FCA5A5" else "#55FFFFFF", 14f)
                speak(if (engineSoundOn) "تم تشغيل صوت المحرك الرياضي" else "تم إيقاف صوت المحرك")
            }
            setOnLongClickListener {
                val profiles = arrayOf("🔥 هدير محرك V8 أمريكي عميق", "⚡ صفير توربيني مستقبلي (EV Turbo)", "🏁 صوت سيارة فورمولا عالي التردد")
                AlertDialog.Builder(this@MainActivity).setTitle("🏎️ اختر صوت المحرك").setItems(profiles) { _, w ->
                    engineProfile = w; engineSoundOn = true
                    background = glassBg("#AAEF4444", "#FCA5A5", 14f)
                    speak("تم تفعيل ${profiles[w]}")
                }.show()
                true
            }
        }
        topBar.addView(clockText); topBar.addView(btLabel); topBar.addView(engineBtn); topBar.addView(dayNightBtn); topBar.addView(sysIcons)
        mainLayer.addView(topBar)

        val bodyRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }

        val leftCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.28f) }

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassBg("#661E3A5F", "#44FFFFFF", 22f); setPadding(12, 8, 12, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.35f).apply { setMargins(0, 0, 0, 6) }
        }
        val stHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        stHead.addView(TextView(this).apply { text = "🚘 Status"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        stHead.addView(TextView(this).apply { text = "❄️ 7°C"; textSize = 11f; setTextColor(Color.WHITE); background = glassBg("#440F172A", "#44FFFFFF", 12f); setPadding(8, 2, 8, 2) })
        statusCard.addView(stHead)

        speedDial = SpeedCircleView(this).apply { layoutParams = LinearLayout.LayoutParams(135, 135).apply { gravity = Gravity.CENTER } }
        statusCard.addView(speedDial)
        val prndRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("P", "R", "N", "D").forEach { g ->
            val gv = TextView(this).apply {
                text = if (g == "P") "[ P ]" else g; textSize = 12f
                setTextColor(if (g == "P") Color.parseColor("#38BDF8") else Color.parseColor("#CBD5E1"))
                typeface = Typeface.DEFAULT_BOLD; setPadding(10, 2, 10, 2)
                setOnClickListener { applyGearChange(g) }
            }
            gearViews[g] = gv; prndRow.addView(gv)
        }
        statusCard.addView(prndRow)
        statusCard.addView(TextView(this).apply { text = "⛽ Range: ${BydVehicleBridge.getEvRangeKm()}.0 km\n🔋 Battery: ${BydVehicleBridge.getBatterySoc()}%   |   Fuel: --"; textSize = 10.5f; setTextColor(Color.WHITE); setPadding(0, 4, 0, 0) })
        leftCol.addView(statusCard)

        val tpmsCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = glassBg("#661E3A5F", "#44FFFFFF", 22f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.72f).apply { setMargins(0, 0, 0, 6) }
        }
        tpmsCard.addView(TextView(this).apply { text = "FL  2.3 bar\n\nRL  2.0 bar"; textSize = 10.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        tpmsCard.addView(MiniTopCarTpms(this).apply { layoutParams = LinearLayout.LayoutParams(54, 78).apply { setMargins(12, 0, 12, 0) } })
        tpmsCard.addView(TextView(this).apply { text = "2.4 bar  FR\n\n2.4 bar  RR"; textSize = 10.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        leftCol.addView(tpmsCard)

        val mediaCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = glassBg("#7738BDF8", "#66FFFFFF", 22f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.75f).apply { setMargins(0, 0, 0, 6) }
        }
        mediaCard.addView(TextView(this).apply { text = "Not Provided\nUnknown singer"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER })
        val mBtns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 6, 0, 0) }
        listOf(KeyEvent.KEYCODE_MEDIA_PREVIOUS to "⏮", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "⏸", KeyEvent.KEYCODE_MEDIA_NEXT to "⏭").forEach { (code, ico) ->
            mBtns.addView(TextView(this).apply {
                text = ico; textSize = 15f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(14, 4, 14, 4)
                setOnClickListener { val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager; val t = SystemClock.uptimeMillis(); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0)); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0)) }
            })
        }
        mediaCard.addView(mBtns); leftCol.addView(mediaCard)

        val toolsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        toolsRow.addView(TextView(this).apply { text = "⊞ Tools"; textSize = 11f; setTextColor(Color.WHITE); background = glassBg("#661E3A5F", "#44FFFFFF", 14f); setPadding(12, 8, 12, 8); setOnClickListener { showToolsMenuDialog() } })
        toolsRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        toolsRow.addView(TextView(this).apply { text = "+ Add"; textSize = 11f; setTextColor(Color.WHITE); background = glassBg("#661E3A5F", "#44FFFFFF", 14f); setPadding(12, 8, 12, 8); setOnClickListener { openInstalledAppsDialog() } })
        leftCol.addView(toolsRow)
        val centerCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.48f).apply { setMargins(10, 0, 10, 0) } }

        val winPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = glassBg("#660F172A", "#44FFFFFF", 20f); setPadding(10, 8, 10, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 8) }
        }
        val winBtnsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("FL 0%", "FR 0%", "RL 0%", "RR 0%", "SHADE").forEachIndexed { idx, lbl ->
            winBtnsRow.addView(TextView(this).apply {
                text = lbl; textSize = 10f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                background = glassBg("#551E3A5F", "#55FFFFFF", 12f); setPadding(10, 8, 10, 8)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(3, 0, 3, 0) }
                setOnClickListener {
                    if (idx == 4) { BydVehicleBridge.setSunroofLevel(2); carWeb.evaluateJavascript("setSunroofState(2);", null); speak("فتح الستارة البانورامية") }
                    else { BydVehicleBridge.setAllWindows(true); carWeb.evaluateJavascript("setCarState(true, false, true, $currentSpeed);", null); speak("فتح النوافذ") }
                }
            })
        }
        winPanel.addView(winBtnsRow)
        winPanel.addView(TextView(this).apply { text = "Hold a window button to open"; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, 4, 0, 0) })
        centerCol.addView(winPanel)

        val navDock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = glassBg("#771E3A5F", "#66FFFFFF", 24f); setPadding(12, 8, 12, 8)
        }
        navDock.addView(dockPill("🚘 Vehicle", true) { speak("لوحة تحكم المركبة") })
        navDock.addView(dockPill("🧭 Navigation", false) { try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q="))) } catch (e: Exception) {} })
        navDock.addView(dockPill("⚙️ Settings", false) { openInstalledAppsDialog() })
        centerCol.addView(navDock)

        val rightCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.26f) }
        val tripCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassBg("#661E3A5F", "#44FFFFFF", 22f); setPadding(12, 10, 12, 8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        tripCard.addView(TextView(this).apply { text = "📈 Trip Tracking"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })

        fun metricCell(lbl: String, initVal: String): Pair<LinearLayout, TextView> {
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply { text = lbl; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")) })
            val vTxt = TextView(this).apply { text = initVal; textSize = 12.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
            col.addView(vTxt)
            return col to vTxt
        }

        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 6, 0, 2) }
        val (cDist, vDist) = metricCell("🛣️ Distance", "0.00 km"); tripDistText = vDist
        val (cTime, vTime) = metricCell("🕒 Time", "00:00"); tripTimeText = vTime
        r1.addView(cDist); r1.addView(cTime); tripCard.addView(r1)

        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 2) }
        val (cEvHev, _) = metricCell("🌿 EV / HEV", "-- / --")
        val (cFuel, _) = metricCell("⛽ Fuel", "--")
        r2.addView(cEvHev); r2.addView(cFuel); tripCard.addView(r2)

        val r3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 6) }
        val (cL100, _) = metricCell("📊 L/100km", "--")
        val (cKwh, vKwh) = metricCell("⚡ EV Energy", "0.0 kWh"); tripKwhText = vKwh
        r3.addView(cL100); r3.addView(cKwh); tripCard.addView(r3)

        val soc = BydVehicleBridge.getBatterySoc()
        tripCard.addView(TextView(this).apply { text = "Mode EV • Engine --"; textSize = 10f; setTextColor(Color.parseColor("#E2E8F0")); typeface = Typeface.DEFAULT_BOLD })
        val barRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 3, 0, 6) }
        val barTrack = FrameLayout(this).apply { background = glassBg("#440F172A", "#33FFFFFF", 6f); layoutParams = LinearLayout.LayoutParams(0, 10, 1f).apply { setMargins(0, 0, 8, 0) } }
        barTrack.addView(View(this).apply { background = glassBg("#FF38BDF8", "#00000000", 6f); layoutParams = FrameLayout.LayoutParams((soc * 1.4).toInt(), ViewGroup.LayoutParams.MATCH_PARENT) })
        barRow.addView(barTrack)
        barRow.addView(TextView(this).apply { text = "$soc%"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        tripCard.addView(barRow)

        // جدول Monthly Summary (PREV vs CURR)
        val hdr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 2) }
        hdr.addView(TextView(this).apply { text = "Monthly Summary"; textSize = 10f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f) })
        hdr.addView(TextView(this).apply { text = "PREV"; textSize = 9f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) })
        hdr.addView(TextView(this).apply { text = "CURR"; textSize = 9f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) })
        tripCard.addView(hdr)

        fun summaryRow(label: String, prev: String, curr: String): TextView {
            val rw = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 1, 0, 1) }
            rw.addView(TextView(this).apply { text = label; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f) })
            rw.addView(TextView(this).apply { text = prev; textSize = 9.5f; setTextColor(Color.WHITE); gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) })
            val cTxt = TextView(this).apply { text = curr; textSize = 9.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f) }
            rw.addView(cTxt); tripCard.addView(rw)
            return cTxt
        }
        currDistText = summaryRow("🛣️ Distance (km)", "0.0", "41.7")
        summaryRow("⛽ Fuel (L)", "0.0", "0.0")
        currKwhText = summaryRow("⚡ EV (kWh)", "0.0", "7.2")
        summaryRow("💰 Cost (JOD)", "0.00", "1.15")

        tripCard.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f) })
        val botIcons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL or Gravity.END }
        botIcons.addView(TextView(this).apply { text = "🚪 Door   💺 Belt   "; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1")) })
        botIcons.addView(TextView(this).apply {
            text = "🔒"; textSize = 14f; background = glassBg("#660F172A", "#55FFFFFF", 12f); setPadding(10, 6, 10, 6)
            setOnClickListener { doorsLocked = !doorsLocked; BydVehicleBridge.setDoorLock(!doorsLocked); speak(if (doorsLocked) "تم قفل الأبواب" else "تم فتح قفل الأبواب") }
        })
        tripCard.addView(botIcons)
        rightCol.addView(tripCard)

        bodyRow.addView(leftCol); bodyRow.addView(centerCol); bodyRow.addView(rightCol)
        mainLayer.addView(bodyRow)

        val bottomAcBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 6, 0, 0) }
        val tempLbl = TextView(this).apply { text = "  $cabinTemp°C  "; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        bottomAcBar.addView(acStepBtn("❮") { cabinTemp = (cabinTemp - 1).coerceAtLeast(16); tempLbl.text = "  $cabinTemp°C  "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })
        bottomAcBar.addView(tempLbl)
        bottomAcBar.addView(acStepBtn("❯") { cabinTemp = (cabinTemp + 1).coerceAtMost(30); tempLbl.text = "  $cabinTemp°C  "; BydVehicleBridge.setAcTemperature(cabinTemp); speak("الحرارة $cabinTemp") })
        val seatBtn = TextView(this).apply {
            text = "💺 المقاعد"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(8, 0, 6, 0) }
            setOnClickListener {
                seatMode = (seatMode + 1) % 3
                text = when (seatMode) { 1 -> "🔥 تدفئة"; 2 -> "❄️ تبريد"; else -> "💺 المقاعد" }
                background = glassBg(when (seatMode) { 1 -> "#88EF4444"; 2 -> "#8838BDF8"; else -> "#551E3A5F" }, "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, text.toString()); speak(text.toString())
            }
        }
        val frontBtn = TextView(this).apply {
            text = "♨️ Front"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                frontOn = !frontOn
                background = glassBg(if (frontOn) "#88F59E0B" else "#551E3A5F", "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, if (frontOn) "تشغيل Front" else "إطفاء Front")
                speak(if (frontOn) "تشغيل مزيل الضباب الأمامي" else "إطفاء مزيل الضباب الأمامي")
            }
        }
        val fanLbl = TextView(this).apply { text = " 🌀 $fanSpeed "; textSize = 13f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD }
        val defrostBtn = TextView(this).apply {
            text = "🧊 Defrost"; textSize = 11f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 6, 10, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(6, 0, 0, 0) }
            setOnClickListener {
                defrostOn = !defrostOn
                background = glassBg(if (defrostOn) "#88EF4444" else "#551E3A5F", "#88FFFFFF", 14f)
                BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, if (defrostOn) "تشغيل Defrost" else "إطفاء Defrost")
                speak(if (defrostOn) "تشغيل إزالة الصقيع الخلفي" else "إطفاء إزالة الصقيع الخلفي")
            }
        }
        bottomAcBar.addView(acStepBtn("➖") { fanSpeed = (fanSpeed - 1).coerceAtLeast(1); fanLbl.text = " 🌀 $fanSpeed "; BydVehicleBridge.dispatchHardwareCommand(this, "المروحة $fanSpeed"); speak("المروحة $fanSpeed") })
        bottomAcBar.addView(fanLbl)
        bottomAcBar.addView(acStepBtn("➕") { fanSpeed = (fanSpeed + 1).coerceAtMost(7); fanLbl.text = " 🌀 $fanSpeed "; BydVehicleBridge.dispatchHardwareCommand(this, "المروحة $fanSpeed"); speak("المروحة $fanSpeed") })
        bottomAcBar.addView(seatBtn); bottomAcBar.addView(frontBtn); bottomAcBar.addView(defrostBtn)
        mainLayer.addView(bottomAcBar)

        root.addView(mainLayer)
        setContentView(root)
        startClock(); setupGPS(); startEngineSoundLoop()
    }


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

    private fun glassBg(fill: String, stroke: String, r: Float) = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE; cornerRadius = r; setColor(Color.parseColor(fill)); setStroke(2, Color.parseColor(stroke)) }
    private fun dockPill(t: String, active: Boolean, fn: () -> Unit) = TextView(this).apply {
        text = t; textSize = 11.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(14, 8, 14, 8)
        background = glassBg(if (active) "#8838BDF8" else "#00000000", "#00000000", 18f)
        setOnClickListener { fn() }
    }
    private fun acStepBtn(t: String, fn: () -> Unit) = TextView(this).apply { text = t; textSize = 15f; setTextColor(Color.WHITE); setPadding(16, 4, 16, 4); setOnClickListener { fn() } }
    private fun speak(m: String) { tts?.speak(m, TextToSpeech.QUEUE_FLUSH, null, null) }


    private fun showCustomIcStudio() {
        val dlg = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#F1F5F9")); setPadding(22, 16, 22, 16)
        }

        val hdr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        titleCol.addView(TextView(this).apply { text = "🎛️  Custom IC"; textSize = 18f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD })
        titleCol.addView(TextView(this).apply {
            text = if (BydVehicleBridge.isRealBydCar) "🟢 Vehicle data connected" else "🔵 Vehicle data connected (Preview)"
            textSize = 11f; setTextColor(Color.parseColor("#0284C7"))
        })
        hdr.addView(titleCol)
        hdr.addView(TextView(this).apply {
            text = "✕"; textSize = 18f; setTextColor(Color.parseColor("#334155")); setPadding(18, 8, 18, 8)
            background = glassBg("#E2E8F0", "#CBD5E1", 20f); setOnClickListener { dlg.dismiss() }
        })
        root.addView(hdr)

        val themesRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 12, 0, 12) }
        val previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = glassBg("#FFFFFF", "#CBD5E1", 24f); setPadding(18, 16, 18, 16)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }

        val themes = listOf(
            Triple("🔵 Midnight Pulse", "#0F172A", "#38BDF8"),
            Triple("🔴 Carbon GT", "#18181B", "#EF4444"),
            Triple("🟢 Aurora Flow", "#064E3B", "#10B981"),
            Triple("🟡 Obsidian Gold", "#1C1917", "#F59E0B"),
            Triple("🩵 Arctic Horizon", "#F8FAFC", "#0284C7"),
            Triple("🟣 Nebula X", "#1E1B4B", "#A855F7")
        )
        val icTextColor = Color.parseColor("#0F172A")
        val icTexts = mutableListOf<TextView>()

        themes.forEachIndexed { idx, (name, bgHex, accentHex) ->
            themesRow.addView(TextView(this).apply {
                text = name; textSize = 11f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD
                background = glassBg(if (idx == 4) "#DBEAFE" else "#FFFFFF", accentHex, 18f); setPadding(14, 8, 14, 8)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
                setOnClickListener {
                    previewCard.background = glassBg(bgHex, accentHex, 24f)
                    val isDark = (idx != 4)
                    icTexts.forEach { it.setTextColor(if (isDark) Color.WHITE else Color.parseColor("#0F172A")) }
                    speak("تم اختيار سمة $name")
                }
            })
        }
        root.addView(themesRow)

        val midRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        val sideCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(190, ViewGroup.LayoutParams.MATCH_PARENT).apply { setMargins(0, 0, 14, 0) } }
        val sideTabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, 10) }
        listOf("Widgets", "Layout", "Appearance").forEachIndexed { i, t ->
            sideTabs.addView(TextView(this).apply {
                text = t; textSize = 10.5f; setTextColor(if (i == 0) Color.parseColor("#0284C7") else Color.parseColor("#64748B")); typeface = Typeface.DEFAULT_BOLD
                setPadding(8, 6, 8, 6)
            })
        }
        sideCol.addView(sideTabs)
        sideCol.addView(TextView(this).apply { text = "⊞ Widgets"; textSize = 14f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD; setPadding(4, 4, 4, 6) })
        sideCol.addView(TextView(this).apply { text = "Choose Edit layout to select, drag, and customize widgets directly on the preview."; textSize = 11f; setTextColor(Color.parseColor("#64748B")); setPadding(4, 0, 4, 0) })
        midRow.addView(sideCol)

        val icLeft = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f) }
        val bydBadge = TextView(this).apply { text = "BYD  |  SONG PLUS"; textSize = 11f; setTextColor(icTextColor); typeface = Typeface.DEFAULT_BOLD; icTexts.add(this) }
        val spdBig = TextView(this).apply { text = "SPEED\n$currentSpeed\nkm/h"; textSize = 24f; setTextColor(icTextColor); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 18, 0, 0); icTexts.add(this) }
        icLeft.addView(bydBadge); icLeft.addView(spdBig)

        val icCenter = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.1f) }
        val ovTitle = TextView(this).apply { text = "DRIVE OVERVIEW\n⚡ ${BydVehicleBridge.getEvRangeKm()} km   •   0.4 kWh"; textSize = 11f; setTextColor(icTextColor); gravity = Gravity.CENTER; icTexts.add(this) }
        val carTop = MiniTopCarTpms(this).apply { layoutParams = LinearLayout.LayoutParams(70, 105).apply { setMargins(0, 12, 0, 12) } }
        val odoTxt = TextView(this).apply { text = "ODO: 4716.4 km"; textSize = 11f; setTextColor(icTextColor); typeface = Typeface.DEFAULT_BOLD; icTexts.add(this) }
        icCenter.addView(ovTitle); icCenter.addView(carTop); icCenter.addView(odoTxt)

        val icRight = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f) }
        val batRange = TextView(this).apply { text = "${BydVehicleBridge.getBatterySoc()}%    ${BydVehicleBridge.getEvRangeKm()} km   •   🌡️ 11°C"; textSize = 14f; setTextColor(icTextColor); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; icTexts.add(this) }
        val tpmsTxt = TextView(this).apply { text = "TYRE PRESSURES (BAR)\nFL 2.3   |   FR 2.4\nRL 2.0   |   RR 2.4"; textSize = 11.5f; setTextColor(icTextColor); gravity = Gravity.CENTER; setPadding(0, 16, 0, 0); icTexts.add(this) }
        icRight.addView(batRange); icRight.addView(tpmsTxt)

        previewCard.addView(icLeft); previewCard.addView(icCenter); previewCard.addView(icRight)
        midRow.addView(previewCard)
        root.addView(midRow)

        val botRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, 12, 0, 0) }
        botRow.addView(TextView(this).apply {
            text = "↺ Restore OEM IC"; textSize = 12f; setTextColor(Color.parseColor("#334155")); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#FFFFFF", "#CBD5E1", 16f); setPadding(16, 10, 16, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener { BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, "RESTORE_OEM_IC"); speak("تمت استعادة طبلون الوكالة الأصلي") }
        })
        botRow.addView(TextView(this).apply {
            text = "🎛️ Edit layout"; textSize = 12f; setTextColor(Color.parseColor("#334155")); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#FFFFFF", "#CBD5E1", 16f); setPadding(16, 10, 16, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener { speak("وضع تعديل ترتيب عناصر الطبلون") }
        })
        botRow.addView(TextView(this).apply {
            text = "▶️ Start on IC"; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#0284C7", "#38BDF8", 16f); setPadding(18, 10, 18, 10)
            setOnClickListener { BydVehicleBridge.dispatchHardwareCommand(this@MainActivity, "START_CUSTOM_IC"); speak("تم إرسال تصميم الطبلون إلى شاشة العدادات"); dlg.dismiss() }
        })
        root.addView(botRow)

        dlg.setContentView(root)
        dlg.show()
    }


    private fun showToolsMenuDialog() {
        val items = arrayOf(
            "⊞  Apps",
            "🖼️  Kim Library",
            "🎛️  Widget Studio",
            "⏱️  Custom IC",
            "🛣️  Trip History",
            "⚡  Automation",
            "📁  File Transfer",
            "📹  Live Camera",
            "🎮  Key Mapping"
        )
        AlertDialog.Builder(this)
            .setTitle("⊞ Tools")
            .setItems(items) { _, w ->
                when (w) {
                    0 -> openInstalledAppsDialog()
                    1 -> {
                        val themes = arrayOf("🌙 الوضع الليلي (Night Highway & Towers)", "☀️ الوضع النهاري (Daylight Highway)")
                        AlertDialog.Builder(this).setTitle("🖼️ Kim Library").setItems(themes) { _, t ->
                            manualThemeOverride = true
                            isDayMode = (t == 1)
                            if (::dayNightBtn.isInitialized) dayNightBtn.text = if (isDayMode) "☀️ نهار" else "🌙 ليل"
                            carWeb.evaluateJavascript("setDayMode($isDayMode);", null)
                            speak(themes[t])
                        }.show()
                    }
                    2 -> {
                        val widgets = arrayOf("👁️ إظهار/إخفاء بطاقة Trip Tracking", "🔄 تحديث قراءات البطارية والإطارات")
                        AlertDialog.Builder(this).setTitle("🎛️ Widget Studio").setItems(widgets) { _, idx ->
                            if (idx == 0) speak("تم تحديث إعدادات البطاقات")
                            else speak("نسبة البطارية ${BydVehicleBridge.getBatterySoc()} بالمئة")
                        }.show()
                    }
                    3 -> showCustomIcStudio()
                    4 -> {
                        val summary = "🛣️ المسافة الحالية: ${String.format(Locale.ENGLISH, "%.2f", tripKm)} كم\n⚡ الطاقة المستهلكة: ${String.format(Locale.ENGLISH, "%.1f", tripKm * 0.16)} kWh\n📊 المسافة الشهرية: 41.7 كم"
                        AlertDialog.Builder(this).setTitle("🛣️ Trip History").setMessage(summary).setPositiveButton("حسناً", null).show()
                    }
                    5 -> {
                        val autoOpts = arrayOf("❄️ تشغيل التكييف تلقائياً عند الركوب", "🪟 إغلاق النوافذ تلقائياً عند القفل", "🔗 فتح تطبيق الأتمتة MacroDroid")
                        AlertDialog.Builder(this).setTitle("⚡ Automation").setItems(autoOpts) { _, a ->
                            if (a == 2) {
                                packageManager.getLaunchIntentForPackage("com.arlosoft.macrodroid")?.let { startActivity(it) } ?: speak("تطبيق MacroDroid غير مثبت")
                            } else {
                                speak("تم تفعيل قاعدة الأتمتة بنجاح")
                            }
                        }.show()
                    }
                    6 -> {
                        try { startActivity(Intent("android.intent.action.VIEW").apply { type = "*/*" }) } catch (e: Exception) { openInstalledAppsDialog() }
                    }
                    7 -> {
                        speak("تشغيل الكاميرا الحية")
                        val camIntent = packageManager.getLaunchIntentForPackage("com.byd.avc") ?: packageManager.getLaunchIntentForPackage("com.byd.avm")
                        if (camIntent != null) startActivity(camIntent) else sendBroadcast(Intent("com.byd.action.OPEN_CAMERA_360"))
                    }
                    8 -> {
                        val keys = arrayOf("🎙️ زر الصوت بالمقود -> المساعد الصوتي", "📷 زر الكاميرا بالمقود -> الكاميرا 360", "❄️ زر المفضلة -> تشغيل/إطفاء التكييف")
                        AlertDialog.Builder(this).setTitle("🎮 Key Mapping — أزرار المقود").setItems(keys) { _, k ->
                            speak("تم تعيين ${keys[k]}")
                        }.show()
                    }
                }
            }
            .show()
    }

    private fun openInstalledAppsDialog() {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()
        AlertDialog.Builder(this).setTitle("التطبيقات المثبتة").setItems(names) { _, w -> pm.getLaunchIntentForPackage(apps[w].activityInfo.packageName)?.let { startActivity(it) } }.show()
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
                        1 -> 135.0 + (currentSpeed * 3.1)
                        2 -> 180.0 + (currentSpeed * 4.4)
                        else -> 52.0 + (currentSpeed * 1.45)
                    }
                    for (i in buffer.indices) {
                        phase += (2.0 * Math.PI * freq) / sampleRate
                        val wave = Math.sin(phase) * 0.6 + Math.sin(phase * 2.0) * 0.3 + Math.sin(phase * 0.5) * 0.2
                        buffer[i] = (wave * 11500).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                } else {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
                    Thread.sleep(200)
                }
            }
        }
    }

    private fun startClock() {
        val tf = SimpleDateFormat("h:mm a", Locale.ENGLISH)
        handler.post(object : Runnable {
            override fun run() {
                clockText.text = tf.format(Date())
                if (!manualThemeOverride && ::dayNightBtn.isInitialized) {
                    val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val shouldBeDay = (hr in 6..17)
                    if (shouldBeDay != isDayMode) {
                        isDayMode = shouldBeDay
                        dayNightBtn.text = if (isDayMode) "☀️ نهار" else "🌙 ليل"
                        carWeb.evaluateJavascript("setDayMode($isDayMode);", null)
                    }
                }
                val mins = ((System.currentTimeMillis() - startTimeMs) / 60000).toInt()
                tripTimeText.text = String.format(Locale.ENGLISH, "%02d:%02d", mins / 60, mins % 60)
                val realG = BydVehicleBridge.getCurrentGear(this@MainActivity)
                if (realG.isNotEmpty() && realG != currentGear) applyGearChange(realG)
                val realG = BydVehicleBridge.getCurrentGear(this@MainActivity)
                if (realG.isNotEmpty() && realG != currentGear) applyGearChange(realG)
                handler.postDelayed(this, 1000)
            }
        })
    }

    private fun setupGPS() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101); return }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, this) } catch (e: Exception) {}
    }

    override fun onLocationChanged(loc: Location) {
        currentSpeed = (loc.speed * 3.6).toInt()
        speedDial.speedVal = currentSpeed; speedDial.invalidate()
        if (lastLoc != null && currentSpeed > 2) {
            tripKm += (lastLoc!!.distanceTo(loc) / 1000.0)
            tripDistText.text = String.format(Locale.ENGLISH, "%.2f km", tripKm)
            val kwhUsed = tripKm * 0.16
            if (::tripKwhText.isInitialized) tripKwhText.text = String.format(Locale.ENGLISH, "%.1f kWh", kwhUsed)
            if (::currDistText.isInitialized) currDistText.text = String.format(Locale.ENGLISH, "%.1f", 41.7 + tripKm)
            if (::currKwhText.isInitialized) currKwhText.text = String.format(Locale.ENGLISH, "%.1f", 7.2 + kwhUsed)
        }
        lastLoc = loc
        carWeb.evaluateJavascript("setCarState(false, false, true, $currentSpeed);", null)
    }

    override fun onBackPressed() {}
}
