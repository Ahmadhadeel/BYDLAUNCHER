# 1. إضافة أقواس رادار حساسات الاصطفاف حول مجسم BYD Seal U في car3d.html
h = open("app/src/main/assets/car3d.html").read()
h = h.replace("controls.target.set(-0.95, 0.55, 0);", "controls.target.set(-0.75, 0.55, 0);")
h = h.replace("camera.position.set(4.1, 1.35, 4.5);", "camera.position.set(3.5, 1.4, 4.3);")

radar_code = """
const radarGroup = new THREE.Group();
const frontArc = new THREE.Mesh(
  new THREE.RingGeometry(2.1, 2.25, 32, 1, -0.5, 1.0),
  new THREE.MeshBasicMaterial({ color: 0x10b981, side: THREE.DoubleSide, transparent: true, opacity: 0.85 })
);
frontArc.rotation.x = -Math.PI / 2; frontArc.rotation.z = Math.PI / 2 - 0.45; frontArc.position.y = 0.02;

const rearArc = new THREE.Mesh(
  new THREE.RingGeometry(2.1, 2.25, 32, 1, -0.5, 1.0),
  new THREE.MeshBasicMaterial({ color: 0xf59e0b, side: THREE.DoubleSide, transparent: true, opacity: 0.85 })
);
rearArc.rotation.x = -Math.PI / 2; rearArc.rotation.z = -Math.PI / 2 - 0.45; rearArc.position.y = 0.02;

radarGroup.add(frontArc); radarGroup.add(rearArc);
radarGroup.visible = false;
scene.add(radarGroup);

window.setParkingRadar = function(active, frontDistCm, rearDistCm) {
  radarGroup.visible = active;
  if (active) {
    frontArc.material.color.setHex(frontDistCm < 40 ? 0xef4444 : (frontDistCm < 80 ? 0xf59e0b : 0x10b981));
    rearArc.material.color.setHex(rearDistCm < 40 ? 0xef4444 : (rearDistCm < 80 ? 0xf59e0b : 0x10b981));
  }
};
"""
h = h.replace("function animate()", radar_code + "\nfunction animate()")
open("app/src/main/assets/car3d.html", "w").write(h)

# 2. إضافة زر حساسات الاصطفاف وتنبيهات المسافة في MainActivity.kt
f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()
s = s.replace("private var lastExecutedCmd = \"\"", "private var lastExecutedCmd = \"\"; private var radarActive = false")

old_btns = "topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(camBtn); topBar.addView(adasBtn); topBar.addView(navBtn); topBar.addView(speedBadge)"
new_btns = """val parkBtn = TextView(this).apply {
            text = "📡 حساسات"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = roundBg("#CC64748B", "#CBD5E1", 14f); setPadding(14, 6, 14, 6)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                radarActive = !radarActive
                background = roundBg(if (radarActive) "#CCEF4444" else "#CC64748B", "#FFFFFF", 14f)
                carWeb.evaluateJavascript("setParkingRadar($radarActive, 75, 45);", null)
                triggerAction(if (radarActive) "تفعيل حساسات الاصطفاف الأمامية والخلفية" else "إيقاف حساسات الاصطفاف")
            }
        }
        topBar.addView(clockText); topBar.addView(topStatusText); topBar.addView(parkBtn); topBar.addView(camBtn); topBar.addView(adasBtn); topBar.addView(navBtn); topBar.addView(speedBadge)"""

s = s.replace(old_btns, new_btns)
open(f, "w").write(s)
print("🚀 تم إضافة حساسات الاصطفاف وتوسيط سيارة BYD Seal U بنجاح!")
