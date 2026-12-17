h = open("app/src/main/assets/car3d.html").read()

start_rc = h.find("const raycaster = new THREE.Raycaster();")
end_rc = h.find("function animate()")

full_raycast = """const raycaster = new THREE.Raycaster();
  const pointer = new THREE.Vector2();
  let downPos = { x: 0, y: 0 };

  renderer.domElement.addEventListener('pointerdown', (e) => {
    downPos = { x: e.clientX, y: e.clientY };
  });

  renderer.domElement.addEventListener('pointerup', (e) => {
    const dist = Math.hypot(e.clientX - downPos.x, e.clientY - downPos.y);
    if (dist < 10 && carModel && window.AndroidBridge) {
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

        if (relY > 0.68) {
          window.AndroidBridge.onPartTouched("ROOF");
        } else if (relZ < 0.25 && relY > 0.30) {
          window.AndroidBridge.onPartTouched("TRUNK");
        } else if (relY >= 0.42 && relY <= 0.68 && relZ >= 0.25 && relZ <= 0.72) {
          const isFront = relZ > 0.48;
          const isRight = relX > 0.5;
          const winId = (isFront ? "FRONT_" : "REAR_") + (isRight ? "RIGHT" : "LEFT");
          window.AndroidBridge.onPartTouched(winId);
        }
      }
    }
  });

  window.setSunroofState = function(openLevel) {
    glassMaterials.forEach(m => {
      m.transparent = true;
      m.opacity = openLevel === 2 ? 0.05 : (openLevel === 1 ? 0.22 : 0.65);
      m.needsUpdate = true;
    });
  };
"""

h = h[:start_rc] + full_raycast + "\n  " + h[end_rc:]
open("app/src/main/assets/car3d.html", "w").write(h)

f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace("fun onRoofClicked() { handler.post { showSunroofMenu() } }", "fun onPartTouched(part: String) { handler.post { showPartControlMenu(part) } }")

old_menu = s[s.find("    private fun showSunroofMenu()"):s.find("    private fun sync3D()")]
new_menu = """    private fun showPartControlMenu(part: String) {
        when (part) {
            "ROOF" -> {
                val opts = arrayOf("☀️ فتح الستارة البانورامية", "🌑 إغلاق الستارة البانورامية", "🪟 فتح فتحة السقف بالكامل", "🔒 إغلاق فتحة السقف", "💨 تهوية فتحة السقف (Tilt)")
                AlertDialog.Builder(this).setTitle("التحكم بالسقف البانورامي والستارة").setItems(opts) { _, w ->
                    val lvl = when (w) { 2 -> 2; 0, 4 -> 1; else -> 0 }
                    carWeb.evaluateJavascript("setSunroofState($lvl);", null)
                    triggerAction(opts[w])
                }.show()
            }
            "TRUNK" -> {
                val opts = arrayOf("📦 فتح الصندوق الخلفي بالكامل", "🔒 إغلاق الصندوق الخلفي", "📐 فتح الصندوق الخلفي جزئياً (50%)")
                AlertDialog.Builder(this).setTitle("التحكم بالصندوق الخلفي الكهربائي").setItems(opts) { _, w ->
                    triggerAction(opts[w])
                }.show()
            }
            else -> {
                val winName = when (part) {
                    "FRONT_LEFT" -> "النافذة الأمامية اليسرى (السائق)"
                    "FRONT_RIGHT" -> "النافذة الأمامية اليمنى (الراكب)"
                    "REAR_LEFT" -> "النافذة الخلفية اليسرى"
                    else -> "النافذة الخلفية اليمنى"
                }
                val opts = arrayOf(
                    "🪟 فتح $winName",
                    "🔒 إغلاق $winName",
                    "💨 تهوية $winName (15%)",
                    "🔓 فتح جميع النوافذ الأربع",
                    "🛡️ إغلاق جميع النوافذ الأربع"
                )
                AlertDialog.Builder(this).setTitle(winName).setItems(opts) { _, w ->
                    val openVisual = (w == 0 || w == 2 || w == 3)
                    carWeb.evaluateJavascript("setSunroofState(${if (openVisual) 1 else 0});", null)
                    triggerAction(opts[w])
                }.show()
            }
        }
    }

"""

s = s.replace(old_menu, new_menu)
open(f, "w").write(s)
print("🚀 تم تفعيل اللمس على النوافذ الأربع والصندوق الخلفي مع السقف بنجاح!")
