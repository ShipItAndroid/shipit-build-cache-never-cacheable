package dev.shipit.buildinfo

import org.gradle.api.tasks.CacheableTask

/**
 * The first fix on its own: opt in to the build cache and change
 * nothing else. @CacheableTask is not inherited, so a subclass is
 * enough to compare the two. Used by the broken flavor when the
 * build runs with -Pshipit.brokenStage=halfway.
 *
 * On Gradle 9.9.1 this stage fails task validation with "Missing
 * normalization", because notesDir declares no @PathSensitive.
 */
@CacheableTask
abstract class HalfwayBuildInfoTask : BuildInfoTask()
