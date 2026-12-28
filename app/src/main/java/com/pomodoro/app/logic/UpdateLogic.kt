package com.pomodoro.app.logic

object UpdateLogic {

    /**
     * Parses semantic version strings like "v2.1.0", "2.0.5-debug", or "v3.0" into integer parts.
     */
    fun parseVersionParts(rawVersion: String): List<Int> {
        val cleaned = rawVersion
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')

        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.').map { segment ->
            segment.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    /**
     * Returns true if [remoteTag] represents a strictly newer version than [currentVersion].
     */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty()) return false

        val maxSize = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxSize) {
            val remote = remoteParts.getOrElse(i) { 0 }
            val current = currentParts.getOrElse(i) { 0 }
            if (remote != current) {
                return remote > current
            }
        }
        return false
    }
}
