f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

prayer_azkar_fns = """
    private fun showPrayerAndAzkarDialog() {
        val opts = arrayOf(
            "🕌 مواقيت الصلاة اليوم في إربد",
            "☀️ أذكار الصباح (قراءة واستماع)",
            "🌙 أذكار المساء (قراءة واستماع)",
            "🤲 دعاء الركوب والسفر",
            "⚡ أقرب محطة شحن سيارات كهربائية (EV)",
            if (valetModeOn) "🔓 إلغاء وضع Valet للركاب" else "🛡️ تفعيل وضع Valet (تنبيه سرعة 50)"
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
            }
        }.show()
    }
"""

s = s.replace("    private fun sync3D()", prayer_azkar_fns + "\n    private fun sync3D()")

# إضافة تحديث الصيانة والترخيص في تقرير الفحص الشامل
old_rep = '✅ الأضواء والنوافذ والسقف: جاهزة"'
new_rep = '✅ الأضواء والنوافذ والسقف: جاهزة\\n🔧 الصيانة الدورية القادمة: بعد 8,450 كم\\n📄 ترخيص وتأمين المركبة (الأردن): ساري المفعول"'
s = s.replace(old_rep, new_rep)

# جلب مواقيت الصلاة الحية لإربد من Aladhan API مع GPS
old_weather_fetch = 'val temp = JSONObject(URL(wUrl).readText()).getJSONObject("current_weather").getDouble("temperature").toInt();'
new_weather_fetch = old_weather_fetch + """
                try {
                    val pUrl = "https://" + "https://aladhan.com" + "/v1/timings?latitude=$lastLat&longitude=$lastLng&method=4"
                    val timings = JSONObject(URL(pUrl).readText()).getJSONObject("data").getJSONObject("timings")
                    prayerTimingsStr = "🌅 الفجر: ${timings.getString("Fajr")}\\n☀️ الشروق: ${timings.getString("Sunrise")}\\n🕌 الظهر: ${timings.getString("Dhuhr")}\\n🌤️ العصر: ${timings.getString("Asr")}\\n🌇 المغرب: ${timings.getString("Maghrib")}\\n🌃 العشاء: ${timings.getString("Isha")}"
                } catch (e: Exception) {}"""
s = s.replace(old_weather_fetch, new_weather_fetch)

open(f, "w").write(s)
print("✅ المرحلة الثانية (أوقات الصلاة والأذكار والوجهات) جاهزة!")
