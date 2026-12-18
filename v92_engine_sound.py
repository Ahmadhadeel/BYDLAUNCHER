f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

s = s.replace("import android.media.AudioManager",
              "import android.media.AudioManager\nimport android.media.AudioFormat\nimport android.media.AudioTrack\nimport kotlin.concurrent.thread")

s = s.replace("private var doorsLocked = true;",
              "private var doorsLocked = true; private var engineSoundOn = false; private var engineProfile = 0;")

# 1. إضافة زر (🏎️ صوت) في الشريط العلوي بجانب زر النهار/الليل
old_top_bar = "topBar.addView(clockText); topBar.addView(btLabel); topBar.addView(dayNightBtn); topBar.addView(sysIcons)"
new_top_bar = """val engineBtn = TextView(this).apply {
            text = "🏎️ صوت"; textSize = 11.5f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = glassBg("#551E3A5F", "#55FFFFFF", 14f); setPadding(10, 4, 10, 4)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener {
                engineSoundOn = !engineSoundOn
                background = glassBg(if (engineSoundOn) "#AAEF4444" else "#551E3A5F", if (engineSoundOn) "#FCA5A5" else "#55FFFFFF", 14f)
                speak(if (engineSoundOn) "تم تشغيل صوت المحرك الرياضي" else "تم إيقاف صوت المحرك")
            }
            setOnLongClickListener {
                val profiles = arrayOf("🔥 هدير محرك V8 أمريكي عميق", "⚡ صفير توربيني مستقبلي (EV Turbo)", "🏁 صوت سيارة فورمولا عالي التردد")
                AlertDialog.Builder(this@MainActivity).setTitle("🏎️ اختر صوت المحرك").setItems(profiles) { _, w ->
                    engineProfile = w; engineSoundOn = true
                    background = glassBg("#AAEF4444", "#FCA5A5", 14f)
                    speak("تم تفعيل ${profiles[w]}")
                }.show()
                true
            }
        }
        topBar.addView(clockText); topBar.addView(btLabel); topBar.addView(engineBtn); topBar.addView(dayNightBtn); topBar.addView(sysIcons)"""
assert old_top_bar in s, "old_top_bar not found"
s = s.replace(old_top_bar, new_top_bar)

# 2. إضافة محرك توليد الصوت الرياضي الحي المتفاعل مع السرعة
engine_loop_fn = """
    private fun startEngineSoundLoop() {
        thread {
            val sampleRate = 22050
            val bufSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize, AudioTrack.MODE_STREAM)
            val buffer = ShortArray(bufSize / 2)
            var phase = 0.0
            while (true) {
                if (engineSoundOn) {
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) track.play()
                    val freq = when (engineProfile) {
                        1 -> 135.0 + (currentSpeed * 3.1)
                        2 -> 180.0 + (currentSpeed * 4.4)
                        else -> 52.0 + (currentSpeed * 1.45)
                    }
                    for (i in buffer.indices) {
                        phase += (2.0 * Math.PI * freq) / sampleRate
                        val wave = Math.sin(phase) * 0.6 + Math.sin(phase * 2.0) * 0.3 + Math.sin(phase * 0.5) * 0.2
                        buffer[i] = (wave * 11500).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                } else {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
                    Thread.sleep(200)
                }
            }
        }
    }
"""

s = s.replace("    private fun startClock()", engine_loop_fn + "\n    private fun startClock()")
s = s.replace("startClock(); setupGPS()", "startClock(); setupGPS(); startEngineSoundLoop()")

open(f, "w").write(s)
print("🚀 تم إضافة زر تشغيل صوت هدير المحركات التفاعلي (V8 / EV Turbo / Formula) ورفع النسخة الثانية والتسعين بنجاح!")
