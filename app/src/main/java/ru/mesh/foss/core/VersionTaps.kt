package ru.mesh.foss.core

internal data class VersionTaps(val count: Int = 0) {
    fun next(): VersionTaps = VersionTaps((count + 1) % 7)
}
