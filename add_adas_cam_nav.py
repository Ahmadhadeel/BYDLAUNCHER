f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة شريط الوصول المباشر (الكاميرا 360 + ADAS + الملاحة) في الشريط العلوي
old_top_add = "topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(speedBadge)"
new_top_add = """val camBtn = TextView(this).apply {
            text = "📷 360°"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC0284C7", "#38BDF8", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { launchBydCamera360() }
        }
        val adasBtn = TextView(this).apply {
            text = "🛡️ ADAS"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC10B981", "#6EE7B7", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { openAdasPanel() }
        }
        val navBtn = TextView(this).apply {
            text = "🗺️ الملاحة"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CCF59E0B", "#FDE68A", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 10, 0) }
            setOnClickListener { launchNavigationDirect() }
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(camBtn); topBar.addView(adasBtn); topBar.addView(navBtn); topBar.addView(speedBadge)"""

s = s.replace(old_top_add, new_top_add)

# 2. إضافة دوال التشغيل المباشر للكاميرا 360 و ADAS والملاحة
direct_systems_code = """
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
"""

s = s.replace("    private fun sync3D()", direct_systems_code + "\n    private fun sync3D()")
open(f, "w").write(s)
print("🚀 تم دمج أزرار الكاميرا 360° و ADAS والملاحة المباشرة بنجاح!")
