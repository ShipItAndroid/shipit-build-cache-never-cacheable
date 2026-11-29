package dev.shipit.buildinfo

import java.time.Instant
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/**
 * The task as it ships in the broken flavor. It has three problems:
 * no @CacheableTask, no @PathSensitive on its input directory, and a
 * timestamp in its output.
 */
abstract class BuildInfoTask : DefaultTask() {

    @get:InputDirectory
    abstract val notesDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val notes = notesDir.get().asFile
        val lines = listOf(
            "notes_count=${countNotes(notes)}",
            "notes_sha=${digestNotes(notes)}",
            "built_at=${Instant.now()}",
        )
        val outputFile = outputDir
            .file("build_info.properties")
            .get()
            .asFile
        outputFile.writeText(lines.joinToString("\n"))
    }
}
