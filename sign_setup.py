f = "app/build.gradle"
s = open(f).read()
sign_cfg = """    signingConfigs {
        release {
            storeFile file("byd_key.jks")
            storePassword "byd123456"
            keyAlias "bydkey"
            keyPassword "byd123456"
        }
    }
    buildTypes {
        debug { signingConfig signingConfigs.release }
        release { signingConfig signingConfigs.release }
    }
"""
s = s.replace("compileOptions {", sign_cfg + "    compileOptions {")
open(f, "w").write(s)
print("✅ تم تفعيل التوقيع الرقمي الدائم بنجاح!")
