import os, urllib.request, json, re

os.makedirs("app/src/main/assets/cars", exist_ok=True)
models = [
    ("song_plus", "BYD Song Plus"), ("seal", "BYD Seal"), ("seal_gt", "BYD Seal 06 GT"),
    ("han", "BYD Han"), ("tang", "BYD Tang"), ("qin_plus", "BYD Qin Plus"),
    ("atto3", "BYD Atto 3"), ("dolphin", "BYD Dolphin"), ("seagull", "BYD Seagull"),
    ("u8", "Yangwang U8"), ("bao5", "Fangchengbao Bao 5"), ("denza_d9", "Denza D9")
]

headers = {'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'}
for key, query in models:
    try:
        api = f"https://wikimedia.org+{urllib.parse.quote(query)}&gsrnamespace=6&gsrlimit=1&prop=imageinfo&iiprop=url&iiurlwidth=640&format=json"
        req = urllib.request.Request(api, headers=headers)
        data = json.loads(urllib.request.urlopen(req, timeout=10).read().decode())
        pages = data.get("query", {}).get("pages", {})
        for p in pages.values():
            img_url = p["imageinfo"][0].get("thumburl") or p["imageinfo"][0]["url"]
            img_req = urllib.request.Request(img_url, headers=headers)
            with open(f"app/src/main/assets/cars/{key}.jpg", "wb") as f:
                f.write(urllib.request.urlopen(img_req, timeout=10).read())
            print(f"✅ تم حفظ صورة: {query}")
    except Exception as e:
        print(f"⚠️ تعذر تحميل {query}: {e}")
