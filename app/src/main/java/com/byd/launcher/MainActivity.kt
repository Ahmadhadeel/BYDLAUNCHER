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
            val deg = 135.0 + (i.toDouble() / steps) * 270.0; val rad = Math.toRadians(deg)
            val major = if (isRpm) i % 2 == 0 else i % 4 == 0
            val sR = r + size * 0.038f; val eR = r + size * (if (major) 0.068f else 0.05f)
            tickPaint.strokeWidth = size * (if (major) 0.009f else 0.004f); tickPaint.color = Color.parseColor("#7F1D1D")
            canvas.drawLine((cx + sR * cos(rad)).toFloat(), (cy + sR * sin(rad)).toFloat(), (cx + eR * cos(rad)).toFloat(), (cy + eR * sin(rad)).toFloat(), tickPaint)
            if (major) {
                val tR = r + size * 0.115f; textPaint.color = Color.parseColor("#FCA5A5")
                canvas.drawText(if (isRpm) (i / 2).toString() else (i * 10).toString(), (cx + tR * cos(rad)).toFloat(), (cy + tR * sin(rad)).toFloat() + textPaint.textSize * 0.35f, textPaint)
            }
        }
        textPaint.textSize = size * 0.22f; textPaint.color = Color.WHITE
        canvas.drawText(if (isRpm) String.format(Locale.ENGLISH, "%.1f", value) else value.toInt().toString(), cx, cy + size * 0.06f, textPaint)
        textPaint.textSize = size * 0.06f; textPaint.color = Color.parseColor("#EF4444")
        canvas.drawText(if (isRpm) "RPM x1000" else "KM/H", cx, cy + size * 0.18f, textPaint)
    }
}
class Interactive3DCarView(context: Context) : View(context) {
    var yaw = 35f
    var pitch = 18f
    var winOpen = false
    var doorsOpen = false
    var lightsOn = false
    var speedKmh = 0

    private var lastTouchX = 0f; private var lastTouchY = 0f
    private var wheelSpin = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val animHandler = Handler(Looper.getMainLooper())

