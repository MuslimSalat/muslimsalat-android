package com.muslimsalat.app.alarm

import android.content.Intent
import com.muslimsalat.app.core.AlarmEvent
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.core.Prayer
import java.time.Instant
import java.time.LocalDate

private const val AT = "ms.at"
private const val KIND = "ms.kind"
private const val PRAYER = "ms.prayer"
private const val DATE = "ms.date"
private const val MODE = "ms.mode"
private const val IFTAR = "ms.iftar"
private const val JUMUAH = "ms.jumuah"
private const val MINUTES = "ms.minutes"

fun Intent.putEvent(event: AlarmEvent): Intent = apply {
    putExtra(AT, event.at.toEpochMilli())
    putExtra(KIND, event.kind.name)
    putExtra(PRAYER, event.prayer.name)
    putExtra(DATE, event.date.toString())
    putExtra(MODE, event.mode.name)
    putExtra(IFTAR, event.iftar)
    putExtra(JUMUAH, event.jumuah)
    putExtra(MINUTES, event.minutesBefore)
}

fun Intent.event(): AlarmEvent? {
    if (!hasExtra(AT)) return null
    return runCatching {
        AlarmEvent(
            at = Instant.ofEpochMilli(getLongExtra(AT, 0)),
            kind = EventKind.valueOf(getStringExtra(KIND)!!),
            prayer = Prayer.valueOf(getStringExtra(PRAYER)!!),
            date = LocalDate.parse(getStringExtra(DATE)!!),
            mode = AlertMode.valueOf(getStringExtra(MODE)!!),
            iftar = getBooleanExtra(IFTAR, false),
            jumuah = getBooleanExtra(JUMUAH, false),
            minutesBefore = getIntExtra(MINUTES, 0),
        )
    }.getOrNull()
}
