import java.io.File

plugins {
    id("com.android.application") version "8.5.2"
    id("org.jetbrains.kotlin.android") version "1.9.24"
}

val flatSrcDir = layout.buildDirectory.dir("flat_src").get().asFile
val flatResDir = layout.buildDirectory.dir("flat_res").get().asFile
val flatAssetsDir = layout.buildDirectory.dir("flat_assets").get().asFile

fun writeFlatRes(relPath: String, content: String) {
    val target = File(flatResDir, relPath)
    target.parentFile.mkdirs()
    target.writeText(content, Charsets.UTF_8)
}

fun stageFlatSources() {
    val ktDest = File(flatSrcDir, "com/aurafm/radio/MainActivity.kt")
    ktDest.parentFile.mkdirs()
    val ktFile = file("MainActivity.kt")
    if (ktFile.exists()) {
        ktFile.copyTo(ktDest, overwrite = true)
    }

    flatAssetsDir.mkdirs()
    val htmlFile = file("index.html")
    if (htmlFile.exists()) {
        htmlFile.copyTo(File(flatAssetsDir, "index.html"), overwrite = true)
    }

    writeFlatRes("values/strings.xml", """<resources>
    <string name="app_name">AURA FM</string>
</resources>""")

    writeFlatRes("values/themes.xml", """<resources>
    <style name="Theme.AuraFM" parent="Theme.AppCompat.DayNight.NoActionBar">
        <item name="android:windowBackground">@android:color/black</item>
        <item name="android:statusBarColor">#08080a</item>
        <item name="android:navigationBarColor">#08080a</item>
    </style>
</resources>""")

    writeFlatRes("xml/file_paths.xml", """<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="shared_cards" path="shared_cards/" />
</paths>""")

    writeFlatRes("drawable/ic_notification.xml", """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM12,15c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3z"/>
</vector>""")

    writeFlatRes("drawable/ic_launcher_background.xml", """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#08080A"
        android:pathData="M0,0h108v108h-108z"/>
</vector>""")

    writeFlatRes("drawable/ic_launcher_foreground.xml", """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#F97316"
        android:pathData="M54,24A30,30 0 1,0 54,84A30,30 0 1,0 54,24ZM54,44A10,10 0 1,1 54,64A10,10 0 1,1 54,44Z"/>
    <path
        android:fillColor="#F4F4F5"
        android:pathData="M54,50A4,4 0 1,0 54,58A4,4 0 1,0 54,50Z"/>
</vector>""")

    writeFlatRes("mipmap-anydpi-v26/ic_launcher.xml", """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
</adaptive-icon>""")

    writeFlatRes("mipmap-anydpi-v26/ic_launcher_round.xml", """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
</adaptive-icon>""")
}

stageFlatSources()

android {
    namespace = "com.aurafm.radio"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.aurafm.radio"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile("AndroidManifest.xml")
            java.setSrcDirs(listOf(flatSrcDir))
            res.setSrcDirs(listOf(flatResDir))
            assets.setSrcDirs(listOf(flatAssetsDir))
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.1")
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.webkit:webkit:1.11.0")
}
