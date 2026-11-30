package ru.mesh.foss.core

internal enum class QrAction { WAIT, SHOW, CONFIRM, COMPLETE, REFRESH, NO_REPLY, UNSUPPORTED }

/** State of one QR login dialog. Null command means that polling received no response. */
internal class QrPollState {
    private var lastCommand = ""
    private var lastLink = ""
    private var lastRefresh: Long? = null
    private var failures = 0
    private var unexpected = 0

    fun observe(command: String?, link: String, now: Long): QrAction {
        if (command == null) {
            failures++
            return if (failures >= 15 && lastLink.isBlank()) QrAction.NO_REPLY else QrAction.WAIT
        }
        failures = 0
        val changed = lastCommand != command
        if (command.isNotBlank()) lastCommand = command
        val action = when (command) {
            "showQRCode" -> if (link.isNotBlank() && lastLink != link) {
                lastLink = link
                QrAction.SHOW
            } else QrAction.WAIT
            "askForConfirm" -> if (changed) QrAction.CONFIRM else QrAction.WAIT
            "needComplete" -> QrAction.COMPLETE
            "needRefresh" -> {
                val last = lastRefresh
                if (last == null || now - last >= 3000) {
                    lastRefresh = now
                    QrAction.REFRESH
                } else QrAction.WAIT
            }
            else -> {
                unexpected++
                return if (unexpected >= 5 && lastLink.isBlank()) QrAction.UNSUPPORTED else QrAction.WAIT
            }
        }
        unexpected = 0
        return action
    }
}
