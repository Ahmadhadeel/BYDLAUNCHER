h = open("app/src/main/assets/car3d.html").read()

# 1. إضافة البساط الضوئي الترحيبي بجانب الأبواب + متغيرات تحريك الكاميرا السينمائية
art_3d_js = """
const carpetGeo = new THREE.PlaneGeometry(2.2, 0.75);
const carpetMat = new THREE.MeshBasicMaterial({ color: 0x38bdf8, transparent: true, opacity: 0.0, side: THREE.DoubleSide });
const leftCarpet = new THREE.Mesh(carpetGeo, carpetMat);
leftCarpet.rotation.x = -Math.PI / 2; leftCarpet.position.set(1.25, -0.395, 0);
const rightCarpet = new THREE.Mesh(carpetGeo, carpetMat);
rightCarpet.rotation.x = -Math.PI / 2; rightCarpet.position.set(-1.25, -0.395, 0);
scene.add(leftCarpet); scene.add(rightCarpet);

let targetCamPos = null;
window.setCameraAngle = function(angle) {
  const w = window.innerWidth, ht = window.innerHeight;
  const dist = Math.max(4.6, 7.6 / Math.min(w / ht, 2.2));
  if (angle === 0) targetCamPos = new THREE.Vector3(0.05, dist * 0.22, dist * 1.02); // أمامي
  else if (angle === 1) targetCamPos = new THREE.Vector3(dist * 1.02, dist * 0.24, 0.05); // جانبي
  else targetCamPos = new THREE.Vector3(0.1, dist * 0.95, dist * 0.35); // علوي
};

window.setScreensaver = function(active) {
  controls.autoRotate = active;
  controls.autoRotateSpeed = 1.2;
};
"""

h = h.replace("let isCharging = false;", "let isCharging = false;\n" + art_3d_js)

# 2. ربط البساط الضوئي بفتح الأبواب والترحيب
h = h.replace("doorsTargetOpen = doorsOpen;", "doorsTargetOpen = doorsOpen;\n  carpetMat.opacity = doorsOpen ? 0.55 : 0.0;")
h = h.replace("tailBeam.intensity = on ? 3.2 : 0.0;", "tailBeam.intensity = on ? 3.2 : 0.0;\n    carpetMat.opacity = on ? 0.65 : 0.0;")

# 3. تحريك الكاميرا بنعومة سينمائية عند اختيار زاوية
old_render = "controls.update(); renderer.render(scene, camera);"
smooth_cam = """if (targetCamPos) {
    camera.position.lerp(targetCamPos, 0.08);
    if (camera.position.distanceTo(targetCamPos) < 0.05) targetCamPos = null;
  }
  controls.update(); renderer.render(scene, camera);"""
h = h.replace(old_render, smooth_cam)

open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (زوايا الكاميرا السينمائية + البساط الضوئي + وضع العرض) جاهزة!")
