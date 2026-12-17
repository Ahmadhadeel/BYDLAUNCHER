h = open("app/src/main/assets/car3d.html").read()

raycast_code = """
  const raycaster = new THREE.Raycaster();
  const pointer = new THREE.Vector2();
  let downPos = { x: 0, y: 0 };

  renderer.domElement.addEventListener('pointerdown', (e) => {
    downPos = { x: e.clientX, y: e.clientY };
  });

  renderer.domElement.addEventListener('pointerup', (e) => {
    const dist = Math.hypot(e.clientX - downPos.x, e.clientY - downPos.y);
    if (dist < 10 && carModel) {
      pointer.x = (e.clientX / window.innerWidth) * 2 - 1;
      pointer.y = -(e.clientY / window.innerHeight) * 2 + 1;
      raycaster.setFromCamera(pointer, camera);
      const hits = raycaster.intersectObject(carModel, true);
      if (hits.length > 0) {
        const hitPoint = hits[0].point;
        const box = new THREE.Box3().setFromObject(carModel);
        const relY = (hitPoint.y - box.min.y) / (box.max.y - box.min.y);
        if (relY > 0.68 && window.AndroidBridge) {
          window.AndroidBridge.onRoofClicked();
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

h = h.replace("function animate()", raycast_code + "\n  function animate()")
open("app/src/main/assets/car3d.html", "w").write(h)

f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace("import android.webkit.WebView", "import android.webkit.WebView\nimport android.webkit.JavascriptInterface")
s = s.replace("settings.domStorageEnabled = true", "settings.domStorageEnabled = true\n            addJavascriptInterface(object {\n                @JavascriptInterface\n                fun onRoofClicked() { handler.post { showSunroofMenu() } }\n            }, \"AndroidBridge\")")

roof_fn = """
    private fun showSunroofMenu() {
        val options = arrayOf(
            "☀️ فتح الستارة البانورامية",
            "🌑 إغلاق الستارة البانورامية",
            "🪟 فتح فتحة السقف بالكامل",
            "🔒 إغلاق فتحة السقف",
            "💨 تهوية فتحة السقف (Tilt)"
        )
        AlertDialog.Builder(this)
            .setTitle("التحكم بالسقف البانورامي والستارة")
            .setItems(options) { _, which ->
                val chosen = options[which]
                val level = when (which) { 2 -> 2; 0, 4 -> 1; else -> 0 }
                carWeb.evaluateJavascript("setSunroofState($level);", null)
                triggerAction(chosen)
            }.show()
    }
"""

s = s.replace("    private fun sync3D()", roof_fn + "\n    private fun sync3D()")
open(f, "w").write(s)
print("🚀 تم تفعيل اللمس المباشر على سقف السيارة للتحكم بالستارة وفتحة السقف بنجاح!")
