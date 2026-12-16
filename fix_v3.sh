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
        versionCode 3
        versionName "3.0"
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = '17' }
}
dependencies { implementation 'org.jetbrains.kotlin:kotlin-stdlib:1.9.10' }
INNER

git add . && git commit -m "Restore clean gradle files v3" && git push
