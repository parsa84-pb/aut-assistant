import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.okhttp)
    implementation(libs.apache.pdfbox)
    implementation(libs.org.json)
}

compose.desktop {
    application {
        mainClass = "ir.aut.foodnotifier.desktop.DesktopMainKt"
        jvmArgs("-Dfile.encoding=UTF-8")

        nativeDistributions {
            val includeMsi = findProperty("enableMsi")?.toString()?.toBoolean() == true ||
                System.getenv("CI")?.equals("true", ignoreCase = true) == true
            val formats = buildList {
                add(TargetFormat.Deb)
                add(TargetFormat.Dmg)
                if (includeMsi) {
                    add(TargetFormat.Msi)
                }
            }
            targetFormats(*formats.toTypedArray())
            packageName = "AUT-Assistant"
            packageVersion = "3.1.2"
            description = "AUT Assistant - Food, Sports and Courses Calendar"
            vendor = "Mahbodbe"

            windows {
                menuGroup = "AUT Assistant"
                upgradeUuid = "7a1d88a2-637b-4f7c-8e9b-5d7b2f8c1e01"
                perUserInstall = true
                shortcut = true
                menu = true
                dirChooser = false
                iconFile.set(project.file("src/main/resources/icons/app_icon.ico"))
            }
            linux {
                packageName = "aut-assistant"
                iconFile.set(project.file("src/main/resources/icons/app_icon.png"))
            }
            macOS {
                bundleID = "ir.aut.foodnotifier.desktop"
            }
        }
    }
}
