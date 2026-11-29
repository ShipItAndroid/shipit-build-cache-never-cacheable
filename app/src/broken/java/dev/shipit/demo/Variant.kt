package dev.shipit.demo

object Variant {
    const val LABEL = "broken"
    const val TASK_CLASS = "BuildInfoTask"
    const val VERDICT_BUTTON = "Why it misses the cache"
    const val VERDICT_TITLE = "Never cacheable"

    val reasons = listOf(
        "No @CacheableTask. Gradle never stores this output, " +
            "so every clean build runs the task again.",
        "notesDir has no @PathSensitive. Gradle treats that as " +
            "ABSOLUTE, so the key depends on the checkout path.",
        "built_at is a timestamp. Every run writes new bytes, " +
            "so tasks that read this file miss the cache too.",
    )
}
