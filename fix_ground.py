h = """<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
<style>
  body { margin:0; overflow:hidden; background: url('scenic_bg.jpg') center/cover no-repeat, #0B0F19; }
  canvas { display:block; width:100vw; height:100vh; }
</style>
<script src="three.min.js"></script>
<script src="OrbitControls.js"></script>
<script src="GLTFLoader.js"></script>
</head>
<body>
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
controls.maxPolarAngle = Math.PI / 2 - 0.03;

scene.add(new THREE.HemisphereLight(0xffffff, 0x334155, 1.85));
const sun = new THREE.DirectionalLight(0xffffff, 2.5);
sun.position.set(6, 10, 6);
scene.add(sun);

// ظل اتصال ناعم متدرج تحت الإطارات يثبت السيارة على الأرض بصرياً
const sc = document.createElement('canvas');
sc.width = 256; sc.height = 256;
const ctx = sc.getContext('2d');
const g = ctx.createRadialGradient(128, 128, 18, 128, 128, 118);
g.addColorStop(0, 'rgba(0,0,0,0.82)');
g.addColorStop(0.55, 'rgba(0,0,0,0.38)');
g.addColorStop(1, 'rgba(0,0,0,0)');
ctx.fillStyle = g; ctx.fillRect(0, 0, 256, 256);
const shadowMesh = new THREE.Mesh(
  new THREE.PlaneGeometry(3.6, 2.1),
  new THREE.MeshBasicMaterial({ map: new THREE.CanvasTexture(sc), transparent: true, depthWrite: false })
);
shadowMesh.rotation.x = -Math.PI / 2;
shadowMesh.position.y = 0.002;
scene.add(shadowMesh);

const radarGroup = new THREE.Group();
const frontArc = new THREE.Mesh(new THREE.RingGeometry(1.75, 1.9, 32, 1, -0.5, 1.0), new THREE.MeshBasicMaterial({ color: 0x10b981, side: THREE.DoubleSide, transparent: true, opacity: 0.85 }));
frontArc.rotation.x = -Math.PI / 2; frontArc.rotation.z = Math.PI / 2 - 0.45; frontArc.position.y = 0.02;
const rearArc = new THREE.Mesh(new THREE.RingGeometry(1.75, 1.9, 32, 1, -0.5, 1.0), new THREE.MeshBasicMaterial({ color: 0xf59e0b, side: THREE.DoubleSide, transparent: true, opacity: 0.85 }));
rearArc.rotation.x = -Math.PI / 2; rearArc.rotation.z = -Math.PI / 2 - 0.45; rearArc.position.y = 0.02;
radarGroup.add(frontArc); radarGroup.add(rearArc); radarGroup.visible = false; scene.add(radarGroup);

let carModel = null, lightMaterials = [], glassMaterials = [], carSpeed = 0;

function updateResponsiveFraming() {
  const w = window.innerWidth, h = window.innerHeight;
  camera.aspect = w / h; camera.updateProjectionMatrix(); renderer.setSize(w, h);
  const dist = Math.max(4.6, 7.6 / Math.min(camera.aspect, 2.2));
  controls.minDistance = dist * 0.75; controls.maxDistance = dist * 1.45;
  camera.setViewOffset(w, h, -w * 0.185, 0, w, h);
  camera.position.set(dist * 0.72, dist * 0.25, dist * 0.72);
  controls.target.set(0, 0.36, 0); controls.update();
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
  carModel.position.set(-center.x * scale, -box.min.y * scale - 0.015, -center.z * scale);
  carModel.rotation.y = -0.55;
  shadowMesh.rotation.z = -0.55;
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
  if (active) { frontArc.material.color.setHex(fCm < 40 ? 0xef4444 : (fCm < 80 ? 0xf59e0b : 0x10b981)); rearArc.material.color.setHex(rCm < 40 ? 0xef4444 : (rCm < 80 ? 0xf59e0b : 0x10b981)); }
};
window.setSunroofState = function(lvl) { glassMaterials.forEach(m => { m.transparent = true; m.opacity = lvl === 2 ? 0.05 : (lvl === 1 ? 0.22 : 0.65); m.needsUpdate = true; }); };
window.setCarState = function(winOpen, doorsOpen, lightsOn, speed) {
  carSpeed = speed;
  glassMaterials.forEach(m => { m.transparent = true; m.opacity = winOpen ? 0.08 : 0.45; m.needsUpdate = true; });
  lightMaterials.forEach(m => { if (m.emissive) { m.emissive.setHex(lightsOn ? 0xffffff : 0x220000); m.emissiveIntensity = lightsOn ? 2.5 : 0.4; } });
};

function animate() {
  requestAnimationFrame(animate);
  controls.update(); renderer.render(scene, camera);
}
animate();
</script>
</body>
</html>"""
open("app/src/main/assets/car3d.html", "w").write(h)
print("🚀 تم تثبيت السيارة على الأرض مع ظل ناعم تحت الإطارات بنجاح!")