    init {
        animHandler.post(object : Runnable {
            override fun run() {
                if (speedKmh > 0) {
                    wheelSpin = (wheelSpin + speedKmh * 0.4f) % 360f
                    invalidate()
                }
                animHandler.postDelayed(this, 30)
            }
        })
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> { lastTouchX = event.x; lastTouchY = event.y; return true }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX; val dy = event.y - lastTouchY
                yaw = (yaw + dx * 0.6f) % 360f
                pitch = (pitch + dy * 0.3f).coerceIn(5f, 55f)
                lastTouchX = event.x; lastTouchY = event.y
                invalidate(); return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun project(x: Float, y: Float, z: Float, cx: Float, cy: Float, scale: Float): PointF {
        val radY = Math.toRadians(yaw.toDouble())
        val radP = Math.toRadians(pitch.toDouble())
        val rx = x * cos(radY) - z * sin(radY)
        val rz = x * sin(radY) + z * cos(radY)
        val ry = y * cos(radP) - rz * sin(radP)
        val fz = y * sin(radP) + rz * cos(radP) + 4.5
        val factor = (scale * 3.8 / fz).toFloat()
        return PointF(cx + (rx * factor).toFloat(), cy - (ry * factor).toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h * 0.52f
        val scale = min(w, h) * 0.36f

        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.parseColor("#7F1D1D")
        val ringPts = (0..36).map { i ->
            val a = Math.toRadians(i * 10.0)
            project((1.65 * cos(a)).toFloat(), -0.45f, (1.65 * sin(a)).toFloat(), cx, cy, scale)
        }
        for (i in 0 until 36) canvas.drawLine(ringPts[i].x, ringPts[i].y, ringPts[i + 1].x, ringPts[i + 1].y, paint)

        val bFL = project(-0.65f, -0.25f, 1.25f, cx, cy, scale); val bFR = project(0.65f, -0.25f, 1.25f, cx, cy, scale)
        val bRL = project(-0.65f, -0.25f, -1.25f, cx, cy, scale); val bRR = project(0.65f, -0.25f, -1.25f, cx, cy, scale)
        val mFL = project(-0.62f, 0.12f, 1.15f, cx, cy, scale); val mFR = project(0.62f, 0.12f, 1.15f, cx, cy, scale)
        val mRL = project(-0.62f, 0.16f, -1.15f, cx, cy, scale); val mRR = project(0.62f, 0.16f, -1.15f, cx, cy, scale)
        val tFL = project(-0.50f, 0.48f, 0.45f, cx, cy, scale); val tFR = project(0.50f, 0.48f, 0.45f, cx, cy, scale)
        val tRL = project(-0.50f, 0.48f, -0.75f, cx, cy, scale); val tRR = project(0.50f, 0.48f, -0.75f, cx, cy, scale)

        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#18181B")
        drawQuad(canvas, bFL, bFR, bRR, bRL)
        paint.color = Color.parseColor("#27272A")
        drawQuad(canvas, bFL, mFL, mRL, bRL); drawQuad(canvas, bFR, mFR, mRR, bRR)
        drawQuad(canvas, bFL, bFR, mFR, mFL); drawQuad(canvas, bRL, bRR, mRR, mRL)

        paint.color = if (winOpen) Color.argb(60, 56, 189, 248) else Color.argb(170, 15, 23, 42)
        drawQuad(canvas, mFL, mFR, tFR, tFL); drawQuad(canvas, mRL, mRR, tRR, tRL)
        drawQuad(canvas, mFL, mRL, tRL, tFL); drawQuad(canvas, mFR, mRR, tRR, tFR)
        paint.color = Color.parseColor("#3F3F46")
        drawQuad(canvas, tFL, tFR, tRR, tRL)

        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.5f; paint.color = Color.parseColor("#EF4444")
        drawWireQuad(canvas, bFL, bFR, bRR, bRL); drawWireQuad(canvas, mFL, mFR, mRR, mRL); drawWireQuad(canvas, tFL, tFR, tRR, tRL)
        canvas.drawLine(mFL.x, mFL.y, tFL.x, tFL.y, paint); canvas.drawLine(mFR.x, mFR.y, tFR.x, tFR.y, paint)
        canvas.drawLine(mRL.x, mRL.y, tRL.x, tRL.y, paint); canvas.drawLine(mRR.x, mRR.y, tRR.x, tRR.y, paint)

        if (doorsOpen) {
            val dLOut = project(-1.15f, -0.05f, 0.05f, cx, cy, scale); val dROut = project(1.15f, -0.05f, 0.05f, cx, cy, scale)
            val dLBase = project(-0.64f, -0.05f, 0.55f, cx, cy, scale); val dRBase = project(0.64f, -0.05f, 0.55f, cx, cy, scale)
            paint.strokeWidth = 6f; paint.color = Color.parseColor("#F59E0B")
            canvas.drawLine(dLBase.x, dLBase.y, dLOut.x, dLOut.y, paint); canvas.drawLine(dRBase.x, dRBase.y, dROut.x, dROut.y, paint)
        }

        paint.strokeWidth = if (lightsOn) 10f else 5f
        paint.color = if (lightsOn) Color.WHITE else Color.parseColor("#94A3B8")
        val hL = project(-0.55f, -0.05f, 1.22f, cx, cy, scale); val hR = project(0.55f, -0.05f, 1.22f, cx, cy, scale)
        canvas.drawLine(hL.x, hL.y, hR.x, hR.y, paint)

        paint.color = Color.parseColor("#FF1E1E")
        val rL = project(-0.55f, 0.02f, -1.22f, cx, cy, scale); val rR = project(0.55f, 0.02f, -1.22f, cx, cy, scale)
        canvas.drawLine(rL.x, rL.y, rR.x, rR.y, paint)

        paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#09090B")
        val wheels = listOf(
            project(-0.68f, -0.28f, 0.78f, cx, cy, scale), project(0.68f, -0.28f, 0.78f, cx, cy, scale),
            project(-0.68f, -0.28f, -0.78f, cx, cy, scale), project(0.68f, -0.28f, -0.78f, cx, cy, scale)
        )
        wheels.forEach { wp ->
            canvas.drawCircle(wp.x, wp.y, scale * 0.16f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.parseColor("#EF4444")
            canvas.drawCircle(wp.x, wp.y, scale * 0.10f, paint)
            paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#09090B")
        }
    }

    private fun drawQuad(c: Canvas, p1: PointF, p2: PointF, p3: PointF, p4: PointF) {
        c.drawPath(Path().apply { moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close() }, paint)
    }

    private fun drawWireQuad(c: Canvas, p1: PointF, p2: PointF, p3: PointF, p4: PointF) {
        c.drawLine(p1.x, p1.y, p2.x, p2.y, paint); c.drawLine(p2.x, p2.y, p3.x, p3.y, paint)
        c.drawLine(p3.x, p3.y, p4.x, p4.y, paint); c.drawLine(p4.x, p4.y, p1.x, p1.y, paint)
    }
}
class MainActivity : Activity(), LocationListener {
    private lateinit var speedDial: RedDialView
    private lateinit var rpmDial: RedDialView
    private lateinit var car3D: Interactive3DCarView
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
        weatherText = TextView(this).apply { text = "  •  🌤️ إربد"; textSize = 18f; setTextColor(Color.parseColor("#EF4444")); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        val badge = TextView(this).apply { text = "BYD 360° 3D INTERACTIVE"; textSize = 13f; setTextColor(Color.parseColor("#FCA5A5")); typeface = Typeface.DEFAULT_BOLD; background = pillBg("#1C1917", "#DC2626"); setPadding(16, 8, 16, 8) }
        topBar.addView(clockText); topBar.addView(weatherText); topBar.addView(badge)

        val cockpit = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        speedDial = RedDialView(this, false).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.28f) }

        val centerBox = RelativeLayout(this).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.44f) }
        car3D = Interactive3DCarView(this).apply {
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        centerBox.addView(car3D)

        val hudBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = pillBg("#CC121216", "#EF4444"); setPadding(10, 8, 10, 8)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); addRule(RelativeLayout.CENTER_HORIZONTAL); setMargins(0, 0, 0, 10)
            }
        }
        hudBar.addView(createHudToggle("🪟 مغلقة") { btn -> car3D.winOpen = !car3D.winOpen; car3D.invalidate(); updateBtn(btn, car3D.winOpen, "🪟 مفتوحة", "🪟 مغلقة"); triggerAction(if (car3D.winOpen) "فتح النوافذ" else "إغلاق النوافذ") })
        hudBar.addView(createHudToggle("🔒 مقفل") { btn -> car3D.doorsOpen = !car3D.doorsOpen; car3D.invalidate(); updateBtn(btn, car3D.doorsOpen, "🔓 مفتوحة", "🔒 مقفل"); triggerAction(if (car3D.doorsOpen) "فتح الأبواب" else "قفل الأبواب") })
        hudBar.addView(createHudToggle("💡 مطفأة") { btn -> car3D.lightsOn = !car3D.lightsOn; car3D.invalidate(); updateBtn(btn, car3D.lightsOn, "💡 مضاءة", "💡 مطفأة"); triggerAction(if (car3D.lightsOn) "تشغيل المصابيح" else "إطفاء المصابيح") })
        hudBar.addView(createHudToggle("❄️ التكييف") { btn -> acOn = !acOn; updateBtn(btn, acOn, "❄️ يعمل", "❄️ متوقف"); triggerAction(if (acOn) "تشغيل التكييف" else "إيقاف التكييف") })
        centerBox.addView(hudBar)

        rpmDial = RedDialView(this, true).apply { value = 0.8f; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.28f) }
        cockpit.addView(speedDial); cockpit.addView(centerBox); cockpit.addView(rpmDial)

        val dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; background = pillBg("#121216", "#7F1D1D"); setPadding(12, 8, 12, 8); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 90) }
        setupDock(dock)

        root.addView(topBar); root.addView(cockpit); root.addView(dock); setContentView(root)
        startClock(); setupGPS(); startCloudSync()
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
        speedDial.value = currentSpeed.toFloat(); car3D.speedKmh = currentSpeed
        rpmDial.value = if (currentSpeed == 0) 0.8f else (1.2f + (currentSpeed % 45) * 0.12f).coerceAtMost(7.5f)
        if (!weatherFetched && lastLat != 0.0) { weatherFetched = true; thread { try { val wUrl = "https://" + "api." + "open-meteo.com" + "/v1/forecast?latitude=$lastLat&longitude=$lastLng&current_weather=true"; val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt(); handler.post { weatherText.text = "  •  🌡️ $temp°C" } } catch (e: Exception) { weatherFetched = false } } }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) { if (rc == 101 && gr.isNotEmpty() && gr[0] == PackageManager.PERMISSION_GRANTED) setupGPS() }
    override fun onBackPressed() {}
}
