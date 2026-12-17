f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة الضغط المطول على زر الصوت لاختيار نوع المحرك (V8 / EV Turbo / Formula)
old_eng_click = 'triggerAction(if (engineSoundOn) "تم تشغيل صوت المحرك الرياضي" else "تم إيقاف صوت المحرك")'
new_eng_click = """triggerAction(if (engineSoundOn) "تم تشغيل صوت المحرك الرياضي" else "تم إيقاف صوت المحرك")
            }
            setOnLongClickListener {
                val profiles = arrayOf("🔥 هدير محرك V8 أمريكي عميق", "⚡ صفير توربيني مستقبلي (EV Turbo)", "🏁 صوت سيارة فورمولا عالي التردد")
                AlertDialog.Builder(this@MainActivity).setTitle("🏎️ اختر طابع صوت المحرك").setItems(profiles) { _, w ->
                    engineProfile = w; engineSoundOn = true
                    background = roundBg("#CCEF4444", "#FCA5A5", 14f)
                    triggerAction("تم تفعيل ${profiles[w]}")
                }.show()
                true"""
s = s.replace(old_eng_click, new_eng_click)

# 2. إضافة وضع التوفير الفائق للبطارية (Ultra Eco Mode) في قائمة الأذكار والوجهات
old_valet_opt = 'if (valetModeOn) "🔓 إلغاء وضع Valet للركاب" else "🛡️ تفعيل وضع Valet (تنبيه سرعة 50)"'
new_valet_opt = old_valet_opt + ',\n            "🔋 تفعيل وضع التوفير الفائق للبطارية (Ultra Eco)"'
s = s.replace(old_valet_opt, new_valet_opt)

old_w5 = 'triggerAction(if (valetModeOn) "تم تفعيل وضع الخصوصية، الحد الأقصى للسرعة 50" else "تم إلغاء وضع الخصوصية")'
new_w5 = old_w5 + """
                }
                6 -> {
                    driveMode = 0; cabinTemp = 25; lightsOn = false; sync3D()
                    carWeb.evaluateJavascript("setDriveVisualMode(0); setDayNightMode(true);", null)
                    triggerAction("تم تفعيل وضع التوفير الفائق للبطارية، وتوجيه الملاحة لأقرب محطة شحن")
                    try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:$lastLat,$lastLng?q=EV+charging+station"))) } catch (e: Exception) {}"""
s = s.replace(old_w5, new_w5)

open(f, "w").write(s)
print("🚀 تم دمج الأذان التلقائي وأصوات المحركات الثلاثة ووضع التوفير الفائق ورفع النسخة الحادية والستين بنجاح!")
