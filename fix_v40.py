# 1. إعادة تحميل مجسم BYD Seal U 3D في car3d.html بدون أي ظل أسود
html_3d = """<!DOCTYPE html>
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
const camera = new THREE.PerspectiveCamera(36, window.innerWidth/window.innerHeight, 0.1, 100);
camera.position.set(4.1, 1.35, 4.5);

const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
renderer.setSize(window.innerWidth, window.innerHeight);
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.45;
document.body.appendChild(renderer.domElement);

const controls = new THREE.OrbitControls(camera, renderer.domElement);
controls.target.set(-0.95, 0.55, 0);
controls.enableDamping = true;
controls.maxPolarAngle = Math.PI / 2 - 0.03;
controls.minDistance = 2.6;
controls.maxDistance = 8.0;

scene.add(new THREE.HemisphereLight(0xffffff, 0x334155, 1.8));
const sun = new THREE.DirectionalLight(0xffffff, 2.5);
sun.position.set(6, 10, 6);
scene.add(sun);

let carModel = null, lightMaterials = [], glassMaterials = [], carSpeed = 0;

new THREE.GLTFLoader().load('models/car.glb', (gltf) => {
  carModel = gltf.scene;
  const box = new THREE.Box3().setFromObject(carModel);
  const center = box.getCenter(new THREE.Vector3());
  const size = box.getSize(new THREE.Vector3());
  const scale = 3.85 / Math.max(size.x, size.y, size.z);
  carModel.scale.setScalar(scale);
  carModel.position.set(-center.x * scale, -box.min.y * scale, -center.z * scale);
  carModel.rotation.y = -0.45;

  carModel.traverse((child) => {
    if (child.isMesh && child.material) {
      const mName = (child.material.name || "").toLowerCase();
      if (mName.includes("emiss") || mName.includes("tail_light") || mName.includes("hl_map")) lightMaterials.push(child.material);
      if (mName.includes("glass1") || mName.includes("black_glass")) glassMaterials.push(child.material);
    }
  });
  scene.add(carModel);
});

const raycaster = new THREE.Raycaster();
const pointer = new THREE.Vector2();
let downPos = { x: 0, y: 0 };
renderer.domElement.addEventListener('pointerdown', (e) => { downPos = { x: e.clientX, y: e.clientY }; });
renderer.domElement.addEventListener('pointerup', (e) => {
  if (Math.hypot(e.clientX - downPos.x, e.clientY - downPos.y) < 10 && carModel && window.AndroidBridge) {
    pointer.x = (e.clientX / window.innerWidth) * 2 - 1;
    pointer.y = -(e.clientY / window.innerHeight) * 2 + 1;
    raycaster.setFromCamera(pointer, camera);
    const hits = raycaster.intersectObject(carModel, true);
    if (hits.length > 0) {
      const pt = hits[0].point;
      const box = new THREE.Box3().setFromObject(carModel);
      const relX = (pt.x - box.min.x) / (box.max.x - box.min.x);
      const relY = (pt.y - box.min.y) / (box.max.y - box.min.y);
      const relZ = (pt.z - box.min.z) / (box.max.z - box.min.z);
      if (relY > 0.68) window.AndroidBridge.onPartTouched("ROOF");
      else if (relZ < 0.25 && relY > 0.30) window.AndroidBridge.onPartTouched("TRUNK");
      else if (relY >= 0.42 && relY <= 0.68) {
        const winId = (relZ > 0.48 ? "FRONT_" : "REAR_") + (relX > 0.5 ? "RIGHT" : "LEFT");
        window.AndroidBridge.onPartTouched(winId);
      }
    }
  }
});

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
  if (carSpeed > 0 && carModel) carModel.position.y = Math.sin(Date.now() * 0.02) * 0.008;
  controls.update();
  renderer.render(scene, camera);
}
animate();
</script>
</body>
</html>"""
open("app/src/main/assets/car3d.html", "w").write(html_3d)

# 2. ضبط ارتفاع صف كفاءة القيادة 99 في MainActivity.kt
f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace("layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 96)",
              "layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)")
open(f, "w").write(s)
print("🚀 تم إعادة مجسم سيارتك BYD Seal U 3D وضبط صف الكفاءة بنجاح!")
