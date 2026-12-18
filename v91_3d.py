h = open("app/src/main/assets/car3d.html").read()

gear_scene_js = """
window.setGearScene = function(gear) {
  const img = document.getElementById('bgImg');
  if (gear === 'P' || gear === 'N') {
    img.src = 'showroom_day.jpg';
    if (carModel) carModel.visible = false;
    shadowMesh.visible = false;
  } else {
    img.src = 'real_highway.jpg';
    if (carModel) carModel.visible = true;
    shadowMesh.visible = true;
  }
};
"""

h = h.replace("window.setDayMode = function(isDay) {", gear_scene_js + "\nwindow.setDayMode = function(isDay) {")
# البدء افتراضياً على الجير P (صورة صالة العرض الفاخرة)
h = h.replace('<img id="bgImg" src="real_highway.jpg" />', '<img id="bgImg" src="showroom_day.jpg" />')
h = h.replace("scene.add(carModel);", "carModel.visible = false;\n  scene.add(carModel);")
h = h.replace("scene.add(shadowMesh);", "shadowMesh.visible = false;\nscene.add(shadowMesh);")

open("app/src/main/assets/car3d.html", "w").write(h)
print("✅ المرحلة الأولى (التبديل التلقائي بين صالة العرض P/N والطريق D) جاهزة!")
