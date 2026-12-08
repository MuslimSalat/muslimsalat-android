package com.muslimsalat.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList

enum class Route {
    TODAY, QIBLA, SETTINGS,
    MONTH, LOCATION, METHOD, ASR, ALERTS, HEALTH, RAMADAN, DISPLAY, ABOUT, PRIVACY, LICENCES, SUPPORT, GLASSES,
    WELCOME, FIRST_LOCATION, FIRST_SEARCH, FIRST_ALERTS, FIRST_DONE;

    val isTab get() = this == TODAY || this == QIBLA || this == SETTINGS
}

/** Three tabs and the pages opened from them: a back stack, kept across restarts. */
class Navigator(initial: List<Route>) {
    val stack = initial.ifEmpty { listOf(Route.TODAY) }.toMutableStateList()
    val current: Route get() = stack.last()

    /** The tab the current page belongs to. */
    val section: Route get() = stack.getOrNull(1)?.takeIf { it.isTab } ?: Route.TODAY

    var help by mutableStateOf(false)
    var searchWanted by mutableStateOf(false)

    fun open(route: Route) {
        if (current != route) stack.add(route)
    }

    fun tab(route: Route) {
        stack.clear()
        stack.add(Route.TODAY)
        if (route != Route.TODAY) stack.add(route)
    }

    /** On wide windows a settings page replaces the one beside the list. */
    fun detail(route: Route) {
        tab(Route.SETTINGS)
        stack.add(route)
    }

    fun search() {
        searchWanted = true
        open(Route.LOCATION)
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun save(): String = stack.joinToString(",") { it.name }

    companion object {
        fun restore(saved: String) = Navigator(saved.split(",").mapNotNull { name -> Route.entries.firstOrNull { it.name == name } })
    }
}
