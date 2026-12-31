import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id(
        libs.plugins.kotlin.jvm
            .get()
            .pluginId,
    )
    id(
        libs.plugins.kotlin.compose
            .get()
            .pluginId,
    )
    id(
        libs.plugins.compose.multiplatform
            .get()
            .pluginId,
    )
}

dependencies {
    // Direct in-process Suwayomi core (NO HTTP server / NO GraphQL started)
    implementation(projects.server) {
        // Exclude server-only dependencies never invoked in Serverless Desktop mode
        exclude(group = "org.postgresql")
        exclude(group = "com.expediagroup")
        exclude(group = "com.graphql-java")
        exclude(group = "gg.jte")
        exclude(group = "org.eclipse.jetty")
        exclude(group = "org.eclipse.jetty.websocket")
    }
    implementation(projects.server.serverConfig)
    implementation(projects.androidCompat)
    implementation(projects.androidCompat.config)

    // Compose Desktop UI (no 36 MB material-icons-extended jar!)
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")

    // Coroutines, Exposed DB, OkHttp, JCEF
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.swing)
    implementation(libs.bundles.exposed)
    implementation(libs.okhttp.core)
    implementation(libs.jcef)
    implementation(libs.koin.core)
    implementation(libs.injekt)
    implementation(libs.kotlinlogging)
}

compose.desktop {
    application {
        mainClass = "suwayomi.desktop.MainKt"

        jvmArgs += listOf(
            "-Xmx2G",
            "-Dsuwayomi.tachidesk.config.server.systemTrayEnabled=false",
            "-Dsuwayomi.tachidesk.config.server.initialOpenInBrowserEnabled=false",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "SuwayomiDesktop"
            packageVersion = "1.0.0"
            description = "Suwayomi Native Desktop Manga Reader (Serverless)"

            // Minimal JRE modules instead of full JDK (saves ~85 MB!)
            includeAllModules = false
            modules(
                "java.base",
                "java.compiler",
                "java.desktop",
                "java.instrument",
                "java.logging",
                "java.management",
                "java.naming",
                "java.net.http",
                "java.prefs",
                "java.scripting",
                "java.security.jgss",
                "java.sql",
                "java.xml",
                "jdk.crypto.ec",
                "jdk.unsupported",
                "jdk.zipfs",
            )

            windows {
                menuGroup = "Suwayomi Desktop"
                upgradeUuid = "b8f4d9c2-7e31-4a5b-9f12-3d6e8a4c2f91"
                iconFile.set(project.file("src/main/resources/app-icon.ico"))
            }
        }
    }
}
