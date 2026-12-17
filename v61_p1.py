f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var valetModeOn = false;", "private var valetModeOn = false; private var engineProfile = 0; private val prayerMap = mutableMapOf<String, String>(); private var lastAnnouncedPrayer = \"\";")

# 1. ترقية مولد صوت المحرك ليدعم V8 و EV Turbo و Formula
old_freq = "val freq = 55.0 + (currentSpeed * 1.45)"
new_freq = """val freq = when (engineProfile) {
                        1 -> 140.0 + (currentSpeed * 3.2) // EV Turbo
                        2 -> 185.0 + (currentSpeed * 4.5) // Formula
                        else -> 52.0 + (currentSpeed * 1.45) // V8
                    }"""
s = s.replace(old_freq, new_freq)

# 2. حفظ أوقات الصلوات في خريطة لمقارنتها مع الساعة الحية
old_prayer_str = 'prayerTimingsStr = "🌅 الفجر: "'
new_prayer_map = """prayerMap["الفجر"] = timings.getString("Fajr").take(5)
                    prayerMap["الظهر"] = timings.getString("Dhuhr").take(5)
                    prayerMap["العصر"] = timings.getString("Asr").take(5)
                    prayerMap["المغرب"] = timings.getString("Maghrib").take(5)
                    prayerMap["العشاء"] = timings.getString("Isha").take(5)
                    prayerTimingsStr = "🌅 الفجر: \""""
s = s.replace(old_prayer_str, new_prayer_map)

# 3. فحص دخول وقت الصلاة كل ثانية مع الساعة
old_clock_tick = "if (::bigSaverClock.isInitialized) bigSaverClock.text = nowStr;"
new_clock_tick = """if (::bigSaverClock.isInitialized) bigSaverClock.text = nowStr;
                for ((pName, pTime) in prayerMap) {
                    if (nowStr == pTime && lastAnnouncedPrayer != "$pName-$pTime") {
                        lastAnnouncedPrayer = "$pName-$pTime"
                        triggerAction("حان الآن موعد صلاة $pName حسب التوقيت المحلي لمدينة إربد")
                    }
                }"""
s = s.replace(old_clock_tick, new_clock_tick)

open(f, "w").write(s)
print("✅ المرحلة الأولى (الأذان التلقائي + محرك الأصوات الثلاثة) جاهزة!")
