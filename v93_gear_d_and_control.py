# 1. تحديث قراءة الجير D (دعم القيم 3 و 4 و 5) + إرسال أوامر التحكم عبر مساعد BYD الرسمي (com.byd.assistanting)
bf = "app/src/main/java/com/byd/launcher/BydVehicleBridge.kt"
bs = open(bf).read()

old_gear_fn = """    fun getCurrentGear(context: Context): String {
        return try {
            val gb = invokeDevice(context, "android.hardware.bydauto.gearbox.BYDAutoGearboxDevice")
            val g = gb?.javaClass?.getMethod("getGearboxAutoModeType")?.invoke(gb) as? Int
            when (g) { 1 -> "P"; 2 -> "R"; 3 -> "N"; 4 -> "D"; else -> "" }
        } catch (e: Exception) { "" }
    }"""

new_gear_fn = """    fun getCurrentGear(context: Context): String {
        return try {
            val gb = invokeDevice(context, "android.hardware.bydauto.gearbox.BYDAutoGearboxDevice")
            val g = gb?.javaClass?.getMethod("getGearboxAutoModeType")?.invoke(gb) as? Int
            when (g) {
                1 -> "P"
                2 -> "R"
                3 -> "N"
                4, 5, 6 -> "D"
                else -> ""
            }
        } catch (e: Exception) { "" }
    }"""

assert old_gear_fn in bs, "old_gear_fn not found"
bs = bs.replace(old_gear_fn, new_gear_fn)

# إضافة إرسال الأوامر الرسمية إلى مساعد BYD الصوتي (com.byd.assistanting) الذي يملك توقيع النظام
old_dispatch = '    fun dispatchHardwareCommand(context: Context, cmd: String) {'
new_dispatch = """    private fun triggerBydAssistantCommand(context: Context, voiceCmd: String) {
        try {
            val i1 = Intent("com.byd.assistanting.ACTION_VOICE_COMMAND").apply {
                setPackage("com.byd.assistanting")
                putExtra("command", voiceCmd)
                putExtra("text", voiceCmd)
            }
            context.sendBroadcast(i1)
            val i2 = Intent("com.byd.action.VOICE_CONTROL").apply {
                setPackage("com.byd.assistanting")
                putExtra("cmd", voiceCmd)
            }
            context.sendBroadcast(i2)
        } catch (e: Exception) {}
    }

    fun dispatchHardwareCommand(context: Context, cmd: String) {
        triggerBydAssistantCommand(context, cmd)"""

assert old_dispatch in bs, "old_dispatch not found"
bs = bs.replace(old_dispatch, new_dispatch)
open(bf, "w").write(bs)

# 2. تحديث MainActivity.kt لتحويل الجير إلى D تلقائياً بمجرد تحرك السيارة (currentSpeed > 1) أو الضغط على D
mf = "app/src/main/java/com/byd/launcher/MainActivity.kt"
ms = open(mf).read()

old_loc_spd = "currentSpeed = (loc.speed * 3.6).toInt()"
new_loc_spd = """currentSpeed = (loc.speed * 3.6).toInt()
        if (currentSpeed > 1 && currentGear != "D" && currentGear != "R") {
            applyGearChange("D")
        }"""
assert old_loc_spd in ms, "old_loc_spd not found"
ms = ms.replace(old_loc_spd, new_loc_spd)

open(mf, "w").write(ms)
print("🚀 تم تحديث قراءة الجير D وربط أزرار التكييف والنوافذ والسقف بمساعد BYD الرسمي (v93) بنجاح!")
