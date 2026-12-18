h = open("app/src/main/assets/car3d.html").read()

# تحديث دالتي setGearScene و setDayMode للتبديل بين showroom_day.jpg و showroom_night.jpg تلقائياً ويدوياً
old_js_block_start = h.find("window.setGearScene = function(gear) {")
old_js_block_end = h.find("window.setSunroofState = function(lvl) {")

assert old_js_block_start != -1 and old_js_block_end != -1, "JS functions not found"

new_js_block = """let currentGearState = 'P';
let currentIsDay = false;

function refreshSceneBackdrop() {
  const img = document.getElementById('bgImg');
  if (currentGearState === 'P' || currentGearState === 'N') {
    img.src = currentIsDay ? 'showroom_day.jpg' : 'showroom_night.jpg';
    img.style.filter = "none";
    if (carModel) carModel.visible = false;
    shadowMesh.visible = false;
  } else {
    img.src = 'real_highway.jpg';
    img.style.filter = currentIsDay ? "brightness(1.65) contrast(0.92) saturate(1.15) hue-rotate(-8deg)" : "none";
    if (carModel) carModel.visible = true;
    shadowMesh.visible = true;
  }
}

window.setGearScene = function(gear) {
  currentGearState = gear;
  refreshSceneBackdrop();
};

window.setDayMode = function(isDay) {
  currentIsDay = isDay;
  refreshSceneBackdrop();
  if (isDay) {
    renderer.toneMappingExposure = 1.85;
    dirLight.intensity = 3.2;
    lightMaterials.forEach(m => { if (m.emissive) m.emissiveIntensity = 0.6; });
  } else {
    renderer.toneMappingExposure = 1.55;
    dirLight.intensity = 2.5;
    lightMaterials.forEach(m => { if (m.emissive) m.emissiveIntensity = 2.4; });
  }
};

"""

h = h[:old_js_block_start] + new_js_block + h[old_js_block_end:]
# البدء افتراضياً بصورة صالة العرض الليلية عند التشغيل
h = h.replace('<img id="bgImg" src="showroom_day.jpg" />', '<img id="bgImg" src="showroom_night.jpg" />')

open("app/src/main/assets/car3d.html", "w").write(h)
print("🚀 تم ربط صالة العرض الليلية بالوضع الليلي وصالة العرض النهارية بالوضع النهاري بنجاح 100%!")
