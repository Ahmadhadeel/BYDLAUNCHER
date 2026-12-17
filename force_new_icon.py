import os, glob, re

res_dir = "app/src/main/res"
for old_f in glob.glob(f"{res_dir}/mipmap-*/*"):
    os.remove(old_f)

drawable_dir = os.path.join(res_dir, "drawable")
os.makedirs(drawable_dir, exist_ok=True)

icon_xml = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://android.com"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#0B1120" android:pathData="M0,0h108v108h-108z"/>
    <path android:fillColor="#0284C7" android:fillAlpha="0.3" android:pathData="M54,54m-44,0a44,44 0,1 1,88 0a44,44 0,1 1,-88 0"/>
    <path android:strokeColor="#38BDF8" android:strokeWidth="3" android:pathData="M54,54m-42,0a42,42 0,1 1,84 0a42,42 0,1 1,-84 0"/>
    <path android:strokeColor="#F59E0B" android:strokeWidth="1.5" android:pathData="M54,54m-38,0a38,38 0,1 1,76 0a38,38 0,1 1,-76 0"/>
    <path android:strokeColor="#38BDF8" android:strokeWidth="2.5" android:strokeLineCap="round" android:pathData="M24,39 Q54,25 84,39"/>
    <path android:fillColor="#FFFFFF" android:pathData="M26,45 h11 c3.2,0 5.2,1.6 5.2,4.2 c0,1.9 -1.2,3.1 -2.9,3.6 c2.1,0.5 3.4,1.9 3.4,4.2 c0,2.9 -2.3,4.7 -5.7,4.7 h-11 z M30.5,48.2 v3.7 h5.2 c1.3,0 2.1,-0.7 2.1,-1.85 c0,-1.1 -0.8,-1.85 -2.1,-1.85 z M30.5,55 v3.7 h5.7 c1.5,0 2.3,-0.7 2.3,-1.85 c0,-1.1 -0.8,-1.85 -2.3,-1.85 z"/>
    <path android:fillColor="#FFFFFF" android:pathData="M45,45 h4.8 l4.7,7.3 l4.7,-7.3 h4.8 l-7.1,10.6 v6.1 h-4.8 v-6.1 z"/>
    <path android:fillColor="#FFFFFF" android:pathData="M67,45 h7.5 c5.2,0 8.8,3.4 8.8,8.35 c0,4.95 -3.6,8.35 -8.8,8.35 h-7.5 z M71.5,48.7 v9.3 h3 c2.7,0 4.5,-1.9 4.5,-4.65 c0,-2.75 -1.8,-4.65 -4.5,-4.65 z"/>
    <path android:fillColor="#F59E0B" android:pathData="M34,68 h40 c1.6,0 2.6,1.1 2.6,2.6 c0,1.5 -1,2.6 -2.6,2.6 h-40 c-1.6,0 -2.6,-1.1 -2.6,-2.6 c0,-1.5 1,-2.6 2.6,-2.6 z"/>
</vector>"""

open(os.path.join(drawable_dir, "byd_app_icon.xml"), "w").write(icon_xml)

mf = "app/src/main/AndroidManifest.xml"
ms = open(mf).read()
ms = re.sub(r'android:icon="[^"]*"', '', ms)
ms = re.sub(r'android:roundIcon="[^"]*"', '', ms)
ms = re.sub(r'android:label="[^"]*"', '', ms)
ms = ms.replace('<application', '<application android:icon="@drawable/byd_app_icon" android:roundIcon="@drawable/byd_app_icon" android:label="BYD Song Plus"')
open(mf, "w").write(ms)
print("🚀 تم مسح الأيقونة القديمة وربط أيقونة BYD Song Plus الجديدة مباشرة بنجاح!")
