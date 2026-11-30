package ru.mesh.foss.core

internal data class VersionTaps(val count: Int = 0) {
    val opened: Boolean get() = count >= 7

    fun next(): VersionTaps = if (opened) this else VersionTaps(count + 1)
}
