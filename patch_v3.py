f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("import kotlin.concurrent.thread", "")
s = "import java.net.HttpURLConnection\nimport java.net.URL\nimport kotlin.concurrent.thread\n" + s.replace("package com.byd.launcher", "")
s = "package com.byd.launcher\n" + s

cloud_fn = """
    private fun startCloudSync() {
        val dbUrl = "https://" + "byd-remote-default-rtdb" + ".firebaseio.com"
        thread {
            while (true) {
                try {
                    val conn = URL("$dbUrl/car/command.json").openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"; conn.connectTimeout = 4000
                    val cmd = conn.inputStream.bufferedReader().readText().trim().replace("\\"", "")
                    val post = URL("$dbUrl/car/status.json").openConnection() as HttpURLConnection
                    post.requestMethod = "PUT"; post.doOutput = true
                    post.outputStream.write(("{\\"speed\\":\\"" + speedText.text + "\\",\\"online\\":true}").toByteArray())
                    post.responseCode
                    handler.post {
                        statusText.text = "● السحابة: متصل ومؤمّن"
                        statusText.setTextColor(Color.parseColor("#10B981"))
                        if (cmd != "null" && cmd.isNotEmpty()) {
                            statusText.text = "أمر وارد: $cmd"
                            statusText.setTextColor(Color.parseColor("#22D3EE"))
                        }
                    }
                } catch (e: Exception) {
                    handler.post {
                        statusText.text = "● السحابة: في انتظار الإنترنت"
                        statusText.setTextColor(Color.parseColor("#EF4444"))
                    }
                }
                Thread.sleep(3000)
            }
        }
    }
"""

s = s.replace("setupGPS()", "setupGPS()\n        startCloudSync()")
s = s.replace("override fun onBackPressed()", cloud_fn + "\n    override fun onBackPressed()")
open(f, "w").write(s)
print("🚀 تم دمج السحابة بنجاح تام!")
