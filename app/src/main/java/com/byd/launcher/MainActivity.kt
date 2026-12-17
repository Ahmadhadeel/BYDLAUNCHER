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
import android.webkit.*
import android.widget.*
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class TopCarTpmsView(context: Context) : View(context) {
    var pressures = floatArrayOf(2.5f, 2.5f, 2.4f, 2.5f)
    var temps = intArrayOf(38, 39, 37, 38)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; color = Color.parseColor("#0F172A") }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = Color.parseColor("#64748B") }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f
        val bw = h * 0.17f; val bh = h * 0.37f

        // 1. ظل ناعم تحت السيارة
        paint.style = Paint.Style.FILL; paint.color = Color.argb(35, 15, 23, 42)
        canvas.drawOval(RectF(cx - bw * 1.15f, cy - bh * 1.05f, cx + bw * 1.15f, cy + bh * 1.05f), paint)

        // 2. هيكل BYD الانسيابي الفيروزي المطابق للصورة
        val bodyPath = Path().apply {
            moveTo(cx - bw * 0.65f, cy - bh)
            quadTo(cx, cy - bh * 1.14f, cx + bw * 0.65f, cy - bh)
            quadTo(cx + bw * 1.08f, cy - bh * 0.45f, cx + bw * 0.98f, cy)
            quadTo(cx + bw * 1.08f, cy + bh * 0.55f, cx + bw * 0.78f, cy + bh * 0.96f)
            quadTo(cx, cy + bh * 1.06f, cx - bw * 0.78f, cy + bh * 0.96f)
            quadTo(cx - bw * 1.08f, cy + bh * 0.55f, cx - bw * 0.98f, cy)
            quadTo(cx - bw * 1.08f, cy - bh * 0.45f, cx - bw * 0.65f, cy - bh)
            close()
        }
        paint.shader = LinearGradient(cx - bw, cy - bh, cx + bw, cy + bh, Color.parseColor("#06B6D4"), Color.parseColor("#0284C7"), Shader.TileMode.CLAMP)
        canvas.drawPath(bodyPath, paint); paint.shader = null

        // المرايا الجانبية الفيروزية
        paint.color = Color.parseColor("#0891B2")
        canvas.drawOval(RectF(cx - bw * 1.28f, cy - bh * 0.32f, cx - bw * 0.94f, cy - bh * 0.18f), paint)
        canvas.drawOval(RectF(cx + bw * 0.94f, cy - bh * 0.32f, cx + bw * 1.28f, cy - bh * 0.18f), paint)

        // الزجاج الأمامي والسقف البانورامي الأسود
        val glassPath = Path().apply {
            moveTo(cx - bw * 0.60f, cy - bh * 0.40f)
            quadTo(cx, cy - bh * 0.54f, cx + bw * 0.60f, cy - bh * 0.40f)
            lineTo(cx + bw * 0.54f, cy + bh * 0.72f)
            quadTo(cx, cy + bh * 0.82f, cx - bw * 0.54f, cy + bh * 0.72f)
            close()
        }
        paint.color = Color.parseColor("#0F172A")
        canvas.drawPath(glassPath, paint)

        // 3. قراءات ضغط الإطارات + درجة حرارة كل إطار في الزوايا الأربع
        val corners = listOf(
            Triple(cx - bw * 1.75f, cy - bh * 0.58f, 0),
            Triple(cx + bw * 1.75f, cy - bh * 0.58f, 1),
            Triple(cx - bw * 1.75f, cy + bh * 0.58f, 2),
            Triple(cx + bw * 1.75f, cy + bh * 0.58f, 3)
        )
        valPaint.textSize = (h * 0.075f).coerceIn(22f, 36f)
        subPaint.textSize = (h * 0.045f).coerceIn(14f, 22f)
        for ((tx, ty, idx) in corners) {
            canvas.drawText(String.format(Locale.ENGLISH, "%.1f", pressures[idx]), tx, ty, valPaint)
            canvas.drawText("${temps[idx]}°", tx, ty + subPaint.textSize * 1.35f, subPaint)
        }
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var carWeb: WebView
    private lateinit var clockText: TextView
    private lateinit var topStatusText: TextView
    private lateinit var pageFlipper: ViewFlipper
    private val pageDots = mutableListOf<View>()
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var cabinTemp = 24; private var outsideTemp = "29°"
    private var winOpen = false; private var doorsOpen = false; private var lightsOn = false
    private var frontDefrost = false; private var rearMirrorHeat = false; private var steeringHeat = false
    private var drvSeat = 0; private var pasSeat = 0; private var fanSpeed = 3
    private var lastExecutedCmd = ""; private var weatherFetched = false; private var downX = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#0B0F19")); setPadding(16, 10, 16, 10) }

        // الشريط العلوي النظيف (الساعة + المدى والبطارية + الحرارة + البوصلة)
        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(10, 0, 10, 8) }
        clockText = TextView(this).apply { textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        topStatusText = TextView(this).apply {
            text = "   188 km  •  88% ⚡  •  P R N D   |   🌍 29°  🏠 24°  •  🍃 PM2.5: 12  •  🧭 شمال"
            textSize = 13f; setTextColor(Color.parseColor("#CBD5E1")); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val speedBadge = TextView(this).apply {
            text = "0 KM/H"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#1E293B", "#38BDF8", 16f); setPadding(14, 6, 14, 6)
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(speedBadge)

        val mainSplit = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }

        // البطاقة اليسرى القابلة للسحب بين 3 صفحات (مطابقة لتصميم الصورة)
        val leftCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#F8FAFC", "#E2E8F0", 26f)
            setPadding(14, 10, 14, 12)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.38f).apply { setMargins(0, 0, 12, 0) }
        }

        // مؤشر النقاط الثلاث في أعلى البطاقة للتنقل باللمس أو السحب
        val dotsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 2, 0, 8) }
        pageDots.clear()
        for (i in 0..2) {
            val dot = View(this).apply {
                background = roundBg(if (i == 0) "#0284C7" else "#CBD5E1", "#00000000", 6f)
                layoutParams = LinearLayout.LayoutParams(24, 6).apply { setMargins(4, 0, 4, 0) }
                setOnClickListener { switchToPage(i) }
            }
            pageDots.add(dot); dotsRow.addView(dot)
        }
        leftCard.addView(dotsRow)

        pageFlipper = object : ViewFlipper(this) {
            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                when (ev.action) {
                    MotionEvent.ACTION_DOWN -> downX = ev.x
                    MotionEvent.ACTION_UP -> {
                        val diff = ev.x - downX
                        if (diff < -60) { switchToPage((displayedChild + 1) % 3); return true }
                        if (diff > 60) { switchToPage((displayedChild + 2) % 3); return true }
                    }
                }
                return super.onInterceptTouchEvent(ev)
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }

        pageFlipper.addView(buildPage1Tpms())
        pageFlipper.addView(buildPage2Climate())
        pageFlipper.addView(buildPage3Apps())
        leftCard.addView(pageFlipper)

        // النصف الأيمن: مجسم سيارتك الحقيقي 2024 BYD Seal U 3D
        val right3DBox = FrameLayout(this).apply {
            background = roundBg("#0F172A", "#1E293B", 26f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.62f)
        }
        val assetLoader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        carWeb = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.parseColor("#0F172A"))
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
        right3DBox.addView(carWeb)

        mainSplit.addView(leftCard); mainSplit.addView(right3DBox)
        root.addView(topBar); root.addView(mainSplit)
        setContentView(root)
        startClock(); setupGPS(); startCloudSync()
    }
    private fun switchToPage(idx: Int) {
        pageFlipper.displayedChild = idx
        pageDots.forEachIndexed { i, v -> v.background = roundBg(if (i == idx) "#0284C7" else "#CBD5E1", "#00000000", 6f) }
    }

    private fun buildPage1Tpms(): View {
        val p1 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        p1.addView(TopCarTpmsView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) })
        val botBtns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 8, 0, 0) }
        val openWinBtn = cardActionBtn("🪟 فتح النوافذ") { _ -> winOpen = !winOpen; sync3D(); triggerAction(if (winOpen) "فتح جميع النوافذ" else "إغلاق جميع النوافذ") }
        val ventBtn = cardActionBtn("💨 تهوية أمامية") { _ -> carWeb.evaluateJavascript("setSunroofState(1);", null); triggerAction("تهوية النوافذ الأمامية") }
        botBtns.addView(openWinBtn); botBtns.addView(ventBtn)
        p1.addView(botBtns)
        return p1
    }

    private fun buildPage2Climate(): View {
        val p2 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        p2.addView(TextView(this).apply { text = "التحكم بالتكييف والمقصورة"; textSize = 15f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 0, 0, 10) })

        val tempRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = roundBg("#E2E8F0", "#CBD5E1", 18f); setPadding(8, 10, 8, 10) }
        val tVal = TextView(this).apply { text = "$cabinTemp°C"; textSize = 28f; setTextColor(Color.parseColor("#0284C7")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val mB = cardActionBtn("−") { _ -> cabinTemp = (cabinTemp - 1).coerceAtLeast(16); tVal.text = "$cabinTemp°C"; triggerAction("الحرارة $cabinTemp") }
        val pB = cardActionBtn("+") { _ -> cabinTemp = (cabinTemp + 1).coerceAtMost(30); tVal.text = "$cabinTemp°C"; triggerAction("الحرارة $cabinTemp") }
        tempRow.addView(mB); tempRow.addView(tVal); tempRow.addView(pB)
        p2.addView(tempRow)

        val gRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 10, 0, 6) }
        gRow.addView(cardActionBtn("♨️ الزجاج الأمامي") { _ -> frontDefrost = !frontDefrost; triggerAction("تدفئة الزجاج الأمامي") })
        gRow.addView(cardActionBtn("🪞 الخلفي + المرايا") { _ -> rearMirrorHeat = !rearMirrorHeat; triggerAction("تدفئة الزجاج الخلفي والمرايا") })
        p2.addView(gRow)

        val sRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 6) }
        sRow.addView(cardActionBtn("💺 مقعد السائق") { _ -> drvSeat = (drvSeat + 1) % 3; triggerAction("تبديل تبريد وتدفئة مقعد السائق") })
        sRow.addView(cardActionBtn("💺 مقعد الراكب") { _ -> pasSeat = (pasSeat + 1) % 3; triggerAction("تبديل تبريد وتدفئة مقعد الراكب") })
        p2.addView(sRow)

        val fRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 0) }
        fRow.addView(cardActionBtn("🎡 تدفئة المقود") { _ -> steeringHeat = !steeringHeat; triggerAction("تدفئة المقود") })
        fRow.addView(cardActionBtn("🌀 المروحة ($fanSpeed)") { b -> fanSpeed = (fanSpeed % 7) + 1; b.text = "🌀 المروحة ($fanSpeed)"; triggerAction("سرعة المروحة $fanSpeed") })
        p2.addView(fRow)
        return p2
    }

    private fun buildPage3Apps(): View {
        val p3 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        p3.addView(TextView(this).apply { text = "التطبيقات والاختصارات"; textSize = 15f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 0, 0, 8) })
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }, 0).filter { it.activityInfo.packageName != packageName }.sortedBy { it.loadLabel(pm).toString() }
        val grid = GridView(this).apply { numColumns = 3; verticalSpacing = 14; horizontalSpacing = 10; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size; override fun getItem(p: Int) = apps[p]; override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, c: View?, parent: ViewGroup?): View {
                val info = apps[p]; val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = roundBg("#E2E8F0", "#CBD5E1", 16f); setPadding(6, 8, 6, 8) }
                box.addView(ImageView(this@MainActivity).apply { setImageDrawable(info.loadIcon(pm)); layoutParams = LinearLayout.LayoutParams(56, 56) })
                box.addView(TextView(this@MainActivity).apply { text = info.loadLabel(pm); textSize = 11f; setTextColor(Color.parseColor("#0F172A")); gravity = Gravity.CENTER; maxLines = 1 })
                box.setOnClickListener { pm.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }; return box
            }
        }
        p3.addView(grid)
        return p3
    }
    private fun cardActionBtn(lbl: String, onClick: (TextView) -> Unit) = TextView(this).apply {
        text = lbl; textSize = 12f; setTextColor(Color.parseColor("#0F172A")); typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER; background = roundBg("#E2E8F0", "#CBD5E1", 16f); setPadding(8, 12, 8, 12)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(4, 0, 4, 0) }
        setOnClickListener { onClick(this) }
    }

    private fun roundBg(fill: String, stroke: String, rad: Float) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = rad; setColor(Color.parseColor(fill)); setStroke(2, Color.parseColor(stroke))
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
        currentSpeed = (loc.speed * 3.6).toInt(); lastLat = loc.latitude; lastLng = loc.longitude; sync3D()
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "api." + "open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { outsideTemp = "$temp°"; topStatusText.text = "   188 km  •  88% ⚡  •  P R N D   |   🌍 $outsideTemp  🏠 $cabinTemp°  •  🍃 PM2.5: 12" } } catch (e: Exception) { weatherFetched = false } } }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
