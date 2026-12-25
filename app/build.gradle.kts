import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val preparePersianFont by tasks.registering {
    val fontData = layout.projectDirectory.file("fontdata/Vazirmatn-Regular.ttf.b64")
    val fontAsset = layout.projectDirectory.file("src/main/assets/Vazirmatn-Regular.ttf")
    inputs.file(fontData)
    outputs.file(fontAsset)
    doLast {
        val encoded = fontData.asFile.readText().filterNot { it.isWhitespace() }
        val decoded = Base64.getDecoder().decode(encoded)
        fontAsset.asFile.parentFile.mkdirs()
        fontAsset.asFile.writeBytes(decoded)
    }
}

tasks.named("preBuild").configure {
    dependsOn(preparePersianFont)
}

android {
    namespace = "com.aliasan.phonepower"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aliasan.phonepower"
        minSdk = 14
        targetSdk = 35

        versionCode = 11
        versionName = "2.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file("release.jks")
            storePassword = System.getenv("RELEASE_STORE_PASSWORD")
            keyAlias = System.getenv("RELEASE_KEY_ALIAS")
            keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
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
