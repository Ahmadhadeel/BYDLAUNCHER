h = open("app/src/main/assets/car3d.html").read()

# 1. إضافة حلقة طاقة الشحن الخضراء المتوهجة تحت السيارة
charge_js = """
const chargeRing = new THREE.Mesh(
  new THREE.RingGeometry(1.65, 1.85, 64),
  new THREE.MeshBasicMaterial({ color: 0x10b981, side: THREE.DoubleSide, transparent: true, opacity: 0.0 })
);
chargeRing.rotation.x = -Math.PI / 2;
chargeRing.position.y = -0.38;
scene.add(chargeRing);
let isCharging = false;

window.setChargingMode = function(charging) {
  isCharging = charging;
  cabinLight.color.setHex(charging ? 0x10b981 : 0x38bdf8);
  cabinLight.intensity = charging ? 3.2 : 1.8;
};

window.playWelcomeShow = function() {
  let flashes = 0;
  const iv = setInterval(() => {
    const on = (flashes % 2 === 0);
    headBeam.intensity = on ? 3.8 : 0.0;
    tailBeam.intensity = on ? 3.2 : 0.0;
    flashes++;
    if (flashes > 5) clearInterval(iv);
  }, 260);
};
"""

h = h.replace("let isNightMode = false;", "let isNightMode = false;\n" + charge_js)

# 2. تحريك نبض حلقة الشحن الخضراء في حلقة الحركة
old_anim_end = "controls.update(); renderer.render(scene, camera);"
new_anim_end = """if (isCharging) {
    const p = 0.45 + Math.sin(Date.now() * 0.006) * 0.4;
    chargeRing.material.opacity = p;
    const sc = 1.0 + Math.sin(Date.now() * 0.004) * 0.06;
    chargeRing.scale.set(sc, sc, 1);
  } else {
    chargeRing.material.opacity = 0.0;
  }
  controls.update(); renderer.render(scene, camera);"""

h = h.replace(old_anim_end, new_anim_end)
open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (حلقات الشحن وحركة الترحيب في الـ 3D) جاهزة!")
