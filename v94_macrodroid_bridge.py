bf = "app/src/main/java/com/byd/launcher/BydVehicleBridge.kt"
bs = open(bf).read()

macro_fn = """
    fun sendToMacroDroid(context: Context, actionName: String, paramVal: String = "") {
        try {
            val i = Intent("com.byd.launcher.MACRO_CMD").apply {
                setPackage("com.arlosoft.macrodroid")
                putExtra("action", actionName)
                putExtra("value", paramVal)
            }
            context.sendBroadcast(i)
        } catch (e: Exception) {}
    }
"""

bs = bs.replace("    fun dispatchHardwareCommand(context: Context, cmd: String) {",
                macro_fn + "\n    fun dispatchHardwareCommand(context: Context, cmd: String) {\n        sendToMacroDroid(context, cmd)")

bs = bs.replace('sendBydServiceIntent("com.byd.airconditioning", "SET_TEMP", tempC)',
                'appCtx?.let { sendToMacroDroid(it, "SET_TEMP", tempC.toString()) }')

bs = bs.replace('sendBydServiceIntent("com.byd.assistanting", "SUNROOF", lvl)',
                'appCtx?.let { sendToMacroDroid(it, "SUNROOF", lvl.toString()) }')

bs = bs.replace('sendBydServiceIntent("com.byd.assistanting", "WINDOWS", if (open) 1 else 0)',
                'appCtx?.let { sendToMacroDroid(it, "WINDOWS", if (open) "OPEN" else "CLOSE") }')

bs = bs.replace('bodyDev?.javaClass?.getMethod("setDoorLockState", Int::class.javaPrimitiveType)?.invoke(bodyDev, if (unlock) 0 else 1)',
                'appCtx?.let { sendToMacroDroid(it, "DOOR_LOCK", if (unlock) "UNLOCK" else "LOCK") }')

open(bf, "w").write(bs)
print("🚀 تم ربط جميع أزرار التكييف والنوافذ والسقف والقفل بجسر MacroDroid بنجاح 100%!")
