package com.muslimsalat.app.core

enum class Ringer { NORMAL, VIBRATE, SILENT }

data class DeviceState(val exactAlarms: Boolean, val ringer: Ringer, val doNotDisturb: Boolean, val inCall: Boolean)

enum class QuietReason { SILENT, VIBRATE, DO_NOT_DISTURB, CALL }

/** What to do when a prayer set to "Adhan" falls due. */
sealed interface AdhanAction {
    data object Play : AdhanAction

    /** No exact-alarm permission: the full adhan may not start by itself. A notification with a short takbir. */
    data object ShortTakbir : AdhanAction

    /** The phone's quiet modes are honoured; the notification says why and offers "Play now". */
    data class Quiet(val reason: QuietReason) : AdhanAction
}

object AlertDecision {
    fun adhan(state: DeviceState, breakThrough: Boolean): AdhanAction = when {
        state.inCall -> AdhanAction.Quiet(QuietReason.CALL)
        !state.exactAlarms -> AdhanAction.ShortTakbir
        breakThrough -> AdhanAction.Play
        state.doNotDisturb -> AdhanAction.Quiet(QuietReason.DO_NOT_DISTURB)
        state.ringer == Ringer.SILENT -> AdhanAction.Quiet(QuietReason.SILENT)
        state.ringer == Ringer.VIBRATE -> AdhanAction.Quiet(QuietReason.VIBRATE)
        else -> AdhanAction.Play
    }
}
