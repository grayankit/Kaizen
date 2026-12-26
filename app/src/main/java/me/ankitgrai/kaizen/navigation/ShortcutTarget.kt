package me.ankitgrai.kaizen.navigation

/** Destinations that can be opened directly from a launcher shortcut. */
enum class ShortcutTarget(val key: String) {
    Overview("overview"),
    History("history"),
    Reels("reels"),
    Settings("settings"),
    ;

    companion object {
        fun fromKey(key: String?): ShortcutTarget? =
            entries.firstOrNull { it.key == key }
    }
}
