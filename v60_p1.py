f = "app/src/main/java/com/byd/launcher/MainActivity.kt"
s = open(f).read()

# 1. تعديل التوقيع إلى 2024 BYD SONG PLUS
s = s.replace("2024 BYD SEAL U • CLOUD ENCRYPTED", "2024 BYD SONG PLUS • CLOUD ENCRYPTED")
s = s.replace("BYD Seal U", "BYD Song Plus")

# 2. تحديث رسالة الترحيب بدعاء الركوب
old_welcome = 'tts?.speak("أهلاً بك يا مهندس أحمد، أتمنى لك قيادة آمنة", TextToSpeech.QUEUE_FLUSH, null, null)'
new_welcome = 'tts?.speak("بسم الله، سبحان الذي سخّر لنا هذا وما كنا له مقرنين، وإنا إلى ربنا لمنقلبون. أهلاً بك يا مهندس أحمد، أتمنى لك قيادة آمنة", TextToSpeech.QUEUE_FLUSH, null, null)'
s = s.replace(old_welcome, new_welcome)

# 3. إضافة متغيرات صوت المحرك التفاعلي وأوقات الصلاة
s = s.replace("import android.media.AudioManager", "import android.media.AudioManager\nimport android.media.AudioFormat\nimport android.media.AudioTrack")
s = s.replace("private var xrayOn = false;", "private var xrayOn = false; private var engineSoundOn = false; private var prayerTimingsStr = \"جاري جلب مواقيت الصلاة في إربد...\"; private var valetModeOn = false;")

# 4. إضافة مولّد صوت المحرك التفاعلي (يعمل في خيط مستقل ويتغير تردده مع السرعة)
engine_sound_fn = """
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
                    val freq = 55.0 + (currentSpeed * 1.45) // هدير عميق يتصاعد مع السرعة
                    for (i in buffer.indices) {
                        phase += (2.0 * Math.PI * freq) / sampleRate
                        val wave = Math.sin(phase) * 0.6 + Math.sin(phase * 2.0) * 0.3 + Math.sin(phase * 0.5) * 0.2
                        buffer[i] = (wave * 11000).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                } else {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
                    Thread.sleep(250)
                }
            }
        }
    }
"""
s = s.replace("    private fun sync3D()", engine_sound_fn + "\n    private fun sync3D()")
s = s.replace("startClock(); setupGPS(); startCloudSync()", "startClock(); setupGPS(); startCloudSync(); startEngineSoundLoop()")

open(f, "w").write(s)
print("✅ المرحلة الأولى (توقيع Song Plus + دعاء الركوب + صوت المحرك التفاعلي) جاهزة!")
