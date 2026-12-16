f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

new_models = '''    private val bydModels = listOf(
        "BYD Song Plus DM-i / EV" to "song_plus.jpg",
        "BYD Seal EV / DM-i" to "seal.jpg",
        "BYD Seal 06 GT" to "seal_gt.jpg",
        "BYD Han EV / DM-i" to "han.jpg",
        "BYD Tang EV / DM-p" to "tang.jpg",
        "BYD Qin Plus DM-i / EV" to "qin_plus.jpg",
        "BYD Yuan Plus (Atto 3)" to "atto3.jpg",
        "BYD Dolphin" to "dolphin.jpg",
        "BYD Seagull" to "seagull.jpg",
        "BYD Yangwang U8" to "u8.jpg",
        "BYD Fangchengbao Bao 5" to "bao5.jpg",
        "BYD Denza D9" to "denza_d9.jpg"
    )'''

s = s[:s.find("    private val wikimedia")] + new_models + s[s.find("    override fun onCreate"):]
s = s.replace('prefs.getString("car_url", bydModels[0].second) ?: bydModels[0].second', 'prefs.getString("car_file", "song_plus.jpg") ?: "song_plus.jpg"')
s = s.replace('.putString("car_url", url)', '.putString("car_file", url)')

old_loader = s[s.find("    private fun loadCarPhoto"):s.find("    private fun showCarSelector")]
new_loader = '''    private fun loadCarPhoto(fileName: String) {
        try {
            assets.open("cars/$fileName").use { stream ->
                road3D.carBitmap = BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            road3D.carBitmap = null
        }
    }

'''
s = s.replace(old_loader, new_loader)
s = s.replace('"https://" + "https://open-meteo.com"', '"https://" + "https://open-meteo.com"')
open(f, "w").write(s)
print("🚀 تم ربط الصور الحقيقية المحفوظة محلياً بنجاح!")
