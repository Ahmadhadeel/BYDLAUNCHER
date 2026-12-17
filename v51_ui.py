f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var themeIdx = 0", "private var themeIdx = 0; private var blinkerState = 0")

# إضافة صف تحكم سريع (الإضاءة 💡 | غماز يسار ⬅️ | فلشر ⚠️ | غماز يمين ➡️ | الأبواب 🚪) في أسفل صفحة الحالة
old_score_end = "scoreRow.addView(scTxt); p0.addView(scoreRow)"
new_score_end = """scoreRow.addView(scTxt); p0.addView(scoreRow)

        val extRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 0) }
        }
        extRow.addView(hvacBtn("💡 أضواء") { b ->
            lightsOn = !lightsOn; styleHvac(b, lightsOn); sync3D()
            triggerAction(if (lightsOn) "تشغيل الأضواء الخارجية" else "إطفاء الأضواء")
        })
        extRow.addView(hvacBtn("⬅️") { b ->
            blinkerState = if (blinkerState == 1) 0 else 1
            carWeb.evaluateJavascript("setBlinker($blinkerState);", null)
            triggerAction(if (blinkerState == 1) "غماز يسار" else "إيقاف الغماز")
        })
        extRow.addView(hvacBtn("⚠️") { b ->
            blinkerState = if (blinkerState == 3) 0 else 3
            carWeb.evaluateJavascript("setBlinker($blinkerState);", null)
            triggerAction(if (blinkerState == 3) "تشغيل الفلشر الرباعي" else "إيقاف الفلشر")
        })
        extRow.addView(hvacBtn("➡️") { b ->
            blinkerState = if (blinkerState == 2) 0 else 2
            carWeb.evaluateJavascript("setBlinker($blinkerState);", null)
            triggerAction(if (blinkerState == 2) "غماز يمين" else "إيقاف الغماز")
        })
        extRow.addView(hvacBtn("🚪 أبواب") { b ->
            doorsOpen = !doorsOpen; styleHvac(b, doorsOpen); sync3D()
            triggerAction(if (doorsOpen) "فتح الأبواب" else "إغلاق الأبواب")
        })
        p0.addView(extRow)"""

s = s.replace(old_score_end, new_score_end)
open(f, "w").write(s)
print("🚀 تم إضافة أزرار الأضواء والغمازات والأبواب ورفع النسخة الحادية والخمسين بنجاح!")
