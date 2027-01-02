import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.testing.Test
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.play.publisher)
}

android {
    namespace = "com.example.starborn"
    testBuildType = providers.gradleProperty("androidTestBuildType").getOrElse("debug")
    compileSdk = 36
    val keystoreProperties = Properties().apply {
        val propertiesFile = rootProject.file("keystore.properties")
        if (propertiesFile.exists()) {
            propertiesFile.inputStream().use(::load)
        }
    }

    defaultConfig {
        applicationId = "com.junewiregames.holdthestars"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("starborn.versionCode").get().toInt()
        versionName = providers.gradleProperty("starborn.versionName").get()

        // Scenario browser disabled for release/Play builds; enabled in debug builds.
        buildConfigField("boolean", "ENABLE_SCENARIO_MENU", "false")
        buildConfigField("boolean", "IS_PLAYTEST_BUILD", "false")
        // Beta feedback link enabled by default; pass -PenableFeedback=false for standard builds.
        buildConfigField("boolean", "ENABLE_FEEDBACK", "true")
        // Jan private beta automatically grants a backed-up Beta Founder full-game unlock;
        // pass -PgrantBetaFounderUnlock=false for Feb public beta & May standard launch.
        buildConfigField("boolean", "GRANT_BETA_FOUNDER_UNLOCK", "true")
        // Controls whether the in-app Purchase button is active (pass -PenableStorePurchase=false
        // if shipping a demo-only preview wave where only Promo Codes unlock Worlds 2-6).
        buildConfigField("boolean", "ENABLE_STORE_PURCHASE", "true")
        // Google Play Console one-time non-consumable product ID for Full Game Unlock.
        buildConfigField("String", "FULL_GAME_PRODUCT_ID", "\"full_game_unlock\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val configuredStoreFile = keystoreProperties.getProperty("storeFile")
            if (!configuredStoreFile.isNullOrBlank()) {
                storeFile = rootProject.file(configuredStoreFile)
            }
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "ENABLE_SCENARIO_MENU", "true")
        }
        create("playtest") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".playtest"
            versionNameSuffix = "-playtest"
            matchingFallbacks += listOf("debug")
            buildConfigField("boolean", "ENABLE_SCENARIO_MENU", "true")
            buildConfigField("boolean", "IS_PLAYTEST_BUILD", "true")
        }
        release {
            // Opt in only for tester releases uploaded to the internal track.
            buildConfigField("boolean", "ENABLE_SCENARIO_MENU",
                providers.gradleProperty("enablePlaytestScenarios").orNull?.toBooleanStrictOrNull()?.toString() ?: "false")
            // Retained for beta releases; pass -PenableFeedback=false for standard store builds.
            buildConfigField("boolean", "ENABLE_FEEDBACK",
                providers.gradleProperty("enableFeedback").orNull?.toBooleanStrictOrNull()?.toString() ?: "true")
            // Default true for Jan private beta; pass -PgrantBetaFounderUnlock=false for Feb open beta & May launch.
            buildConfigField("boolean", "GRANT_BETA_FOUNDER_UNLOCK",
                providers.gradleProperty("grantBetaFounderUnlock").orNull?.toBooleanStrictOrNull()?.toString() ?: "true")
            // Default true; pass -PenableStorePurchase=false to ship a demo-only preview without live purchase UI.
            buildConfigField("boolean", "ENABLE_STORE_PURCHASE",
                providers.gradleProperty("enableStorePurchase").orNull?.toBooleanStrictOrNull()?.toString() ?: "true")
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    androidResources {
        noCompress += listOf("mp3", "wav", "ogg")
    }
    sourceSets {
        getByName("androidTest").java.srcDir("../gameRuntime/src/uiTest/kotlin")
        val playtestGuideDir = layout.buildDirectory.dir("generated/playtestGuideAssets").get().asFile
        getByName("debug") {
            assets.srcDirs("src/debug/assets", "../world_assets/src/main/assets", playtestGuideDir)
        }
        getByName("playtest") {
            assets.srcDirs("src/debug/assets", "../world_assets/src/main/assets", playtestGuideDir)
        }
        getByName("release") {
            if (providers.gradleProperty("enablePlaytestScenarios").orNull?.toBooleanStrictOrNull() == true) {
                assets.srcDirs("src/debug/assets", playtestGuideDir)
            }
        }
    }
    assetPacks += listOf(":world_assets")
}

