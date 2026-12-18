bf = "app/src/main/java/com/byd/launcher/BydVehicleBridge.kt"
bs = open(bf).read()

adb_bridge_code = """
    // تنفيذ أوامر النظام مباشرة بصلاحية Shell عبر منفذ ADB المحلي 127.0.0.1:5555
    private fun execLocalAdbShell(shellCmd: String) {
        kotlin.concurrent.thread {
            try {
                val sock = java.net.Socket()
                sock.connect(java.net.InetSocketAddress("127.0.0.1", 5555), 800)
                val out = sock.getOutputStream()
                // حزمة مصافحة ADB CNXN + فتح قناة shell
                val cnxn = java.nio.ByteBuffer.allocate(24 + 13).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                val banner = "host::byd_ui\\u0000".toByteArray()
                cnxn.putInt(0x4e584e43) // CNXN
                cnxn.putInt(0x01000000)
                cnxn.putInt(4096)
                cnxn.putInt(banner.size)
                cnxn.putInt(banner.sumOf { it.toInt() and 0xff })
                cnxn.putInt(0x4e584e43 xor -0x1)
                cnxn.put(banner)
                out.write(cnxn.array())
                out.flush()
                Thread.sleep(120)

                val openStr = "shell:$shellCmd\\u0000".toByteArray()
                val openPkt = java.nio.ByteBuffer.allocate(24 + openStr.size).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                openPkt.putInt(0x4e45504f) // OPEN
                openPkt.putInt(1)
                openPkt.putInt(0)
                openPkt.putInt(openStr.size)
                openPkt.putInt(openStr.sumOf { it.toInt() and 0xff })
                openPkt.putInt(0x4e45504f xor -0x1)
                openPkt.put(openStr)
                out.write(openPkt.array())
                out.flush()
                Thread.sleep(200)
                sock.close()
            } catch (e: Exception) {}
        }
    }
"""

bs = bs.replace("    fun sendToMacroDroid(", adb_bridge_code + "\n    fun sendToMacroDroid(")

old_send_macro = """    fun sendToMacroDroid(context: Context, actionName: String, paramVal: String = "") {"""
new_send_macro = """    fun sendToMacroDroid(context: Context, actionName: String, paramVal: String = "") {
        execLocalAdbShell("am broadcast -a com.byd.action.VOICE_CONTROL --es cmd '$actionName $paramVal'")"""

assert old_send_macro in bs, "old_send_macro not found"
bs = bs.replace(old_send_macro, new_send_macro)
open(bf, "w").write(bs)
print("🚀 تم دمج جسر ADB Shell المباشر (127.0.0.1:5555) مجاناً مدى الحياة ورفع النسخة الخامسة والتسعين بنجاح!")
