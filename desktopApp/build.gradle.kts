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
    implementation(libs.apache.pdfbox)
    implementation(libs.org.json)
}

compose.desktop {
    application {
        mainClass = "ir.aut.foodnotifier.desktop.DesktopMainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Dmg)
            packageName = "AUT-Assistant"
            packageVersion = "2.5.0"
            description = "دستیار امیرکبیر - تقویم غذا، استخر و باشگاه و ددلاین‌های کورسز"
            vendor = "Mahbodbe"

            windows {
                menuGroup = "AUT Assistant"
                upgradeUuid = "7a1d88a2-637b-4f7c-8e9b-5d7b2f8c1e01"
                perUserInstall = true
            }
            linux {
                packageName = "aut-assistant"
            }
            macOS {
                bundleID = "ir.aut.foodnotifier.desktop"
            }
        }
    }
}
