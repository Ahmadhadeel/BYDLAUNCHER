h = open("app/src/main/assets/car3d.html").read()

xray_sonar_js = """
// 1. مجسم بطارية BYD Blade Battery والمحرك الداخلي لوضع X-Ray
const xrayGroup = new THREE.Group();
const bladePack = new THREE.Mesh(
  new THREE.BoxGeometry(1.35, 0.14, 2.2),
  new THREE.MeshBasicMaterial({ color: 0x10b981, wireframe: true, transparent: true, opacity: 0.85 })
);
bladePack.position.set(0, -0.18, 0);
const bladeCore = new THREE.Mesh(
  new THREE.BoxGeometry(1.30, 0.10, 2.15),
  new THREE.MeshBasicMaterial({ color: 0x059669, transparent: true, opacity: 0.45 })
);
bladeCore.position.set(0, -0.18, 0);
const frontMotor = new THREE.Mesh(
  new THREE.CylinderGeometry(0.22, 0.22, 0.65, 16),
  new THREE.MeshBasicMaterial({ color: 0x38bdf8, wireframe: true })
);
frontMotor.rotation.z = Math.PI / 2; frontMotor.position.set(0, -0.12, 1.35);
xrayGroup.add(bladePack); xrayGroup.add(bladeCore); xrayGroup.add(frontMotor);
xrayGroup.visible = false;
scene.add(xrayGroup);

// 2. موجات سونار دائرية نابضة حول السيارة
const sonarWave = new THREE.Mesh(
  new THREE.RingGeometry(1.5, 1.62, 64),
  new THREE.MeshBasicMaterial({ color: 0x38bdf8, side: THREE.DoubleSide, transparent: true, opacity: 0.0 })
);
sonarWave.rotation.x = -Math.PI / 2; sonarWave.position.y = -0.385;
scene.add(sonarWave);

let isXray = false;
let bodyMaterials = [];

window.setXrayMode = function(active) {
  isXray = active;
  xrayGroup.visible = active;
  bodyMaterials.forEach(m => {
    m.transparent = active;
    m.opacity = active ? 0.16 : 1.0;
    m.needsUpdate = true;
  });
};
"""

h = h.replace("let isRegenActive = false;", "let isRegenActive = false;\n" + xray_sonar_js)

# التقاط خامات هيكل السيارة لتفعيل الشفافية عليها في وضع X-Ray
old_mat_loop = 'if (mName.includes("glass1") || mName.includes("black_glass")) glassMaterials.push(child.material);'
new_mat_loop = old_mat_loop + '\n      else bodyMaterials.push(child.material);'
h = h.replace(old_mat_loop, new_mat_loop)

# تحريك موجات السونار النابضة في حلقة الحركة
old_regen_anim = "if (isCharging || isRegenActive) {"
new_sonar_anim = """if (radarGroup.visible) {
    const tSonar = (Date.now() % 1600) / 1600;
    const sScale = 1.0 + tSonar * 0.65;
    sonarWave.scale.set(sScale, sScale, 1);
    sonarWave.material.opacity = (1.0 - tSonar) * 0.75;
  } else {
    sonarWave.material.opacity = 0.0;
  }
  if (isCharging || isRegenActive) {"""
h = h.replace(old_regen_anim, new_sonar_anim)

open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (وضع X-Ray لبطارية Blade وموجات السونار في الـ 3D) جاهزة!")
