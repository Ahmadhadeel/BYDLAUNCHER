# 1. إضافة صلاحية الميكروفون للمساعد الصوتي في AndroidManifest.xml
m_file = "app/src/main/AndroidManifest.xml"
ms = open(m_file).read()
if "RECORD_AUDIO" not in ms:
    ms = ms.replace("<uses-permission android:name=\"android.permission.INTERNET\" />",
                    "<uses-permission android:name=\"android.permission.INTERNET\" />\n    <uses-permission android:name=\"android.permission.RECORD_AUDIO\" />")
    open(m_file, "w").write(ms)

# 2. إضافة دوال المساعد الصوتي، تنبيه السرعة، وضع الغسيل، ووضع الاسترخاء في MainActivity.kt
f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("import android.speech.tts.TextToSpeech", "import android.speech.tts.TextToSpeech\nimport android.speech.RecognizerIntent\nimport android.speech.SpeechRecognizer\nimport android.speech.RecognitionListener")
s = s.replace("private var driveMode = 1;", "private var driveMode = 1; private var speedLimit = 100; private var washMode = false; private var campMode = false; private var lastSpeedWarnTime = 0L;")

smart_features_code = """
    private fun toggleWashMode(btn: TextView) {
        washMode = !washMode
        btn.background = roundBg(if (washMode) "#CC0284C7" else "#660F172A", if (washMode) "#38BDF8" else "#33FFFFFF", 14f)
        if (washMode) {
            winOpen = false; doorsOpen = false; radarActive = false
            sync3D()
            carWeb.evaluateJavascript("setSunroofState(0); setParkingRadar(false, 100, 100);", null)
            triggerAction("تفعيل وضع غسيل السيارة، تم إغلاق النوافذ والسقف وتعطيل الحساسات")
        } else {
            triggerAction("إيقاف وضع غسيل السيارة")
        }
    }

    private fun toggleCampMode(btn: TextView) {
        campMode = !campMode
        btn.background = roundBg(if (campMode) "#CC7C3AED" else "#660F172A", if (campMode) "#C4B5FD" else "#33FFFFFF", 14f)
        if (campMode) {
            cabinTemp = 23; winOpen = false; sync3D()
            carWeb.evaluateJavascript("setDayNightMode(true); setDriveVisualMode(1);", null)
            triggerAction("تفعيل وضع الاسترخاء والراحة، ضبط الحرارة على 23 درجة")
        } else {
            carWeb.evaluateJavascript("setDayNightMode(false);", null)
            triggerAction("إيقاف وضع الاسترخاء")
        }
    }

    private fun startVoiceCommand() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 102); return
        }
        triggerAction("تفضل، أنا أستمع إليك")
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-JO")
        }
        try { startActivityForResult(intent, 202) } catch (e: Exception) { triggerAction("المساعد الصوتي غير مدعوم على هذا الجهاز") }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 202 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            when {
                spoken.contains("سقف") || spoken.contains("ستارة") -> {
                    val open = spoken.contains("افتح")
                    carWeb.evaluateJavascript("setSunroofState(${if (open) 2 else 0});", null)
                    triggerAction(if (open) "تم فتح السقف البانورامي" else "تم إغلاق السقف البانورامي")
                }
                spoken.contains("نافذة") || spoken.contains("شباك") || spoken.contains("نوافذ") -> {
                    winOpen = spoken.contains("افتح"); sync3D()
                    triggerAction(if (winOpen) "تم فتح النوافذ" else "تم إغلاق النوافذ")
                }
                spoken.contains("أضواء") || spoken.contains("إضاءة") || spoken.contains("ضو") -> {
                    lightsOn = !spoken.contains("اطف"); sync3D()
                    triggerAction(if (lightsOn) "تم تشغيل الأضواء" else "تم إطفاء الأضواء")
                }
                spoken.contains("خرائط") || spoken.contains("ملاحة") || spoken.contains("وديني") -> launchNavigationDirect()
                spoken.contains("كاميرا") -> launchBydCamera360()
                else -> triggerAction("تم استلام أمر: $spoken")
            }
        }
    }
"""

s = s.replace("    private fun sync3D()", smart_features_code + "\n    private fun sync3D()")
open(f, "w").write(s)
print("✅ المرحلة الأولى (دوال المساعد الصوتي والغسيل والاسترخاء والتنبيه) جاهزة!")
