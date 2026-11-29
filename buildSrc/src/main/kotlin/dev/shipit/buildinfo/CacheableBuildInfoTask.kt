package dev.shipit.buildinfo

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * The fixed task: cacheable, relocatable, and repeatable. The same
 * notes give the same bytes on any machine and in any checkout.
 */
@CacheableTask
abstract class CacheableBuildInfoTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val notesDir: DirectoryProperty

    @get:Input
    abstract val versionName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val notes = notesDir.get().asFile
        val lines = listOf(
            "notes_count=${countNotes(notes)}",
            "notes_sha=${digestNotes(notes)}",
            "version=${versionName.get()}",
        )
        val outputFile = outputDir
            .file("build_info.properties")
            .get()
            .asFile
        outputFile.writeText(lines.joinToString("\n"))
    }
}
