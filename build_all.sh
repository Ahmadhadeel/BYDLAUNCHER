mkdir -p app/src/main/java/com/byd/launcher .github/workflows

cat << 'INNER' > settings.gradle
rootProject.name = "BYDLauncher"
include ':app'
INNER

cat << 'INNER' > build.gradle
buildscript {
    repositories { google(); mavenCentral() }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.1.4'
        classpath 'org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.10'
    }
}
allprojects { repositories { google(); mavenCentral() } }
INNER

cat << 'INNER' > app/build.gradle
apply plugin: 'com.android.application'
apply plugin: 'kotlin-android'
android {
    namespace 'com.byd.launcher'
    compileSdk 34
    defaultConfig {
        applicationId "com.byd.launcher"
        minSdk 26
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = '17' }
}
dependencies { implementation 'org.jetbrains.kotlin:kotlin-stdlib:1.9.10' }
INNER

cat << 'INNER' > app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://android.com">
    <application android:label="BYD Pro Launcher" android:theme="@android:style/Theme.DeviceDefault.NoActionBar">
        <activity android:name=".MainActivity" android:exported="true" android:launchMode="singleTask">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.HOME" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
INNER

cat << 'INNER' > app/src/main/java/com/byd/launcher/MainActivity.kt
package com.byd.launcher

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "BYD PRO LAUNCHER\nالنسخة الأولى تعمل بنجاح!"
            textSize = 32f
            setTextColor(Color.CYAN)
            setBackgroundColor(Color.parseColor("#0D1117"))
            gravity = Gravity.CENTER
        }
        setContentView(tv)
    }
}
INNER

cat << 'INNER' > .github/workflows/build.yml
name: Build APK
on: [push]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: 'temurin', java-version: '17' }
      - uses: gradle/actions/setup-gradle@v3
        with: { gradle-version: '8.4' }
      - run: gradle assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: BYD-Launcher-APK
          path: app/build/outputs/apk/debug/app-debug.apk
INNER

git add .
git commit -m "Build first launcher APK"
git push
echo "🚀 تم رفع الكود وبدء تصدير ملف APK بنجاح!"
