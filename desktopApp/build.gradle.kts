import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
}

kotlin { jvmToolchain(21) }

tasks.withType<Test>().configureEach {
    // Compose/Skiko owns native graphics state. Isolate test classes so offscreen
    // scenes cannot accumulate renderer state across the full acceptance suite.
    forkEvery = 1
    maxParallelForks = 1
}

val lwjglVersion = "3.4.1"
val hostOsName = System.getProperty("os.name").orEmpty().lowercase()
val hostOsArch = System.getProperty("os.arch").orEmpty().lowercase()
val lwjglNatives = when {
    hostOsName.contains("mac") && (hostOsArch.contains("aarch64") || hostOsArch.contains("arm")) -> "natives-macos-arm64"
    hostOsName.contains("mac") -> "natives-macos"
    hostOsName.contains("win") && hostOsArch.contains("aarch64") -> "natives-windows-arm64"
    hostOsName.contains("win") -> "natives-windows"
    hostOsArch.contains("aarch64") || hostOsArch.contains("arm64") -> "natives-linux-arm64"
    else -> "natives-linux"
}

dependencies {
    implementation(project(":gameRuntime"))
    implementation(project(":shared"))
    implementation(libs.kotlinx.serialization.json)
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(compose.components.resources)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("com.squareup.moshi:moshi:1.15.1")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    implementation("org.json:json:20240303")
    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.protobuf.javalite)
    implementation("com.googlecode.soundlibs:mp3spi:1.9.5.4")
    implementation("com.googlecode.soundlibs:jlayer:1.0.1.4")
    implementation("com.googlecode.soundlibs:tritonus-share:0.3.7.4")
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))
    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-sdl")
    runtimeOnly("org.lwjgl:lwjgl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-sdl::$lwjglNatives")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation(libs.junit)
    testImplementation(compose.desktop.uiTestJUnit4)
}

val desktopBuildInfoDirectory = layout.buildDirectory.dir("generated/sources/buildInfo/kotlin")
val generateDesktopBuildInfo = tasks.register("generateDesktopBuildInfo") {
    val releaseVersion = providers.gradleProperty("starborn.versionName")
    val releaseCode = providers.gradleProperty("starborn.versionCode")
    val revision = providers.exec {
        workingDir(rootProject.projectDir)
        commandLine("git", "describe", "--always", "--dirty")
    }.standardOutput.asText.map { it.trim() }
    inputs.property("releaseVersion", releaseVersion)
    inputs.property("releaseCode", releaseCode)
    inputs.property("revision", revision)
    outputs.dir(desktopBuildInfoDirectory)
    doLast {
        val file = desktopBuildInfoDirectory.get().file("com/example/starborn/desktop/DesktopBuildInfo.kt").asFile
        file.parentFile.mkdirs()
        file.writeText("""
            package com.example.starborn.desktop
            object DesktopBuildInfo {
                const val VERSION_NAME = "${releaseVersion.get()}"
                const val VERSION_CODE = ${releaseCode.get()}
                const val SOURCE_REVISION = "${revision.get()}"
                const val DISPLAY_LABEL = "Desktop ${releaseVersion.get()} · build ${releaseCode.get()} · ${revision.get()}"
            }
        """.trimIndent() + "\n")
    }
}
kotlin.sourceSets.getByName("main").kotlin.srcDir(desktopBuildInfoDirectory)
kotlin.sourceSets.getByName("test").kotlin.srcDir("../gameRuntime/src/uiTest/kotlin")
tasks.named("compileKotlin") { dependsOn(generateDesktopBuildInfo) }

compose.desktop {
    application {
        javaHome = providers.gradleProperty("starborn.packagingJavaHome").orNull ?: System.getenv("JAVA_HOME")
        jvmArgs += listOf("-Dstarborn.packagedAssets=true", "--enable-native-access=ALL-UNNAMED")
        if (System.getProperty("os.name").orEmpty().lowercase().contains("mac")) {
            jvmArgs += listOf("-Xdock:name=Hold the Stars")
        }
        if (providers.gradleProperty("starborn.novaPrototype").orNull == "true" || providers.gradleProperty("starborn.crewPrototype").orNull == "true") {
            jvmArgs += listOf("-Dstarborn.novaPrototype=true", "-Dstarborn.debug=true")
        }
        mainClass = "com.example.starborn.desktop.MainKt"

        nativeDistributions {
            modules(
                "java.desktop",
                "java.logging",
                "java.management",
                "java.naming",
                "java.prefs",
                "java.xml",
                "jdk.accessibility",
                "jdk.crypto.ec",
                "jdk.unsupported"
            )
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb
            )
            packageName = "Hold the Stars"
            packageVersion = providers.gradleProperty("starborn.versionName").get()
            description = "Hold the Stars - Sci-Fi Turn-Based RPG"
            vendor = "June Wire Games"
            macOS {
                bundleID = "com.junewiregames.starborn.desktop"
                dockName = "Hold the Stars"
                iconFile.set(project.file("src/main/resources/icon.icns"))
            }
            windows {
                menuGroup = "Hold the Stars"
                upgradeUuid = "a4c28bb0-7988-466d-8b01-f1190db981b2"
                iconFile.set(project.file("src/main/resources/icon.ico"))
            }
            linux {
                packageName = "hold-the-stars"
                iconFile.set(project.file("src/main/resources/icon.png"))
            }
        }
    }
}

