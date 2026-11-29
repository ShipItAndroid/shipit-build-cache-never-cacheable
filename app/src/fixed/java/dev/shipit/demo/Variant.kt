package dev.shipit.demo

object Variant {
    const val LABEL = "fixed"
    const val TASK_CLASS = "CacheableBuildInfoTask"
    const val VERDICT_BUTTON = "Why it hits the cache"
    const val VERDICT_TITLE = "Cacheable"

    val reasons = listOf(
        "@CacheableTask. Gradle stores the output and loads it " +
            "on the next clean build.",
        "@PathSensitive(RELATIVE) on notesDir. The key uses paths " +
            "inside the folder, so any checkout matches.",
        "No timestamp. The same notes give the same bytes, " +
            "so downstream tasks keep their cache hits.",
    )
}
