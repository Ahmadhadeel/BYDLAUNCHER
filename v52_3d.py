h = open("app/src/main/assets/car3d.html").read()

# 1. إضافة الإضاءة المحيطية للمقصورة + مصفوفة العجلات
ambient_js = """
const cabinLight = new THREE.PointLight(0x38bdf8, 1.8, 3.5);
cabinLight.position.set(0, 0.45, 0);
scene.add(cabinLight);

let wheelObjects = [];
let isNightMode = false;
"""

h = h.replace("let doorMeshes = [];", "let doorMeshes = [];\n" + ambient_js)

# 2. التقاط العجلات للدوران الحقيقي مع السرعة
old_door_detect = 'if (nLow.includes("door") || nLow.includes("dr_") || nLow.includes("porte")) doorMeshes.push({ mesh: child, origRotY: child.rotation.y, origPosX: child.position.x });'
new_wheel_detect = old_door_detect + '\n      if (nLow.includes("wheel") || nLow.includes("tyre") || nLow.includes("tire") || nLow.includes("rim") || nLow.includes("disk")) wheelObjects.push(child);'
h = h.replace(old_door_detect, new_wheel_detect)

# 3. إضافة دوال وضع الليل/النهار وتغيير لون الإضاءة المحيطية ووضعيات القيادة
modes_js = """
window.setDriveVisualMode = function(mode) {
  // 0=ECO (أخضر), 1=NORMAL (سماوي), 2=SPORT (أحمر رياضي)
  const hex = mode === 0 ? 0x10b981 : (mode === 2 ? 0xef4444 : 0x38bdf8);
  cabinLight.color.setHex(hex);
  cabinLight.intensity = mode === 2 ? 2.8 : 1.8;
};

window.setDayNightMode = function(night) {
  isNightMode = night;
  hemiLight.intensity = night ? 0.65 : 1.85;
  sun.intensity = night ? 0.75 : 2.5;
  renderer.toneMappingExposure = night ? 1.15 : 1.45;
};
"""

h = h.replace("window.setBlinker = function(mode)", modes_js + "\nwindow.setBlinker = function(mode)")

# 4. تفعيل دوران العجلات الحقيقي مع السرعة في حلقة الحركة
old_controls_upd = "controls.update(); renderer.render(scene, camera);"
new_wheel_spin = """if (carSpeed > 0) {
    const spinDelta = carSpeed * 0.0045;
    wheelObjects.forEach(w => { w.rotation.x += spinDelta; });
  }
  controls.update(); renderer.render(scene, camera);"""
h = h.replace(old_controls_upd, new_wheel_spin)

open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (الإضاءة المحيطية + الليل/النهار + دوران العجلات) جاهزة!")
