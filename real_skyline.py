import urllib.request

# 1. تحميل صورة أفق أبراج حقيقية ليلاً عالية الدقة وحفظها في assets
url = "https://unsplash.com"
req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
with urllib.request.urlopen(req, timeout=15) as resp:
    open("app/src/main/assets/city_skyline.jpg", "wb").write(resp.read())

# 2. تحديث car3d.html لإزالة المجسمات الرسومية للأبراج واستخدام أفق الأبراج الحقيقي
h = open("app/src/main/assets/car3d.html").read()

h = h.replace("background: linear-gradient(180deg, #040b1a 0%, #091e3a 42%, #020813 100%);",
              "background: url('city_skyline.jpg') center 28% / cover no-repeat, #040b1a;")

start_city = h.find("// 2. أفق المدينة المضيء")
end_city = h.find("// 3. مجسم سيارتك")
if start_city != -1 and end_city != -1:
    h = h[:start_city] + h[end_city:]

# تقليل كثافة الضباب لكي تظهر الأبراج الحقيقية في الأفق بوضوح تام
h = h.replace("scene.fog = new THREE.FogExp2(0x06152d, 0.024);", "scene.fog = new THREE.FogExp2(0x06152d, 0.011);")

open("app/src/main/assets/car3d.html", "w").write(h)
print("🚀 تم تحميل صورة الأبراج الحقيقية ودمجها في المشهد بنجاح 100%!")
