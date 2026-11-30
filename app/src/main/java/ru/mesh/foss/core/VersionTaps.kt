package ru.mesh.foss.core

internal class VersionTaps {
    private var count = 0
    private var previous: Long? = null

    fun tap(uptimeMs: Long): Boolean {
        val last = previous
        count = if (last != null && uptimeMs >= last && uptimeMs - last <= 700) count + 1 else 1
        previous = uptimeMs
        if (count < 7) return false
        count = 0
        previous = null
        return true
    }
}
