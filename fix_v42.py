# 1. تثبيت السيارة في مكانها على الأرض (منع Panning) مع بقاء دوران 360 درجة
h = open("app/src/main/assets/car3d.html").read()
h = h.replace("controls.enableDamping = true;", "controls.enableDamping = true;\ncontrols.enablePan = false;\ncontrols.minPolarAngle = 0.25;\ncontrols.maxPolarAngle = Math.PI / 2 - 0.02;")
h = h.replace("controls.target.set(-0.75, 0.55, 0);", "controls.target.set(-0.65, 0.45, 0);")
open("app/src/main/assets/car3d.html", "w").write(h)

# 2. تغيير أيقونة البيت إلى سيارة 🚘 وحذف شريط الموسيقى من MainActivity.kt
f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace("🏠", "🚘")
start_m = s.find("val mediaRow = LinearLayout(this)")
end_m = s.find("return p0")
if start_m != -1 and end_m != -1:
    s = s[:start_m] + s[end_m:]
open(f, "w").write(s)
print("🚀 تم تغيير الأيقونة إلى 🚘 وحذف الموسيقى وتثبيت السيارة على الأرض بنجاح!")