// Keep the offline reader on the same maintained sources as the PDF guides.
val syncPlaytestGuides = tasks.register<Sync>("syncPlaytestGuides") {
    from(rootProject.file("docs/playtest/walkthroughs")) {
        include("WORLD_1_COMPLETIONIST_WALKTHROUGH.md", "WORLD_2_COMPLETIONIST_WALKTHROUGH.md")
        into("playtest_guides")
    }
    into(layout.buildDirectory.dir("generated/playtestGuideAssets"))
}
tasks.named("preBuild").configure { dependsOn(syncPlaytestGuides) }

play {
    serviceAccountCredentials.set(rootProject.file("play-service-account.json"))
    track.set("internal")
}

dependencies {
    implementation(project(":gameRuntime"))
    implementation(project(":shared"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    testImplementation("androidx.test:core:1.5.0")
    testImplementation("org.robolectric:robolectric:4.11.1")
    testImplementation("io.mockk:mockk:1.13.11")
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    "playtestImplementation"(libs.androidx.compose.ui.test.manifest)
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("org.mockito:mockito-inline:5.2.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.2.1")
    testImplementation("org.json:json:20240303")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.squareup.moshi:moshi:1.15.1")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.protobuf.javalite)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.datasource)
    implementation(libs.play.billing.ktx)
    implementation(libs.play.app.update.ktx)
    implementation("androidx.constraintlayout:constraintlayout-compose:1.0.1")
}

tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    inputs.files(fileTree("src/main/assets") { include("*.json") })
    // Changed experiment parameters must execute fresh fights, not reuse a cached report.
    listOf("CREW_BALANCE_SEEDS", "CREW_BALANCE_TEMPO", "CREW_BALANCE_TARGETED",
        "CREW_BALANCE_COVER_POLICY", "CREW_BALANCE_REPORT").forEach { name ->
        inputs.property(name, providers.environmentVariable(name).orElse(""))
    }
    providers.environmentVariable("CREW_BALANCE_DOCK_FIXTURE").orNull?.let { fixture ->
        inputs.file(fixture).withPropertyName("crewBalanceDockFixture")
    }
    val isolatedHome = layout.buildDirectory.dir("test-home")
    val isolatedTmp = layout.buildDirectory.dir("test-tmp")
    systemProperty("user.home", isolatedHome.get().asFile.absolutePath)
    systemProperty("java.io.tmpdir", isolatedTmp.get().asFile.absolutePath)
    jvmArgs("-Djava.io.tmpdir=${isolatedTmp.get().asFile.absolutePath}")
    environment("TMP", isolatedTmp.get().asFile.absolutePath)
    environment("TEMP", isolatedTmp.get().asFile.absolutePath)
    doFirst {
        isolatedHome.get().asFile.mkdirs()
        isolatedTmp.get().asFile.mkdirs()
    }
}

val isWindowsHost = System.getProperty("os.name").lowercase().contains("windows")
val powerShellExecutable = providers.gradleProperty("starbornPowerShell").orNull
    ?: if (isWindowsHost) "powershell" else "pwsh"
val powerShellBaseArgs = if (isWindowsHost) {
    listOf("-NoProfile", "-ExecutionPolicy", "Bypass", "-File")
} else {
    listOf("-NoProfile", "-File")
}
val pythonExecutable = if (isWindowsHost) "python" else "python3"

fun registerPowerShellValidationTask(
    name: String,
    descriptionText: String,
    scriptPath: String,
    vararg scriptArgs: String
) = tasks.register<Exec>(name) {
    description = descriptionText
    group = "verification"
    workingDir = rootProject.projectDir
    commandLine(
        listOf(powerShellExecutable) + powerShellBaseArgs + listOf(scriptPath) + scriptArgs.toList()
    )
}

val validateWorld1Content = registerPowerShellValidationTask(
    "validateWorld1Content",
    "Validates World 1 rooms, references, art, and audio coverage.",
    "scripts/validate_world1_content.ps1",
    "-StrictArt",
    "-StrictAudio",
    "-StrictInlineActions"
)

val validateRoomPresence = registerPowerShellValidationTask(
    "validateRoomPresence",
    "Validates room NPC presence rules and duplicate availability.",
    "scripts/validate_room_presence.ps1",
    "-StrictDuplicates"
)

val validateAudioReferences = registerPowerShellValidationTask(
    "validateAudioReferences",
    "Validates referenced audio cues against the audio catalog.",
    "scripts/validate_audio_references.ps1",
    "-StrictCatalog"
)

val validateProgressionReferences = registerPowerShellValidationTask(
    "validateProgressionReferences",
    "Validates World 1 progression, milestone, and dialogue references.",
    "scripts/validate_progression_references.ps1",
    "-StrictMilestones"
)

val validateWorld1Balance = registerPowerShellValidationTask(
    "validateWorld1Balance",
    "Validates World 1 encounter/reward balance guardrails.",
    "scripts/validate_world1_balance.ps1",
    "-Strict"
)

val validateEnemyMovement = registerPowerShellValidationTask(
    "validateEnemyMovement",
    "Validates enemy movement zones, routes, parties, and safety boundaries.",
    "scripts/validate_enemy_movement.ps1"
)

val validateDialogueEmotes = tasks.register<Exec>("validateDialogueEmotes") {
    description = "Validates used dialogue/cinematic/shop emote references and minimum emote coverage."
    group = "verification"
    workingDir = rootProject.projectDir
    commandLine(
        pythonExecutable,
        "scripts/validate_dialogue_emotes.py",
        "--fail-on-missing",
        "--min-uses",
        "12"
    )
}

val validateEnemySpriteBounds = registerPowerShellValidationTask(
    "validateEnemySpriteBounds",
    "Validates that combat enemy sprites share a consistent ground baseline.",
    "scripts/validate_enemy_sprite_bounds.ps1"
)

val validateNarrativeProse = registerPowerShellValidationTask(
    "validateNarrativeProse",
    "Validates grounded World 1 prose, canonical guide status, and player-facing encoding.",
    "scripts/validate_narrative_prose.ps1",
    "-Strict"
)

// -Strict: prose edits that orphan a flow selector now fail the gate instead of
// surfacing on device. The last holdouts (the "Dark Room" debug fixture, a World 1
// rest message, and three World 2 facility lines) are resolved.
val validateMaestroSelectors = registerPowerShellValidationTask(
    "validateMaestroSelectors",
    "Validates that Maestro flow selectors quoting authored prose still match the assets.",
    "scripts/validate_maestro_selectors.ps1",
    "-Strict"
)

val validateWorld1Assets = tasks.register("validateWorld1Assets") {
    description = "Runs all World 1 content, audio, progression, balance, and dialogue emote validators."
    group = "verification"
    dependsOn(
        validateWorld1Content,
        validateRoomPresence,
        validateAudioReferences,
        validateProgressionReferences,
        validateWorld1Balance,
        validateEnemyMovement,
        validateDialogueEmotes,
        validateEnemySpriteBounds,
        validateNarrativeProse,
        validateMaestroSelectors
    )
}

afterEvaluate {
    tasks.register<Test>("runAssetIntegrity") {
        val testDebugUnitTest = tasks.named<Test>("test${android.testBuildType.replaceFirstChar { it.uppercase() }}UnitTest")
        description = "Runs DataIntegrityTest to validate events, cinematics, and tutorial assets."
        group = "verification"
        dependsOn(validateWorld1Assets)
        testClassesDirs = testDebugUnitTest.get().testClassesDirs
        classpath = testDebugUnitTest.get().classpath
        include("**/DataIntegrityTest.class")
        shouldRunAfter(testDebugUnitTest)
    }
}
