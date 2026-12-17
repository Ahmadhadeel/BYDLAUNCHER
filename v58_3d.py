h = open("app/src/main/assets/car3d.html").read()

luxury_3d_js = """
let isRegenActive = false;
window.setCustomAmbient = function(hexInt) {
  cabinLight.color.setHex(hexInt);
  cabinLight.intensity = 2.8;
};
window.setRegenHalo = function(active) {
  isRegenActive = active;
};
"""

h = h.replace("let isCharging = false;", "let isCharging = false;\n" + luxury_3d_js)

old_ring_check = "if (isCharging) {"
new_ring_check = """if (isCharging || isRegenActive) {
    chargeRing.material.color.setHex(isRegenActive ? 0x38bdf8 : 0x10b981);"""
h = h.replace(old_ring_check, new_ring_check)

open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (الألوان الفاخرة وهالة الكبح المتجدد في الـ 3D) جاهزة!")
