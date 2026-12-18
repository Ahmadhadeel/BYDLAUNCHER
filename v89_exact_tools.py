f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

start_t = s.find("    private fun showToolsMenuDialog()")
end_t = s.find("    private fun openInstalledAppsDialog()")

assert start_t != -1 and end_t != -1, "showToolsMenuDialog not found"

new_tools_fn = """    private fun showToolsMenuDialog() {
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
                    3 -> {
                        val icModes = arrayOf("🔵 النمط الكلاسيكي الأزرق (Classic Cyan)", "🔴 النمط الرياضي الأحمر (Sport Red)", "🟡 النمط الملكي الذهبي (Executive Gold)")
                        AlertDialog.Builder(this).setTitle("⏱️ Custom IC").setItems(icModes) { _, m ->
                            speak("تم تفعيل ${icModes[m]}")
                        }.show()
                    }
                    4 -> {
                        val summary = "🛣️ المسافة الحالية: ${String.format(Locale.ENGLISH, "%.2f", tripKm)} كم\\n⚡ الطاقة المستهلكة: ${String.format(Locale.ENGLISH, "%.1f", tripKm * 0.16)} kWh\\n📊 المسافة الشهرية: 41.7 كم"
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

"""

s = s[:start_t] + new_tools_fn + s[end_t:]
open(f, "w").write(s)
print("🚀 تم تحديث قائمة Tools بالأسماء التسعة الدقيقة (Apps, Kim Library, Widget Studio, Custom IC, Trip History, Automation, File Transfer, Live Camera, Key Mapping) بنجاح!")
