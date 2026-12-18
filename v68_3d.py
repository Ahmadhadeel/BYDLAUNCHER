html_3d = """<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
<style>
  body { margin:0; overflow:hidden; background: linear-gradient(180deg, #040b1a 0%, #091e3a 42%, #020813 100%); }
  canvas { display:block; width:100vw; height:100vh; }
</style>
<script src="three.min.js"></script>
<script src="OrbitControls.js"></script>
<script src="GLTFLoader.js"></script>
</head>
<body>
<script>
const scene = new THREE.Scene();
scene.fog = new THREE.FogExp2(0x06152d, 0.024);

const camera = new THREE.PerspectiveCamera(42, window.innerWidth / window.innerHeight, 0.1, 120);
camera.position.set(0, 1.85, -4.6);

const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
renderer.setSize(window.innerWidth, window.innerHeight);
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.5;
document.body.appendChild(renderer.domElement);

const controls = new THREE.OrbitControls(camera, renderer.domElement);
controls.target.set(0, 0.75, 2.0);
controls.enableDamping = true;
controls.enablePan = false;
controls.minPolarAngle = 0.25;
controls.maxPolarAngle = Math.PI / 2 - 0.03;
controls.minDistance = 3.2;
controls.maxDistance = 8.5;

scene.add(new THREE.HemisphereLight(0x7dd3fc, 0x0f172a, 1.9));
const dirLight = new THREE.DirectionalLight(0xe0f2fe, 2.4);
dirLight.position.set(3, 8, -5);
scene.add(dirLight);

// 1. الطريق السريع المضيء بأشرطة النيون الزرقاء والبيضاء (مطابق للصورة)
const roadGeo = new THREE.PlaneGeometry(7.2, 80);
roadGeo.rotateX(-Math.PI / 2);
const roadMat = new THREE.MeshStandardMaterial({ color: 0x071326, roughness: 0.2, metalness: 0.8 });
const road = new THREE.Mesh(roadGeo, roadMat);
road.position.z = 25;
scene.add(road);

// خطوط النيون على جانبي الطريق
const railMat = new THREE.MeshBasicMaterial({ color: 0x38bdf8 });
[-3.3, 3.3].forEach(x => {
  const rail = new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.06, 80), railMat);
  rail.position.set(x, 0.03, 25);
  scene.add(rail);
});

// خطوط الطريق المتقطعة المتحركة
const dashes = [];
const dashMat = new THREE.MeshBasicMaterial({ color: 0xbae6fd });
for (let i = 0; i < 18; i++) {
  const d = new THREE.Mesh(new THREE.PlaneGeometry(0.14, 1.6), dashMat);
  d.rotation.x = -Math.PI / 2;
  d.position.set(0, 0.01, -4 + i * 4.2);
  scene.add(d);
  dashes.push(d);
}

// 2. أفق المدينة المضيء في نهاية الطريق (City Skyline)
const cityGroup = new THREE.Group();
const bldgMat = new THREE.MeshBasicMaterial({ color: 0x0ea5e9, transparent: true, opacity: 0.55 });
const winMat = new THREE.MeshBasicMaterial({ color: 0xe0f2fe });
for (let i = -14; i <= 14; i++) {
  const h = 2.5 + Math.abs(Math.sin(i * 1.7)) * 7.5;
  const w = 1.1 + (Math.abs(i) % 3) * 0.4;
  const b = new THREE.Mesh(new THREE.BoxGeometry(w, h, 1.2), bldgMat);
  b.position.set(i * 1.45, h / 2, 48);
  cityGroup.add(b);
  const spire = new THREE.Mesh(new THREE.BoxGeometry(0.12, h + 1.5, 0.12), winMat);
  spire.position.set(i * 1.45, (h + 1.5) / 2, 48);
  cityGroup.add(spire);
}
scene.add(cityGroup);

// 3. مجسم سيارتك 2024 BYD Song Plus البيضاء في منتصف الطريق من الخلف
let carModel = null, lightMaterials = [], glassMaterials = [], carSpeed = 0;
new THREE.GLTFLoader().load('models/car.glb', (gltf) => {
  carModel = gltf.scene;
  const box = new THREE.Box3().setFromObject(carModel);
  const center = box.getCenter(new THREE.Vector3());
  const size = box.getSize(new THREE.Vector3());
  const scale = 3.25 / Math.max(size.x, size.y, size.z);
  carModel.scale.setScalar(scale);
  carModel.position.set(-center.x * scale, -box.min.y * scale, -center.z * scale + 0.4);
  carModel.rotation.y = 0; // متجهة للأمام نحو أفق المدينة تماماً مثل الصورة
  carModel.traverse(c => { c.frustumCulled = false; });
  carModel.traverse((child) => {
    if (child.isMesh && child.material) {
      const mName = (child.material.name || "").toLowerCase();
      if (mName.includes("emiss") || mName.includes("tail_light") || mName.includes("hl_map")) {
        lightMaterials.push(child.material);
        if (child.material.emissive) { child.material.emissive.setHex(0xff1e1e); child.material.emissiveIntensity = 2.2; }
      }
      if (mName.includes("glass1") || mName.includes("black_glass")) glassMaterials.push(child.material);
    }
  });
  scene.add(carModel);
});

window.setSunroofState = function(lvl) {
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = lvl === 2 ? 0.05 : (lvl === 1 ? 0.25 : 0.65); m.needsUpdate = true; });
};
window.setCarState = function(winOpen, doorsOpen, lightsOn, speed) {
  carSpeed = speed;
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = winOpen ? 0.08 : 0.45; m.needsUpdate = true; });
  lightMaterials.forEach(m => { if (m.emissive) { m.emissive.setHex(0xff1e1e); m.emissiveIntensity = lightsOn ? 3.5 : 1.8; } });
};

window.addEventListener('resize', () => {
  camera.aspect = window.innerWidth / window.innerHeight;
  camera.updateProjectionMatrix();
  renderer.setSize(window.innerWidth, window.innerHeight);
});

function animate() {
  requestAnimationFrame(animate);
  const spd = 0.06 + (carSpeed * 0.008);
  dashes.forEach(d => {
    d.position.z -= spd;
    if (d.position.z < -6) d.position.z += 75.6;
  });
  controls.update();
  renderer.render(scene, camera);
}
animate();
</script>
</body>
</html>"""
open("app/src/main/assets/car3d.html", "w").write(html_3d)
print("✅ المرحلة الأولى (الطريق الليلي وأفق المدينة وسيارة BYD Song Plus في المنتصف) جاهزة!")
