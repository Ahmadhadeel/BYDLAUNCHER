html_3d = """<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
<style>
  body { margin:0; overflow:hidden; background:#0B0F19; transition: background 0.8s ease; }
  canvas { display:block; width:100vw; height:100vh; }
</style>
<script src="three.min.js"></script>
<script src="OrbitControls.js"></script>
<script src="GLTFLoader.js"></script>
</head>
<body id="bgBody">
<script>
const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(35, window.innerWidth / window.innerHeight, 0.1, 100);
const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
renderer.setSize(window.innerWidth, window.innerHeight);
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.45;
document.body.appendChild(renderer.domElement);

const controls = new THREE.OrbitControls(camera, renderer.domElement);
controls.enableDamping = true;
controls.enablePan = false;
controls.minPolarAngle = 0.28;
controls.maxPolarAngle = Math.PI / 2 - 0.02;

scene.add(new THREE.HemisphereLight(0xffffff, 0x334155, 1.8));
const sun = new THREE.DirectionalLight(0xffffff, 2.5);
sun.position.set(6, 10, 6);
scene.add(sun);

const pCount = 260;
const pGeo = new THREE.BufferGeometry();
const pPos = new Float32Array(pCount * 3);
for (let i = 0; i < pCount * 3; i += 3) {
  pPos[i] = (Math.random() - 0.5) * 18;
  pPos[i+1] = Math.random() * 6;
  pPos[i+2] = (Math.random() - 0.5) * 18;
}
pGeo.setAttribute('position', new THREE.BufferAttribute(pPos, 3));
const pMat = new THREE.PointsMaterial({ color: 0x7dd3fc, size: 0.06, transparent: true, opacity: 0.75 });
const particles = new THREE.Points(pGeo, pMat);
scene.add(particles);

const gridHelper = new THREE.GridHelper(28, 36, 0x38bdf8, 0x1e293b);
gridHelper.position.y = -0.01;
gridHelper.material.transparent = true;
gridHelper.material.opacity = 0.35;
scene.add(gridHelper);

const radarGroup = new THREE.Group();
const frontArc = new THREE.Mesh(
  new THREE.RingGeometry(1.75, 1.9, 32, 1, -0.5, 1.0),
  new THREE.MeshBasicMaterial({ color: 0x10b981, side: THREE.DoubleSide, transparent: true, opacity: 0.85 })
);
frontArc.rotation.x = -Math.PI / 2; frontArc.rotation.z = Math.PI / 2 - 0.45; frontArc.position.y = 0.02;
const rearArc = new THREE.Mesh(
  new THREE.RingGeometry(1.75, 1.9, 32, 1, -0.5, 1.0),
  new THREE.MeshBasicMaterial({ color: 0xf59e0b, side: THREE.DoubleSide, transparent: true, opacity: 0.85 })
);
rearArc.rotation.x = -Math.PI / 2; rearArc.rotation.z = -Math.PI / 2 - 0.45; rearArc.position.y = 0.02;
radarGroup.add(frontArc); radarGroup.add(rearArc);
radarGroup.visible = false;
scene.add(radarGroup);

let carModel = null, lightMaterials = [], glassMaterials = [], carSpeed = 0;

window.setTheme = function(idx) {
  const body = document.getElementById('bgBody');
  if (idx === 0) {
    body.style.background = "url('scenic_bg.jpg') center/cover no-repeat, linear-gradient(180deg, #0f172a, #0284c7)";
    pMat.color.setHex(0xbae6fd); pMat.size = 0.06; gridHelper.visible = false; sun.color.setHex(0xffffff);
  } else if (idx === 1) {
    body.style.background = "radial-gradient(circle at 70% 25%, #1e1b4b 0%, #050508 85%)";
    pMat.color.setHex(0xef4444); pMat.size = 0.07; gridHelper.visible = true; gridHelper.material.color.setHex(0xef4444); sun.color.setHex(0x93c5fd);
  } else if (idx === 2) {
    body.style.background = "linear-gradient(180deg, #451a03 0%, #9a3412 45%, #0f172a 100%)";
    pMat.color.setHex(0xfde047); pMat.size = 0.065; gridHelper.visible = true; gridHelper.material.color.setHex(0xf59e0b); sun.color.setHex(0xfdba74);
  } else {
    body.style.background = "radial-gradient(circle at 70% 30%, #0c4a6e 0%, #020617 85%)";
    pMat.color.setHex(0x38bdf8); pMat.size = 0.055; gridHelper.visible = true; gridHelper.material.color.setHex(0x38bdf8); sun.color.setHex(0xe0f2fe);
  }
};
setTheme(0);

function updateResponsiveFraming() {
  const w = window.innerWidth, h = window.innerHeight;
  camera.aspect = w / h; camera.updateProjectionMatrix(); renderer.setSize(w, h);
  const dist = Math.max(4.6, 7.6 / Math.min(camera.aspect, 2.2));
  controls.minDistance = dist * 0.75; controls.maxDistance = dist * 1.45;
  camera.setViewOffset(w, h, -w * 0.185, 0, w, h);
  camera.position.set(dist * 0.72, dist * 0.30, dist * 0.72);
  controls.target.set(0, 0.45, 0); controls.update();
}
window.addEventListener('resize', updateResponsiveFraming);
updateResponsiveFraming();

new THREE.GLTFLoader().load('models/car.glb', (gltf) => {
  carModel = gltf.scene;
  const box = new THREE.Box3().setFromObject(carModel);
  const center = box.getCenter(new THREE.Vector3());
  const size = box.getSize(new THREE.Vector3());
  const scale = 3.1 / Math.max(size.x, size.y, size.z);
  carModel.scale.setScalar(scale);
  carModel.position.set(-center.x * scale, -box.min.y * scale, -center.z * scale);
  carModel.rotation.y = -0.55;
  carModel.traverse(c => { c.frustumCulled = false; });
  carModel.traverse((child) => {
    if (child.isMesh && child.material) {
      const mName = (child.material.name || "").toLowerCase();
      if (mName.includes("emiss") || mName.includes("tail_light") || mName.includes("hl_map")) lightMaterials.push(child.material);
      if (mName.includes("glass1") || mName.includes("black_glass")) glassMaterials.push(child.material);
    }
  });
  scene.add(carModel); updateResponsiveFraming();
});

const raycaster = new THREE.Raycaster();
const pointer = new THREE.Vector2();
let downPos = { x: 0, y: 0 };
renderer.domElement.addEventListener('pointerdown', (e) => { downPos = { x: e.clientX, y: e.clientY }; });
renderer.domElement.addEventListener('pointerup', (e) => {
  if (Math.hypot(e.clientX - downPos.x, e.clientY - downPos.y) < 10 && carModel && window.AndroidBridge) {
    pointer.x = (e.clientX / window.innerWidth) * 2 - 1; pointer.y = -(e.clientY / window.innerHeight) * 2 + 1;
    raycaster.setFromCamera(pointer, camera);
    const hits = raycaster.intersectObject(carModel, true);
    if (hits.length > 0) {
      const pt = hits[0].point; const box = new THREE.Box3().setFromObject(carModel);
      const relX = (pt.x - box.min.x) / (box.max.x - box.min.x);
      const relY = (pt.y - box.min.y) / (box.max.y - box.min.y);
      const relZ = (pt.z - box.min.z) / (box.max.z - box.min.z);
      if (relY > 0.68) window.AndroidBridge.onPartTouched("ROOF");
      else if (relZ < 0.25 && relY > 0.30) window.AndroidBridge.onPartTouched("TRUNK");
      else if (relY >= 0.42 && relY <= 0.68) window.AndroidBridge.onPartTouched((relZ > 0.48 ? "FRONT_" : "REAR_") + (relX > 0.5 ? "RIGHT" : "LEFT"));
    }
  }
});

window.setParkingRadar = function(active, fCm, rCm) {
  radarGroup.visible = active;
  if (active) {
    frontArc.material.color.setHex(fCm < 40 ? 0xef4444 : (fCm < 80 ? 0xf59e0b : 0x10b981));
    rearArc.material.color.setHex(rCm < 40 ? 0xef4444 : (rCm < 80 ? 0xf59e0b : 0x10b981));
  }
};
window.setSunroofState = function(lvl) {
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = lvl === 2 ? 0.05 : (lvl === 1 ? 0.22 : 0.65); m.needsUpdate = true; });
};
window.setCarState = function(winOpen, doorsOpen, lightsOn, speed) {
  carSpeed = speed;
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = winOpen ? 0.08 : 0.45; m.needsUpdate = true; });
  lightMaterials.forEach(m => { if (m.emissive) { m.emissive.setHex(lightsOn ? 0xffffff : 0x220000); m.emissiveIntensity = lightsOn ? 2.5 : 0.4; } });
};

function animate() {
  requestAnimationFrame(animate);
  const posArr = particles.geometry.attributes.position.array;
  const flowSpeed = 0.012 + (carSpeed * 0.0015);
  for (let i = 0; i < posArr.length; i += 3) {
    posArr[i + 2] += flowSpeed; if (posArr[i + 2] > 9) posArr[i + 2] = -9;
    posArr[i + 1] += Math.sin(Date.now() * 0.002 + i) * 0.002;
  }
  particles.geometry.attributes.position.needsUpdate = true;
  if (gridHelper.visible) gridHelper.position.z = (gridHelper.position.z + flowSpeed * 1.8) % 0.78;
  if (carSpeed > 0 && carModel) carModel.position.y = Math.sin(Date.now() * 0.02) * 0.008;
  controls.update(); renderer.render(scene, camera);
}
animate();
</script>
</body>
</html>"""
open("app/src/main/assets/car3d.html", "w").write(html_3d)
print("✅ المرحلة الأولى (car3d.html بالخلفيات المتحركة الأربع) جاهزة!")
