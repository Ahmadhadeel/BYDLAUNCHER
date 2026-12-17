# 1. إزالة الظل الأسود من تحت السيارة في car3d.html نهائياً
h = open("app/src/main/assets/car3d.html").read()
s_sh = h.find("const shadowGeo")
e_sh = h.find("let carModel = null")
if s_sh != -1 and e_sh != -1:
    h = h[:s_sh] + h[e_sh:]
open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ تم حذف الظل الأسود من تحت السيارة نهائياً!")
