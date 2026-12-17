f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. إضافة أزرار (🛠️ فحص شامل | 📍 موقع الاصطفاف) في أسفل صفحة الحالة
old_charts_end = "p0.addView(chartsCard)"
new_smart_row = """p0.addView(chartsCard)

        val smartToolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 6, 0, 0) }
        }
        smartToolsRow.addView(hvacBtn("🛠️ فحص شامل", true) { _ -> runVehicleHealthCheck() })
        smartToolsRow.addView(hvacBtn("📍 موقع الاصطفاف") { _ -> openSavedParkingLocation() })
        p0.addView(smartToolsRow)"""
s = s.replace(old_charts_end, new_smart_row)

# 2. استدعاء تحديث المساعدات الذكية مع حركة السيارة
s = s.replace("sync3D()", "updateSmartDrivingHelpers(); sync3D()")

open(f, "w").write(s)
print("🚀 تم دمج اللمسات الذكية الأربع ورفع النسخة السابعة والخمسين بنجاح!")
