m_file = "app/src/main/AndroidManifest.xml"
ms = open(m_file).read()

byd_perms = """    <uses-permission android:name="android.permission.BYDAUTO_AC_COMMON" />
    <uses-permission android:name="android.permission.BYDAUTO_AC_GET" />
    <uses-permission android:name="android.permission.BYDAUTO_AC_SET" />
    <uses-permission android:name="android.permission.BYDAUTO_BODYWORK_COMMON" />
    <uses-permission android:name="android.permission.BYDAUTO_BODYWORK_GET" />
    <uses-permission android:name="android.permission.BYDAUTO_BODYWORK_SET" />
    <uses-permission android:name="android.permission.BYDAUTO_ENERGY_COMMON" />
    <uses-permission android:name="android.permission.BYDAUTO_ENERGY_GET" />
    <uses-permission android:name="android.permission.BYDAUTO_TYRE_COMMON" />
    <uses-permission android:name="android.permission.BYDAUTO_TYRE_GET" />
    <uses-permission android:name="android.permission.BYDAUTO_ADAS_COMMON" />
    <uses-permission android:name="android.permission.BYDAUTO_ADAS_SET" />
    <uses-permission android:name="android.permission.BYDAUTO_INSTRUMENT_COMMON" />
    <uses-permission android:name="android.permission.BYDAUTO_INSTRUMENT_GET" />"""

if "BYDAUTO_AC_COMMON" not in ms:
    ms = ms.replace("<uses-permission android:name=\"android.permission.INTERNET\" />",
                    "<uses-permission android:name=\"android.permission.INTERNET\" />\n" + byd_perms)
    open(m_file, "w").write(ms)
print("✅ المرحلة الأولى (صلاحيات BYDAuto SDK في AndroidManifest.xml) جاهزة!")
