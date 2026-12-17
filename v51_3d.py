h = open("app/src/main/assets/car3d.html").read()

# 1. إضافة أضواء خارجية حقيقية وغمازات وأبواب متحركة داخل مشهد 3D
lights_doors_js = """
const headBeam = new THREE.PointLight(0xffffff, 0, 7);
headBeam.position.set(0, 0.3, 2.2);
scene.add(headBeam);

const tailBeam = new THREE.PointLight(0xff1e1e, 0, 6);
tailBeam.position.set(0, 0.35, -2.2);
scene.add(tailBeam);

// مصابيح الغمازات الجانبية/الأمامية/الخلفية
const blinkerGeo = new THREE.SphereGeometry(0.08, 12, 12);
const leftBlinkerMat = new THREE.MeshBasicMaterial({ color: 0xf59e0b, transparent: true, opacity: 0.0 });
const rightBlinkerMat = new THREE.MeshBasicMaterial({ color: 0xf59e0b, transparent: true, opacity: 0.0 });

const blinkFL = new THREE.Mesh(blinkerGeo, leftBlinkerMat); blinkFL.position.set(0.75, 0.25, 1.65);
const blinkRL = new THREE.Mesh(blinkerGeo, leftBlinkerMat); blinkRL.position.set(0.75, 0.32, -1.65);
const blinkFR = new THREE.Mesh(blinkerGeo, rightBlinkerMat); blinkFR.position.set(-0.75, 0.25, 1.65);
const blinkRR = new THREE.Mesh(blinkerGeo, rightBlinkerMat); blinkRR.position.set(-0.75, 0.32, -1.65);
scene.add(blinkFL); scene.add(blinkRL); scene.add(blinkFR); scene.add(blinkRR);

let doorMeshes = [];
let blinkerMode = 0; // 0=Off, 1=Left, 2=Right, 3=Hazard
let doorsTargetOpen = false;
"""

h = h.replace("let carModel = null, lightMaterials = [], glassMaterials = [], carSpeed = 0;",
              "let carModel = null, lightMaterials = [], glassMaterials = [], carSpeed = 0;\n" + lights_doors_js)

# 2. التقاط أجزاء الأبواب ومصابيح الإشارة داخل مجسم BYD Seal U عند التحميل
old_traverse = """      if (mName.includes("emiss") || mName.includes("tail_light") || mName.includes("hl_map")) lightMaterials.push(child.material);
      if (mName.includes("glass1") || mName.includes("black_glass")) glassMaterials.push(child.material);"""

new_traverse = """      if (mName.includes("emiss") || mName.includes("tail_light") || mName.includes("hl_map") || mName.includes("light")) lightMaterials.push(child.material);
      if (mName.includes("glass1") || mName.includes("black_glass")) glassMaterials.push(child.material);
      const nLow = (child.name || "").toLowerCase();
      if (nLow.includes("door") || nLow.includes("dr_") || nLow.includes("porte")) doorMeshes.push({ mesh: child, origRotY: child.rotation.y, origPosX: child.position.x });"""

h = h.replace(old_traverse, new_traverse)

# 3. تحديث دوال التحكم بالأضواء والغمازات والأبواب وحلقة الحركة
old_set_state = """window.setCarState = function(winOpen, doorsOpen, lightsOn, speed) {
  carSpeed = speed;
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = winOpen ? 0.08 : 0.45; m.needsUpdate = true; });
  lightMaterials.forEach(m => { if (m.emissive) { m.emissive.setHex(lightsOn ? 0xffffff : 0x220000); m.emissiveIntensity = lightsOn ? 2.5 : 0.4; } });
};"""

new_set_state = """window.setBlinker = function(mode) { blinkerMode = mode; };
window.setCarState = function(winOpen, doorsOpen, lightsOn, speed) {
  carSpeed = speed;
  doorsTargetOpen = doorsOpen;
  headBeam.intensity = lightsOn ? 3.2 : 0.0;
  tailBeam.intensity = lightsOn ? 2.6 : 0.0;
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = winOpen ? 0.08 : 0.45; m.needsUpdate = true; });
  lightMaterials.forEach(m => {
    if (m.emissive) {
      m.emissive.setHex(lightsOn ? 0xffffff : 0x110000);
      m.emissiveIntensity = lightsOn ? 3.5 : 0.2;
    }
  });
};"""

h = h.replace(old_set_state, new_set_state)

old_anim = "function animate() {\n  requestAnimationFrame(animate);"
new_anim = """function animate() {
  requestAnimationFrame(animate);
  const pulse = (Math.sin(Date.now() * 0.012) > 0) ? 0.95 : 0.0;
  leftBlinkerMat.opacity = (blinkerMode === 1 || blinkerMode === 3) ? pulse : 0.0;
  rightBlinkerMat.opacity = (blinkerMode === 2 || blinkerMode === 3) ? pulse : 0.0;

  // تحريك الأبواب بنعومة عند الفتح والإغلاق
  doorMeshes.forEach(d => {
    const sign = d.origPosX >= 0 ? -1 : 1;
    const targetRot = doorsTargetOpen ? (d.origRotY + sign * 0.55) : d.origRotY;
    d.mesh.rotation.y += (targetRot - d.mesh.rotation.y) * 0.12;
  });"""

h = h.replace(old_anim, new_anim)
open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (الأضواء الخارجية + الغمازات + الأبواب المتحركة في 3D) جاهزة!")
