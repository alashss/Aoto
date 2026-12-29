import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// Aoto untuk Windows (laptop). Build terpisah dari app Android supaya build APK tidak terganggu.
plugins {
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("org.jetbrains.compose") version "1.7.1"
}

// Versi mengikuti app Android: nilai diambil dari ../app/build.gradle.kts supaya selalu sama.
val androidGradle = file("../app/build.gradle.kts").readText()
val appVersion = Regex("""versionName\s*=\s*"([^"]+)"""").find(androidGradle)?.groupValues?.get(1) ?: "1.0.0"

// Alamat server dibaca dari variabel lingkungan (Secret GitHub CLOUD_URL / CLOUD_KEY), sama seperti build Android.
val genConfig by tasks.registering {
    val outDir = layout.buildDirectory.dir("generated/config")
    val url = System.getenv("CLOUD_URL").orEmpty()
    val key = System.getenv("CLOUD_KEY").orEmpty()
    inputs.property("url", url)
    inputs.property("key", key)
    outputs.dir(outDir)
    doLast {
        fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
        val f = outDir.get().asFile.resolve("com/jimz/jimztune/desktop/AppConfig.kt")
        f.parentFile.mkdirs()
        f.writeText("package com.jimz.jimztune.desktop\n\nobject AppConfig {\n    const val CLOUD_URL = ${q(url)}\n    const val CLOUD_KEY = ${q(key)}\n}\n")
    }
}
kotlin.sourceSets.named("main") { kotlin.srcDir(layout.buildDirectory.dir("generated/config")) }
tasks.matching { it.name.startsWith("compileKotlin") }.configureEach { dependsOn(genConfig) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.github.teamnewpipe:newpipeextractor:v0.26.5")
    implementation("org.json:json:20240303")
    // Pemutar audio: JavaFX Media (AAC/M4A dari YouTube bisa diputar langsung)
    implementation("org.openjfx:javafx-base:21.0.5:win")
    implementation("org.openjfx:javafx-graphics:21.0.5:win")
    implementation("org.openjfx:javafx-media:21.0.5:win")
}

kotlin { jvmToolchain(17) }

compose.desktop {
    application {
        mainClass = "com.jimz.jimztune.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi)
            packageName = "Aoto"
            packageVersion = appVersion.substringBefore('-').split('.').take(3).joinToString(".").let { v ->
                // MSI hanya menerima MAJOR.MINOR.BUILD dan MAJOR minimal 1
                val p = v.split('.').map { it.toIntOrNull() ?: 0 }.toMutableList()
                while (p.size < 3) p.add(0)
                if (p[0] < 1) p[0] = 1
                p.joinToString(".")
            }
            modules("java.base", "java.desktop", "java.logging", "java.management", "java.naming", "java.net.http", "java.prefs", "java.sql", "java.xml", "jdk.unsupported", "jdk.crypto.ec", "jdk.localedata")
            description = "Aoto - pemutar musik"
            vendor = "Aoto"
            windows {
                iconFile.set(project.file("aoto.ico"))
                menuGroup = "Aoto"
                shortcut = true
                dirChooser = true
                upgradeUuid = "5d1b3a2e-8c4f-4e7a-9b61-3f2a7c0d9e11"
            }
        }
    }
}
