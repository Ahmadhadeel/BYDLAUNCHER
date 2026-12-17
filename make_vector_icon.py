import os, glob

res_dir = "app/src/main/res"
for old_png in glob.glob(f"{res_dir}/mipmap-*/ic_launcher*.png"):
    os.remove(old_png)

anydpi = os.path.join(res_dir, "mipmap-anydpi-v26")
drawable_dir = os.path.join(res_dir, "drawable")
os.makedirs(anydpi, exist_ok=True)
os.makedirs(drawable_dir, exist_ok=True)

bg_xml = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://android.com"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#0B1120" android:pathData="M0,0h108v108h-108z"/>
    <path android:fillColor="#0284C7" android:fillAlpha="0.25" android:pathData="M54,54m-42,0a42,42 0,1 1,84 0a42,42 0,1 1,-84 0"/>
    <path android:strokeColor="#38BDF8" android:strokeWidth="2.5" android:pathData="M54,54m-40,0a40,40 0,1 1,80 0a40,40 0,1 1,-80 0"/>
    <path android:strokeColor="#F59E0B" android:strokeWidth="1.2" android:pathData="M54,54m-36,0a36,36 0,1 1,72 0a36,36 0,1 1,-72 0"/>
</vector>"""

fg_xml = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://android.com"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <!-- قوس إضاءة BYD LED العلوي -->
    <path android:strokeColor="#38BDF8" android:strokeWidth="2.2" android:strokeLineCap="round"
        android:pathData="M26,41 Q54,28 82,41"/>
    <!-- حروف BYD المرسومة هندسياً بالفضي اللامع -->
    <path android:fillColor="#FFFFFF" android:pathData="M28,46 h10 c3,0 5,1.5 5,4 c0,1.8 -1.2,3 -2.8,3.5 c2,0.5 3.3,1.8 3.3,4 c0,2.8 -2.2,4.5 -5.5,4.5 h-10 z M32,49 v3.5 h5 c1.2,0 2,-0.7 2,-1.75 c0,-1.05 -0.8,-1.75 -2,-1.75 z M32,55.5 v3.5 h5.5 c1.4,0 2.2,-0.7 2.2,-1.75 c0,-1.05 -0.8,-1.75 -2.2,-1.75 z"/>
    <path android:fillColor="#FFFFFF" android:pathData="M46,46 h4.5 l4.5,7 l4.5,-7 h4.5 l-6.8,10.2 v5.8 h-4.4 v-5.8 z"/>
    <path android:fillColor="#FFFFFF" android:pathData="M67,46 h7 c5,0 8.5,3.2 8.5,8 c0,4.8 -3.5,8 -8.5,8 h-7 z M71.2,49.5 v9 h2.8 c2.6,0 4.3,-1.8 4.3,-4.5 c0,-2.7 -1.7,-4.5 -4.3,-4.5 z"/>
    <!-- شريط Song Plus الذهبي السفلي -->
    <path android:fillColor="#F59E0B" android:pathData="M36,68 h36 c1.5,0 2.5,1 2.5,2.5 c0,1.5 -1,2.5 -2.5,2.5 h-36 c-1.5,0 -2.5,-1 -2.5,-2.5 c0,-1.5 1,-2.5 2.5,-2.5 z"/>
</vector>"""

open(os.path.join(drawable_dir, "ic_launcher_background.xml"), "w").write(bg_xml)
open(os.path.join(drawable_dir, "ic_launcher_foreground.xml"), "w").write(fg_xml)

adaptive_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://android.com">
    <background android:drawable="@drawable/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
</adaptive-icon>"""

open(os.path.join(anydpi, "ic_launcher.xml"), "w").write(adaptive_xml)
open(os.path.join(anydpi, "ic_launcher_round.xml"), "w").write(adaptive_xml)

mf = "app/src/main/AndroidManifest.xml"
ms = open(mf).read()
ms = ms.replace('android:label="BYD Pro Launcher"', 'android:label="BYD Song Plus"')
if 'android:icon=' not in ms:
    ms = ms.replace('<application', '<application android:icon="@mipmap/ic_launcher" android:roundIcon="@mipmap/ic_launcher_round"')
open(mf, "w").write(ms)
print("🚀 تم تصميم وتثبيت أيقونة BYD Song Plus الاحترافية بنجاح!")
