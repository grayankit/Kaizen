package me.ankitgrai.kaizen.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ankitgrai.kaizen.R

enum class GraphStyle(
    val storageKey: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
) {
    Line("line", R.string.graph_style_line, R.string.graph_style_line_desc),
    Bar("bar", R.string.graph_style_bar, R.string.graph_style_bar_desc);

    companion object {
        fun fromKey(key: String?): GraphStyle =
            entries.firstOrNull { it.storageKey == key } ?: Line
    }
}

class GraphSettings(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var style by mutableStateOf(GraphStyle.fromKey(prefs.getString(KEY_STYLE, null)))
        private set

    fun selectStyle(newStyle: GraphStyle) {
        style = newStyle
        prefs.edit { putString(KEY_STYLE, newStyle.storageKey) }
    }

    fun syncFromStore() {
        style = readStyle(appContext)
    }

    companion object {
        private const val PREFS_NAME = "kaizen_graphs"
        private const val KEY_STYLE = "graph_style"

        fun readStyle(context: Context): GraphStyle {
            val stored = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_STYLE, null)
            return GraphStyle.fromKey(stored)
        }

        internal fun writeStoredStyle(context: Context, style: GraphStyle) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit { putString(KEY_STYLE, style.storageKey) }
        }
    }
}

val LocalGraphSettings = staticCompositionLocalOf<GraphSettings?> { null }
