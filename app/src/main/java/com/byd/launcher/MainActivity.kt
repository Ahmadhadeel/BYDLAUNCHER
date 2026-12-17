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
import android.speech.tts.TextToSpeech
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
    private val bgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 10f; color = Color.parseColor("#CBD5E1") }
    private val fgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND; color = Color.parseColor("#10B981") }
    private val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height).toFloat()
        if (s <= 0) return
        val r = s * 0.36f; val cx = width / 2f; val cy = height / 2f + 6f
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(rect, 0f, 360f, false, bgP)
        canvas.drawArc(rect, -90f, (score / 100f) * 360f, false, fgP)
        txtP.textSize = s * 0.28f
        canvas.drawText(score.toString(), cx, cy + txtP.textSize * 0.35f, txtP)
    }
}

class TpmsVisualView(context: Context) : View(context) {
    var pressures = floatArrayOf(2.5f, 2.5f, 2.4f, 2.5f)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; color = Color.parseColor("#1E293B") }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f + 6f
        val bw = h * 0.22f; val bh = h * 0.38f
        val body = RectF(cx - bw, cy - bh, cx + bw, cy + bh)
        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#93C5FD")
        canvas.drawRoundRect(body, 14f, 14f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.color = Color.parseColor("#2563EB")
        canvas.drawRoundRect(body, 14f, 14f, paint)
        val pts = listOf(Triple(cx - bw * 1.15f, cy - bh * 0.55f, 0), Triple(cx + bw * 1.15f, cy - bh * 0.55f, 1), Triple(cx - bw * 1.15f, cy + bh * 0.55f, 2), Triple(cx + bw * 1.15f, cy + bh * 0.55f, 3))
        txtPaint.textSize = (h * 0.14f).coerceIn(16f, 24f)
        for ((wx, wy, i) in pts) {
            paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#10B981")
            canvas.drawRoundRect(RectF(wx - 5f, wy - 12f, wx + 5f, wy + 12f), 4f, 4f, paint)
            val tx = if (i % 2 == 0) wx - bw * 1.1f else wx + bw * 1.1f
            canvas.drawText(String.format(Locale.ENGLISH, "%.1f", pressures[i]), tx, wy + txtPaint.textSize * 0.35f, txtPaint)
        }
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var carWeb: WebView
    private lateinit var speedNumText: TextView
    private lateinit var tempTopText: TextView
    private lateinit var tripValText: TextView
    private lateinit var powerValText: TextView
    private lateinit var clockText: TextView
    private lateinit var compassTopText: TextView
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var tripKm = 0.0; private var lastLoc: Location? = null
    private var cabinTemp = 22; private var outsideTemp = "25°C"
    private var winOpen = false; private var doorsOpen = false; private var lightsOn = false
    private var lastExecutedCmd = ""; private var weatherFetched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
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

        val uiOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(22, 16, 22, 14)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(6, 0, 6, 8) }
        clockText = TextView(this).apply { textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 2f, Color.BLACK) }
        compassTopText = TextView(this).apply {
            text = "  •  🧭 شمال (N)  •  🍃 PM2.5: 12"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 0f, 2f, Color.BLACK); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        topBar.addView(clockText); topBar.addView(compassTopText)

        val leftCardsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.38f)
        }

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = frostedGlass("#D9F1F5F9", "#FFFFFF")
            setPadding(16, 12, 16, 12)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.66f).apply { setMargins(0, 0, 0, 10) }
        }

        val cardHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val statusLbl = TextView(this).apply {
            text = "🚘 Status"; textSize = 14f; setTextColor(Color.parseColor("#1E293B")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        tempTopText = TextView(this).apply { text = "25°C / 22°C"; textSize = 13f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD }
        cardHeader.addView(statusLbl); cardHeader.addView(tempTopText)

        val spdLbl = TextView(this).apply { text = "Speed"; textSize = 11f; setTextColor(Color.parseColor("#64748B")); gravity = Gravity.CENTER }
        speedNumText = TextView(this).apply { text = "0"; textSize = 42f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
        val kmhTxt = TextView(this).apply { text = "km/h"; textSize = 11f; setTextColor(Color.parseColor("#64748B")); gravity = Gravity.CENTER; setPadding(0, 0, 0, 6) }

        val pillsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        pillsRow.addView(miniStatPill("EV", "88%", "#10B981"))
        val pwrObj = miniStatPill("Power", "0.4 kW", "#0284C7"); powerValText = pwrObj.getChildAt(1) as TextView; pillsRow.addView(pwrObj)
        pillsRow.addView(miniStatPill("Range", "450 km", "#0F172A"))
        val trpObj = miniStatPill("Trip", "0.0 km", "#0F172A"); tripValText = trpObj.getChildAt(1) as TextView; pillsRow.addView(trpObj)

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(0, 8, 0, 0) }
        }
        val tpmsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = frostedGlass("#99FFFFFF", "#E2E8F0"); setPadding(6, 4, 6, 4)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.58f).apply { setMargins(0, 0, 8, 0) }
        }
        tpmsCard.addView(TextView(this).apply { text = "TPMS"; textSize = 10f; setTextColor(Color.parseColor("#475569")); typeface = Typeface.DEFAULT_BOLD })
        tpmsCard.addView(TpmsVisualView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) })

        val scoreCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = frostedGlass("#99FFFFFF", "#E2E8F0"); setPadding(6, 4, 6, 4)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.42f)
        }
        scoreCard.addView(TextView(this).apply { text = "Score"; textSize = 10f; setTextColor(Color.parseColor("#475569")); typeface = Typeface.DEFAULT_BOLD })
        scoreCard.addView(ScoreRingView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) })

        bottomRow.addView(tpmsCard); bottomRow.addView(scoreCard)
        statusCard.addView(cardHeader); statusCard.addView(spdLbl); statusCard.addView(speedNumText); statusCard.addView(kmhTxt); statusCard.addView(pillsRow); statusCard.addView(bottomRow)
        val mediaHvacCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = frostedGlass("#D9F1F5F9", "#FFFFFF")
            setPadding(14, 10, 14, 10)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.34f)
        }
        val mediaRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val playIcon = TextView(this).apply {
            text = "▶"; textSize = 20f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable().apply { cornerRadius = 16f; setColor(Color.parseColor("#0284C7")) }
            layoutParams = LinearLayout.LayoutParams(64, 64)
            setOnClickListener { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
        }
        val songInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(12, 0, 8, 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        songInfo.addView(TextView(this).apply { text = "BYD Media & Climate"; textSize = 13f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD })
        songInfo.addView(TextView(this).apply { text = "اضغط للتحكم بالموسيقى والتكييف"; textSize = 11f; setTextColor(Color.parseColor("#64748B") }))
        val prevBtn = TextView(this).apply { text = "⏮"; textSize = 18f; setPadding(10, 4, 10, 4); setOnClickListener { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) } }
        val nextBtn = TextView(this).apply { text = "⏭"; textSize = 18f; setPadding(10, 4, 10, 4); setOnClickListener { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) } }
        mediaRow.addView(playIcon); mediaRow.addView(songInfo); mediaRow.addView(prevBtn); mediaRow.addView(nextBtn)

        val quickClimateRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) }
        }
        quickClimateRow.addView(glassActionBtn("❄️ تكييف") { showClimateDialog() })
        quickClimateRow.addView(glassActionBtn("💡 إضاءة") { lightsOn = !lightsOn; sync3D(); triggerAction(if (lightsOn) "تشغيل المصابيح" else "إطفاء المصابيح") })
        quickClimateRow.addView(glassActionBtn("🔒 قفل") { doorsOpen = !doorsOpen; sync3D(); triggerAction(if (doorsOpen) "فتح الأبواب" else "قفل الأبواب") })

        mediaHvacCard.addView(mediaRow); mediaHvacCard.addView(quickClimateRow)
        leftCardsCol.addView(statusCard); leftCardsCol.addView(mediaHvacCard)

        val midRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        midRow.addView(leftCardsCol)
        midRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.62f) })

        val bottomDockRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 76).apply { setMargins(0, 8, 0, 0) }
        }
        val dockPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = frostedGlass("#CCF1F5F9", "#FFFFFF"); setPadding(14, 6, 14, 6)
        }
        setupDock(dockPill)
        bottomDockRow.addView(dockPill)
        bottomDockRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        val vehicleBtn = TextView(this).apply {
            text = "🚘 Vehicle"; textSize = 13f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD
            background = frostedGlass("#E6FFFFFF", "#FFFFFF"); setPadding(18, 12, 18, 12)
            setOnClickListener { showClimateDialog() }
        }
        bottomDockRow.addView(vehicleBtn)

        uiOverlay.addView(topBar); uiOverlay.addView(midRow); uiOverlay.addView(bottomDockRow)
        root.addView(uiOverlay)
        setContentView(root)
        startClock(); setupGPS(); startCloudSync()
    }
    private fun frostedGlass(fillHex: String, strokeHex: String) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = 24f; setColor(Color.parseColor(fillHex)); setStroke(2, Color.parseColor(strokeHex))
    }

    private fun miniStatPill(title: String, value: String, valColor: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        background = frostedGlass("#B3FFFFFF", "#E2E8F0"); setPadding(4, 6, 4, 6)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
        addView(TextView(this@MainActivity).apply { text = title; textSize = 10f; setTextColor(Color.parseColor("#64748B")) })
        addView(TextView(this@MainActivity).apply { text = value; textSize = 12f; setTextColor(Color.parseColor(valColor)); typeface = Typeface.DEFAULT_BOLD })
    }

    private fun glassActionBtn(lbl: String, onClick: () -> Unit) = TextView(this).apply {
        text = lbl; textSize = 11f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER; background = frostedGlass("#CCFFFFFF", "#CBD5E1"); setPadding(8, 8, 8, 8)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
        setOnClickListener { onClick() }
    }

    private fun showClimateDialog() {
        val opts = arrayOf(
            "❄️ خفض الحرارة (${cabinTemp - 1}°C)", "🔥 رفع الحرارة (${cabinTemp + 1}°C)",
            "♨️ إزالة ضباب الزجاج الأمامي", "🪞 تدفئة الزجاج الخلفي والمرايا",
            "💺 تبريد / تدفئة مقعد السائق", "💺 تبريد / تدفئة مقعد الراكب", "🎡 تدفئة المقود (الستيرنج)"
        )
        AlertDialog.Builder(this).setTitle("التحكم الذكي بالتكييف والمقاعد").setItems(opts) { _, w ->
            if (w == 0) cabinTemp = (cabinTemp - 1).coerceAtLeast(16)
            if (w == 1) cabinTemp = (cabinTemp + 1).coerceAtMost(30)
            tempTopText.text = "$outsideTemp / ${cabinTemp}°C"
            triggerAction(opts[w])
        }.show()
    }

    private fun showPartControlMenu(part: String) {
        when (part) {
            "ROOF" -> {
                val opts = arrayOf("☀️ فتح الستارة البانورامية", "🌑 إغلاق الستارة البانورامية", "🪟 فتح فتحة السقف بالكامل", "🔒 إغلاق فتحة السقف", "💨 تهوية فتحة السقف")
                AlertDialog.Builder(this).setTitle("السقف البانورامي والستارة").setItems(opts) { _, w ->
                    val lvl = when (w) { 2 -> 2; 0, 4 -> 1; else -> 0 }
                    carWeb.evaluateJavascript("setSunroofState($lvl);", null); triggerAction(opts[w])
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
    private fun sync3D() { carWeb.evaluateJavascript("setCarState($winOpen, $doorsOpen, $lightsOn, $currentSpeed);", null) }
    private fun triggerAction(msg: String) { tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null); sendBroadcast(Intent("com.byd.action.CONTROL").putExtra("cmd", msg)) }
    private fun sendMediaKey(code: Int) { val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager; val t = SystemClock.uptimeMillis(); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0)); am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0)) }

    private fun setupDock(dock: LinearLayout) {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        apps.take(5).forEach { info ->
            dock.addView(ImageView(this).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(52, 52).apply { setMargins(8, 0, 8, 0) }; setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } } })
        }
        val allBtn = TextView(this).apply { text = "⊞"; textSize = 18f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD; setPadding(12, 4, 8, 4); setOnClickListener { showApps(apps) } }
        dock.addView(allBtn)
    }

    private fun showApps(apps: List<android.content.pm.ResolveInfo>) {
        val pm = packageManager; val grid = GridView(this).apply { numColumns = 5; verticalSpacing = 18; horizontalSpacing = 14; setPadding(20, 20, 20, 20); setBackgroundColor(Color.parseColor("#0F172A")) }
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
        speedNumText.text = currentSpeed.toString(); sync3D()
        if (lastLoc != null && currentSpeed > 2) { tripKm += (lastLoc!!.distanceTo(loc) / 1000.0); tripValText.text = String.format(Locale.ENGLISH, "%.1f km", tripKm) }
        lastLoc = loc
        powerValText.text = String.format(Locale.ENGLISH, "%.1f kW", if (currentSpeed == 0) 0.4 else currentSpeed * 0.28)
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "api." + "open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { outsideTemp = "$temp°C"; tempTopText.text = "$outsideTemp / ${cabinTemp}°C" } } catch (e: Exception) { weatherFetched = false } } }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
