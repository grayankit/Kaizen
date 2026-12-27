package me.ankitgrai.kaizen.ui.design

/** Material window width breakpoints used to choose compact vs expanded navigation. */
enum class WindowWidthClass {
    Compact,
    Medium,
    Expanded,
}

fun windowWidthClassFor(widthDp: Int): WindowWidthClass = when {
    widthDp < 600 -> WindowWidthClass.Compact
    widthDp < 840 -> WindowWidthClass.Medium
    else -> WindowWidthClass.Expanded
}
