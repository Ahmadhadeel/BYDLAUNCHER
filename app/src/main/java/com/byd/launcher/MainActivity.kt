package com.byd.launcher

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity(), LocationListener {

    private lateinit var speedText: TextView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var statusText: TextView
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#080B12"))
            setPadding(32, 24, 32, 24)
        }

        val leftPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createCardBackground("#111827", "#1E293B")
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.38f).apply {
                setMargins(0, 0, 24, 0)
            }
        }

        clockText = TextView(this).apply {
            textSize = 44f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        dateText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 30)
        }

        val speedBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createCardBackground("#0F172A", "#06B6D4")
            setPadding(20, 30, 20, 30)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        speedText = TextView(this).apply {
            text = "0"
            textSize = 76f
            setTextColor(Color.parseColor("#22D3EE"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val unitText = TextView(this).apply {
            text = "KM/H"
            textSize = 16f
            setTextColor(Color.parseColor("#64748B"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "● نظام الحراسة: جاهز للربط السحابي"
            textSize = 13f
            setTextColor(Color.parseColor("#10B981"))
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 0)
        }

        speedBox.addView(speedText)
        speedBox.addView(unitText)
        leftPanel.addView(clockText)
        leftPanel.addView(dateText)
        leftPanel.addView(speedBox)
        leftPanel.addView(statusText)

        val rightPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createCardBackground("#111827", "#1E293B")
            setPadding(24, 20, 24, 20)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.62f)
        }

        val appsHeader = TextView(this).apply {
            text = "التطبيقات والوسائط"
            textSize = 18f
            setTextColor(Color.parseColor("#E2E8F0"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 0, 8, 16)
        }

        val gridView = GridView(this).apply {
            numColumns = 4
            verticalSpacing = 24
            horizontalSpacing = 16
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        rightPanel.addView(appsHeader)
        rightPanel.addView(gridView)

        rootLayout.addView(leftPanel)
        rootLayout.addView(rightPanel)
        setContentView(rootLayout)

        startClock()
        loadInstalledApps(gridView)
        setupGPS()
        startCloudSync()
    }

    private fun createCardBackground(fillHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 28f
            setColor(Color.parseColor(fillHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun startClock() {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.ENGLISH)
        val dateFormat = SimpleDateFormat("EEEE, d MMM yyyy", Locale("ar"))
        val runnable = object : Runnable {
            override fun run() {
                val now = Date()
                clockText.text = timeFormat.format(now)
                dateText.text = dateFormat.format(now)
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(runnable)
    }

    private fun loadInstalledApps(gridView: GridView) {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val appsList = pm.queryIntentActivities(mainIntent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(pm).toString() }

        gridView.adapter = object : BaseAdapter() {
            override fun getCount() = appsList.size
            override fun getItem(pos: Int) = appsList[pos]
            override fun getItemId(pos: Int) = pos.toLong()

            override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
                val info = appsList[pos]
                val itemLayout = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(8, 12, 8, 12)
                    background = createCardBackground("#1E293B", "#334155")
                }

                val iconView = ImageView(this@MainActivity).apply {
                    setImageDrawable(info.loadIcon(pm))
                    layoutParams = LinearLayout.LayoutParams(90, 90)
                }

                val nameView = TextView(this@MainActivity).apply {
                    text = info.loadLabel(pm)
                    textSize = 13f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setPadding(4, 10, 4, 0)
                }

                itemLayout.addView(iconView)
                itemLayout.addView(nameView)

                itemLayout.setOnClickListener {
                    val launchIntent = pm.getLaunchIntentForPackage(info.activityInfo.packageName)
                    if (launchIntent != null) startActivity(launchIntent)
                }
                return itemLayout
            }
        }
    }

    private fun setupGPS()
        startCloudSync() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101)
            return
        }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, this)
        } catch (e: Exception) {
            speedText.text = "0"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            setupGPS()
        startCloudSync()
        }
    }

    override fun onLocationChanged(location: Location) {
        val speedKmh = (location.speed * 3.6).toInt()
        speedText.text = speedKmh.toString()
    }

    
    private fun startCloudSync() {
        val dbUrl = "https://" + "byd-remote-default-rtdb" + ".firebaseio.com"
        thread {
            while (true) {
                try {
                    val conn = URL("$dbUrl/car/command.json").openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"; conn.connectTimeout = 4000
                    val cmd = conn.inputStream.bufferedReader().readText().trim().replace(34.toChar().toString(), "")
                    val post = URL("$dbUrl/car/status.json").openConnection() as HttpURLConnection
                    post.requestMethod = "PUT"; post.doOutput = true
                    post.outputStream.write(("{\"speed\":" + speedText.text + ",\"online\":true}").toByteArray())
                    post.responseCode
                    handler.post {
                        statusText.text = "● السحابة: متصل ومؤمّن"
                        statusText.setTextColor(Color.parseColor("#10B981"))
                        if (cmd != "null" && cmd.isNotEmpty()) {
                            statusText.text = "أمر وارد: $cmd"
                            statusText.setTextColor(Color.parseColor("#22D3EE"))
                        }
                    }
                } catch (e: Exception) {
                    handler.post {
                        statusText.text = "● السحابة: في انتظار الإنترنت"
                        statusText.setTextColor(Color.parseColor("#EF4444"))
                    }
                }
                Thread.sleep(3000)
            }
        }
    }

    override fun onBackPressed() {}
}
