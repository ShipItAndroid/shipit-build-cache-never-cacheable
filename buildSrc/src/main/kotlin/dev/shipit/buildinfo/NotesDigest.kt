package dev.shipit.buildinfo

import java.io.File
import java.security.MessageDigest

/**
 * Hashes every file under [notesDir] by relative path and content,
 * in a stable order, so the same notes always give the same digest.
 */
internal fun digestNotes(notesDir: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val files = notesDir
        .walkTopDown()
        .filter { it.isFile }
        .sortedBy { it.relativeTo(notesDir).invariantSeparatorsPath }
    for (file in files) {
        val relativePath = file.relativeTo(notesDir).invariantSeparatorsPath
        digest.update(relativePath.toByteArray())
        digest.update(file.readBytes())
    }
    return digest
        .digest()
        .joinToString("") { "%02x".format(it) }
        .take(12)
}

internal fun countNotes(notesDir: File): Int {
    return notesDir
        .walkTopDown()
        .count { it.isFile }
}
