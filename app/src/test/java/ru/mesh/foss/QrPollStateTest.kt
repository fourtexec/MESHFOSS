package ru.mesh.foss

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.mesh.foss.core.QrAction.*
import ru.mesh.foss.core.QrPollState

class QrPollStateTest {
    @Test fun replacementCodeIsShownOnceAndConfirmationIsDistinctFromCompletion() {
        val state = QrPollState()
        assertEquals(WAIT, state.observe("showQRCode", "", 0))
        assertEquals(SHOW, state.observe("showQRCode", "code-one", 1000))
        assertEquals(WAIT, state.observe("showQRCode", "code-one", 2000))
        assertEquals(REFRESH, state.observe("needRefresh", "", 3000))
        assertEquals(WAIT, state.observe("needRefresh", "", 5999))
        assertEquals(REFRESH, state.observe("needRefresh", "", 6000))
        assertEquals(SHOW, state.observe("showQRCode", "code-two", 7000))
        assertEquals(CONFIRM, state.observe("askForConfirm", "", 8000))
        assertEquals(WAIT, state.observe("askForConfirm", "", 9000))
        assertEquals(COMPLETE, state.observe("needComplete", "", 10000))
    }

    @Test fun missingResponsesAndUnknownCommandsHaveIndependentRecoveryLimits() {
        val state = QrPollState()
        repeat(14) { assertEquals(WAIT, state.observe(null, "", 0)) }
        assertEquals(NO_REPLY, state.observe(null, "", 0))
        repeat(4) { assertEquals(WAIT, state.observe("unknown", "", 0)) }
        assertEquals(UNSUPPORTED, state.observe("unknown", "", 0))
        assertEquals(WAIT, state.observe("showQRCode", "", 0))
        assertEquals(WAIT, state.observe("unknown", "", 0))
        assertEquals(WAIT, state.observe(null, "", 0))
        assertEquals(SHOW, state.observe("showQRCode", "code", 0))
        repeat(16) { assertEquals(WAIT, state.observe(null, "", 0)) }
        assertEquals(SHOW, QrPollState().observe("showQRCode", "code", 0))
    }
}
