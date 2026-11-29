import com.android.build.api.variant.Variant
import dev.shipit.buildinfo.BuildInfoTask
import dev.shipit.buildinfo.CacheableBuildInfoTask
import dev.shipit.buildinfo.HalfwayBuildInfoTask

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.shipit.demo"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.shipit.buildcachenevercacheable"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    flavorDimensions += "state"
    productFlavors {
        create("broken") {
            dimension = "state"
            applicationIdSuffix = ".broken"
            resValue("string", "app_name", "Cache demo (broken)")
        }
        create("fixed") {
            dimension = "state"
            applicationIdSuffix = ".fixed"
            resValue("string", "app_name", "Cache demo (fixed)")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

val notes = layout.projectDirectory.dir("build-notes")
val brokenStage = providers
    .gradleProperty("shipit.brokenStage")
    .getOrElse("original")

fun <T : BuildInfoTask> Variant.addBrokenBuildInfo(
    task: TaskProvider<T>,
) {
    sources.assets?.addGeneratedSourceDirectory(
        task,
        BuildInfoTask::outputDir,
    )
}

fun Variant.registerBrokenBuildInfo(taskName: String) {
    if (brokenStage == "halfway") {
        val task = tasks.register<HalfwayBuildInfoTask>(taskName) {
            notesDir.set(notes)
        }
        addBrokenBuildInfo(task)
    } else {
        val task = tasks.register<BuildInfoTask>(taskName) {
            notesDir.set(notes)
        }
        addBrokenBuildInfo(task)
    }
}

fun Variant.registerFixedBuildInfo(taskName: String) {
    val task = tasks.register<CacheableBuildInfoTask>(taskName) {
        notesDir.set(notes)
        versionName.set("1.0")
    }
    sources.assets?.addGeneratedSourceDirectory(
        task,
        CacheableBuildInfoTask::outputDir,
    )
}

androidComponents {
    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar {
            it.uppercase()
        }
        val taskName = "generate${variantName}BuildInfo"
        if (variant.flavorName == "fixed") {
            variant.registerFixedBuildInfo(taskName)
        } else {
            variant.registerBrokenBuildInfo(taskName)
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.0")
}