// A complete asset tree is packaged; runtime access never depends on the checkout.
val stageGameAssets = tasks.register<Sync>("stageGameAssets") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(rootProject.file("app/src/main/assets")) { into("assets") }
    from(layout.projectDirectory.dir("src/main/gameAssets")) { into("assets") }
    from(rootProject.file("world_assets/src/main/assets")) { into("assets") }
    from(rootProject.file("app/src/main/res")) { into("assets") }
    into(layout.buildDirectory.dir("game-assets"))
}
val generateAssetManifest = tasks.register("generateAssetManifest") {
    dependsOn(stageGameAssets)
    val assetRoot = layout.buildDirectory.dir("game-assets/assets")
    val manifestFile = layout.buildDirectory.file("generated/game-asset-manifest/asset-manifest.txt")
    inputs.dir(assetRoot)
    outputs.file(manifestFile)
    doLast {
        val root = assetRoot.get().asFile
        val files = root.walkTopDown().filter { it.isFile && it.name != "asset-manifest.txt" }
            .map { it.relativeTo(root).invariantSeparatorsPath }.sorted().toList()
        val manifest = manifestFile.get().asFile
        manifest.parentFile.mkdirs()
        manifest.writeText(files.joinToString("\n"))
    }
}
val gameAssetsJar = tasks.register<Jar>("gameAssetsJar") {
    dependsOn(generateAssetManifest)
    archiveBaseName.set("starborn-assets")
    destinationDirectory.set(layout.buildDirectory.dir("game-asset-library"))
    from(layout.buildDirectory.dir("game-assets")) { exclude("assets/asset-manifest.txt") }
    from(layout.buildDirectory.file("generated/game-asset-manifest/asset-manifest.txt")) { into("assets") }
    isZip64 = true
}
dependencies { runtimeOnly(files(gameAssetsJar.flatMap { it.archiveFile })) }
tasks.named<Jar>("jar") { exclude("assets/**") }

val verifyGameAssetParity = tasks.register("verifyGameAssetParity") {
    group = "verification"
    description = "Checks every desktop asset against the original Android source bytes."
    dependsOn(gameAssetsJar)
    doLast {
        val originals = linkedMapOf<String, ByteArray>()
        listOf("app/src/main/assets", "world_assets/src/main/assets", "app/src/main/res").forEach { path ->
            val root = rootProject.file(path)
            root.walkTopDown().filter { it.isFile && it.name != ".DS_Store" }.forEach { file ->
                val name = file.relativeTo(root).invariantSeparatorsPath
                val bytes = file.readBytes()
                val existing = originals[name]
                check(existing == null || existing.contentEquals(bytes)) { "Conflicting Android asset: $name" }
                originals[name] = bytes
            }
        }
        val staged = layout.buildDirectory.dir("game-assets/assets").get().asFile
        ZipFile(gameAssetsJar.get().archiveFile.get().asFile).use { archive ->
            originals.forEach { (name, bytes) ->
                check(staged.resolve(name).readBytes().contentEquals(bytes)) { "Staged content drift: $name" }
                val entry = checkNotNull(archive.getEntry("assets/$name")) { "Missing packaged asset: $name" }
                check(archive.getInputStream(entry).use { it.readBytes() }.contentEquals(bytes)) { "Packaged content drift: $name" }
            }
        }
        logger.lifecycle("Verified ${originals.size} Android assets in desktop staging and asset archive.")
    }
}
tasks.named("check") { dependsOn(verifyGameAssetParity) }

tasks.register<Sync>("packagePortableWindows") {
    dependsOn("createDistributable", verifyGameAssetParity)
    from(layout.buildDirectory.dir("compose/binaries/main/app"))
    from(rootProject.file("docs/desktop/WINDOWS_BUILD.md")) { into("Hold the Stars") }
    into(layout.buildDirectory.dir("distributions/Hold-the-Stars-Windows-portable"))
}

tasks.register<JavaExec>("runStatusVfxReviewer") {
    group = "application"
    description = "Launches the standalone Status VFX Reviewer window for inspecting Enter/Idle/Tick/Exit animations."
    dependsOn(gameAssetsJar)
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.example.starborn.desktop.StatusVfxReviewerKt")
    jvmArgs("-Dstarborn.packagedAssets=true", "--enable-native-access=ALL-UNNAMED")
}
