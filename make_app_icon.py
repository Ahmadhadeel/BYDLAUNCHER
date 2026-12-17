import os, glob
from PIL import Image, ImageDraw, ImageFont

# 1. رسم أيقونة تطبيق احترافية عالية الدقة (512x512)
size = 512
img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
draw = ImageDraw.Draw(img)

# خلفية متدرجة كحلية داكنة فاخرة مع حواف دائرية
for y in range(size):
    r = int(11 + (y / size) * 8)
    g = int(15 + (y / size) * 28)
    b = int(25 + (y / size) * 55)
    draw.line([(0, y), (size, y)], fill=(r, g, b, 255))

# إطار نيون سماوي وذهبي مزدوج
draw.rounded_rectangle([14, 14, size-14, size-14], radius=110, outline=(56, 189, 248, 255), width=10)
draw.rounded_rectangle([28, 28, size-28, size-28], radius=98, outline=(245, 158, 11, 200), width=4)

# هالة ضوئية خلف الشعار
draw.ellipse([110, 130, 402, 360], fill=(2, 132, 199, 75))

# خط ديناميكي مستوحى من مصابيح BYD LED
draw.arc([85, 110, 427, 290], start=200, end=340, fill=(56, 189, 248, 255), width=8)
draw.arc([85, 222, 427, 402], start=20, end=160, fill=(245, 158, 11, 255), width=6)

# كتابة شعار BYD بالفضي اللامع و SONG PLUS بالذهبي
try:
    f_big = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 118)
    f_sub = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 34)
except Exception:
    f_big = ImageFont.load_default()
    f_sub = ImageFont.load_default()

draw.text((size//2, 232), "BYD", fill=(255, 255, 255, 255), font=f_big, anchor="mm")
draw.text((size//2, 326), "SONG PLUS", fill=(253, 224, 71, 255), font=f_sub, anchor="mm")

# 2. حفظ الأيقونة في جميع مجلدات mipmap وإزالة أيقونة أندرويد الافتراضية
res_dir = "app/src/main/res"
for old_xml in glob.glob(f"{res_dir}/mipmap-anydpi*/*.xml"):
    os.remove(old_xml)

for folder in ["mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi", "mipmap-xxhdpi", "mipmap-xxxhdpi"]:
    p = os.path.join(res_dir, folder)
    os.makedirs(p, exist_ok=True)
    img.save(os.path.join(p, "ic_launcher.png"))
    img.save(os.path.join(p, "ic_launcher_round.png"))

# 3. التأكد من ربطها في AndroidManifest.xml وتسمية التطبيق BYD Song Plus Pro
mf = "app/src/main/AndroidManifest.xml"
ms = open(mf).read()
ms = ms.replace('android:label="BYD Pro Launcher"', 'android:label="BYD Song Plus"')
if 'android:icon=' not in ms:
    ms = ms.replace('<application', '<application android:icon="@mipmap/ic_launcher" android:roundIcon="@mipmap/ic_launcher_round"')
open(mf, "w").write(ms)
print("🚀 تم تصميم وتثبيت أيقونة تطبيق BYD Song Plus الاحترافية بنجاح!")
