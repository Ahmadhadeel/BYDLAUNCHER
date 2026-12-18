h = open("app/src/main/assets/car3d.html").read()

day_night_css = """
  #bgImg {
    position: fixed;
    inset: 0;
    width: 100vw;
    height: 100vh;
    object-fit: cover;
    transform-origin: 58% 46%;
    will-change: transform;
    transition: filter 0.8s ease;
    z-index: 0;
  }
"""

old_bg_css = """  #bgImg {
    position: fixed;
    inset: 0;
    width: 100vw;
    height: 100vh;
    object-fit: cover;
    transform-origin: 58% 46%;
    will-change: transform;
    z-index: 0;
  }"""

h = h.replace(old_bg_css, day_night_css)

day_night_js = """
window.setDayMode = function(isDay) {
  const img = document.getElementById('bgImg');
  if (isDay) {
    // وضع النهار: سطوع نهاري مشرق وسماء زرقاء صافية وأضواء سيارة هادئة
    img.style.filter = "brightness(1.65) contrast(0.92) saturate(1.15) hue-rotate(-8deg)";
    renderer.toneMappingExposure = 1.85;
    dirLight.intensity = 3.2;
    lightMaterials.forEach(m => { if (m.emissive) m.emissiveIntensity = 0.6; });
  } else {
    // وضع الليل: الصورة الليلية الأصلية الفاخرة مع توهج الأضواء الخلفية
    img.style.filter = "brightness(1.0) contrast(1.0) saturate(1.0)";
    renderer.toneMappingExposure = 1.55;
    dirLight.intensity = 2.5;
    lightMaterials.forEach(m => { if (m.emissive) m.emissiveIntensity = 2.4; });
  }
};
"""

h = h.replace("window.setSunroofState = function(lvl) {", day_night_js + "\nwindow.setSunroofState = function(lvl) {")
open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (الوضع النهاري والليلي في المشهد 3D) جاهزة!")
