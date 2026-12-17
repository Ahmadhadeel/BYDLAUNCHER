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

class MainActivity : Activity(), LocationListener {
    private lateinit var carWeb: WebView
    private lateinit var clockText: TextView
    private lateinit var topStatusText: TextView
    private lateinit var speedBadge: TextView
    private lateinit var pageFlipper: ViewFlipper
    private val pageTabs = mutableListOf<TextView>()
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastLat = 0.0; private var lastLng = 0.0; private var currentSpeed = 0
    private var cabinTemp = 24; private var outsideTemp = "29°"
    private var winOpen = false; private var doorsOpen = false; private var lightsOn = false
    private var acOn = true; private var autoOn = true; private var frontDefrost = false; private var rearMirrorHeat = false
    private var steeringHeat = false; private var drvSeat = 0; private var pasSeat = 0; private var fanSpeed = 3
    private var lastExecutedCmd = ""; private var weatherFetched = false; private var downX = 0f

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
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(18, 12, 18, 14)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(8, 0, 8, 8) }
        clockText = TextView(this).apply { textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 2f, Color.BLACK) }
        topStatusText = TextView(this).apply {
            text = "   188 km  •  88% ⚡  •  P R N D   |   🌍 29°  🏠 24°  •  🍃 PM2.5: 12  •  🧭 شمال"
            textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setShadowLayer(4f, 0f, 2f, Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        speedBadge = TextView(this).apply {
            text = "0 KM/H"; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC0F172A", "#38BDF8", 16f); setPadding(14, 6, 14, 6)
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(speedBadge)

        val contentRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }

        val leftGlassCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg("#990F172A", "#66FFFFFF", 28f)
            setPadding(12, 10, 12, 12)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.36f)
        }

        val tabsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 0, 0, 8) }
        pageTabs.clear()
        listOf("🛞 الإطارات", "❄️ التكييف", "⊞ التطبيقات").forEachIndexed { idx, title ->
            val tab = TextView(this).apply {
                text = title; textSize = 11.5f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(6, 8, 6, 8)
                setTextColor(if (idx == 0) Color.WHITE else Color.parseColor("#CBD5E1"))
                background = roundBg(if (idx == 0) "#0284C7" else "#33FFFFFF", "#00000000", 14f)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(3, 0, 3, 0) }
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
                        if (diff < -70) { switchToPage((displayedChild + 1) % 3); return true }
                        if (diff > 70) { switchToPage((displayedChild + 2) % 3); return true }
                    }
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }

        pageFlipper.addView(buildPage1Tpms(assetLoader))
        pageFlipper.addView(buildPage2OriginalBydHvac())
        pageFlipper.addView(buildPage3Apps())
        leftGlassCard.addView(pageFlipper)

        contentRow.addView(leftGlassCard)
        contentRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.64f) })

        overlay.addView(topBar); overlay.addView(contentRow)
        root.addView(overlay)
        setContentView(root)
        startClock(); setupGPS(); startCloudSync()
    }
    private fun switchToPage(idx: Int) {
        pageFlipper.displayedChild = idx
        pageTabs.forEachIndexed { i, t ->
            t.background = roundBg(if (i == idx) "#0284C7" else "#33FFFFFF", "#00000000", 14f)
            t.setTextColor(if (i == idx) Color.WHITE else Color.parseColor("#CBD5E1"))
        }
    }

    private fun buildPage1Tpms(assetLoader: WebViewAssetLoader): View {
        val box = RelativeLayout(this)
        val topCarWeb = WebView(this).apply {
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(v: WebView, req: WebResourceRequest) = assetLoader.shouldInterceptRequest(req.url)
            }
            loadUrl("https://" + "appassets.androidplatform.net" + "/assets/top_car.html")
        }
        box.addView(topCarWeb)

        fun cornerTag(psi: String, temp: String, alignTop: Boolean, alignLeft: Boolean): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = roundBg("#800F172A", "#44FFFFFF", 16f); setPadding(14, 8, 14, 8)
                layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    addRule(if (alignTop) RelativeLayout.ALIGN_PARENT_TOP else RelativeLayout.ALIGN_PARENT_BOTTOM)
                    addRule(if (alignLeft) RelativeLayout.ALIGN_PARENT_LEFT else RelativeLayout.ALIGN_PARENT_RIGHT)
                    setMargins(8, 28, 8, 28)
                }
                addView(TextView(this@MainActivity).apply { text = psi; textSize = 22f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
                addView(TextView(this@MainActivity).apply { text = temp; textSize = 13f; setTextColor(Color.parseColor("#38BDF8")); typeface = Typeface.DEFAULT_BOLD })
            }
        }
        box.addView(cornerTag("2.5", "38°", true, true))
        box.addView(cornerTag("2.5", "39°", true, false))
        box.addView(cornerTag("2.4", "37°", false, true))
        box.addView(cornerTag("2.5", "38°", false, false))
        return box
    }

    private fun buildPage2OriginalBydHvac(): View {
        val p2 = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; setPadding(4, 4, 4, 4) }

        val tempCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = roundBg("#800F172A", "#38BDF8", 22f); setPadding(10, 14, 10, 14)
        }
        val tDisp = TextView(this).apply { text = "$cabinTemp.0°"; textSize = 36f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val btnMinus = hvacBtn("−") { _ -> cabinTemp = (cabinTemp - 1).coerceAtLeast(16); tDisp.text = "$cabinTemp.0°"; triggerAction("درجة الحرارة $cabinTemp") }
        val btnPlus = hvacBtn("+") { _ -> cabinTemp = (cabinTemp + 1).coerceAtMost(30); tDisp.text = "$cabinTemp.0°"; triggerAction("درجة الحرارة $cabinTemp") }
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
        currentSpeed = (loc.speed * 3.6).toInt(); lastLat = loc.latitude; lastLng = loc.longitude
        speedBadge.text = "$currentSpeed KM/H"; sync3D()
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "api." + "open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { outsideTemp = "$temp°"; topStatusText.text = "   188 km  •  88% ⚡  •  P R N D   |   🌍 $outsideTemp  🏠 $cabinTemp°  •  🍃 PM2.5: 12  •  🧭 شمال" } } catch (e: Exception) { weatherFetched = false } } }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
