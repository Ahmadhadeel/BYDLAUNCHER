f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("private var childLockOn = false;", "private var childLockOn = false; private var xrayOn = false;")

# 1. إضافة لوحة التوقيع الملكية (ENG. AHMAD DAGHER EDITION) فوق السيارة
old_cam_angles = "rightArea.addView(camAnglesBar)"
signature_plaque = """val ownerPlaque = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.START
            background = roundBg("#800F172A", "#F59E0B", 16f); setPadding(14, 6, 14, 6)
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP); addRule(RelativeLayout.ALIGN_PARENT_LEFT); setMargins(10, 6, 0, 0)
            }
        }
        ownerPlaque.addView(TextView(this).apply {
            text = "🪪 ENG. AHMAD DAGHER EDITION"; textSize = 11f; setTextColor(Color.parseColor("#FDE047")); typeface = Typeface.DEFAULT_BOLD
        })
        ownerPlaque.addView(TextView(this).apply {
            text = "2024 BYD SEAL U • CLOUD ENCRYPTED"; textSize = 9.5f; setTextColor(Color.parseColor("#CBD5E1"))
        })
        rightArea.addView(ownerPlaque)
        rightArea.addView(camAnglesBar)"""
s = s.replace(old_cam_angles, signature_plaque)

# 2. إضافة زر X-Ray في شريط زوايا الكاميرا أعلى اليمين
old_saver_btn = 'text = "🕰️ عرض"'
new_xray_saver = """text = "🩻 X-Ray"; textSize = 11f; setTextColor(Color.parseColor("#10B981")); typeface = Typeface.DEFAULT_BOLD; setPadding(10, 4, 10, 4)
            setOnClickListener {
                xrayOn = !xrayOn
                carWeb.evaluateJavascript("setXrayMode($xrayOn);", null)
                triggerAction(if (xrayOn) "تفعيل الرؤية الشفافة لبطارية بليد والمحرك" else "إغلاق وضع الرؤية الشفافة")
            }
        })
        camAnglesBar.addView(TextView(this).apply {
            text = "🕰️ عرض\""""
s = s.replace(old_saver_btn, new_xray_saver)

# 3. تحديث المدى الذكي حسب زاوية صعود/نزول التضاريس
old_tilt_txt = 'tiltText.text = "🧭 زاوية الميلان: ${tiltDeg}° (${if (tiltDeg > 2) "صعود" else if (tiltDeg < -2) "نزول" else "مستوٍ"})"'
new_tilt_txt = """val adjRange = (450 - (tiltDeg * 3)).coerceIn(360, 520)
                tiltText.text = "⛰️ ميلان: ${tiltDeg}° • مدى التضاريس: $adjRange km\""""
s = s.replace(old_tilt_txt, new_tilt_txt)

open(f, "w").write(s)
print("🚀 تم إضافة لوحة ENG. AHMAD DAGHER EDITION ووضع X-Ray والمدى حسب التضاريس بنجاح!")
