package me.ankitgrai.kaizen.data.reel

import android.content.Context
import android.content.Intent

enum class ReelFamily {
    Instagram,
    YouTube,
    TikTok,
}

data class ReelAppChoice(
    val packageName: String,
    val label: String,
)

internal data class ReelAppSelection(
    val enabled: Set<String>,
    val seen: Set<String>,
)

object ReelApps {
    const val INSTAGRAM = "com.instagram.android"
    const val YOUTUBE = "com.google.android.youtube"
    const val MORPHE_YOUTUBE = "app.morphe.android.youtube"
    const val REVANCED_YOUTUBE = "app.revanced.android.youtube"
    const val TIKTOK = "com.zhiliaoapp.musically"
    const val TIKTOK_LITE = "com.ss.android.ugc.trill"

    val official: Set<String> = setOf(INSTAGRAM, YOUTUBE, TIKTOK, TIKTOK_LITE)

    /** Patched clients that should count without a separate settings toggle. */
    val knownPatched: Set<String> = setOf(MORPHE_YOUTUBE, REVANCED_YOUTUBE)

    fun label(packageName: String): String = when (packageName) {
        INSTAGRAM -> "Instagram"
        YOUTUBE, MORPHE_YOUTUBE, REVANCED_YOUTUBE -> "YouTube"
        TIKTOK -> "TikTok"
        TIKTOK_LITE -> "TikTok Lite"
        else -> when (family(packageName)) {
            ReelFamily.Instagram -> "Instagram"
            ReelFamily.YouTube -> "YouTube"
            ReelFamily.TikTok -> "TikTok"
            null -> packageName.substringAfterLast('.').ifBlank { packageName }
        }
    }

    fun family(packageName: String): ReelFamily? {
        val name = packageName.lowercase()
        return when {
            ".instagram" in name -> ReelFamily.Instagram
            // YouTube Music and YouTube Kids contain ".youtube." in the middle;
            // official and patched YouTube clients end with ".youtube".
            name.endsWith(".youtube") -> ReelFamily.YouTube
            ".musically" in name || ".trill" in name || "tiktok" in name -> ReelFamily.TikTok
            else -> null
        }
    }

    fun installedChoices(context: Context): List<ReelAppChoice> {
        val packageManager = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcher, 0)
            .mapNotNull { resolve ->
                val packageName = resolve.activityInfo?.packageName ?: return@mapNotNull null
                if (family(packageName) == null) return@mapNotNull null
                val label = resolve.loadLabel(packageManager)
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: packageName
                ReelAppChoice(packageName = packageName, label = label)
            }
            .distinctBy { it.packageName }
            .sortedWith(compareBy<ReelAppChoice> { it.label.lowercase() }.thenBy { it.packageName })
    }
}

/**
 * Turns a saved selection into the set that should count.
 * A missing save enables official apps plus known patched clients.
 * The first sync adds other installed patched apps, but does not turn official apps back on.
 * Later installs are enabled once, and stay off if the user disables them.
 */
internal fun reconcileReelSelection(
    stored: String?,
    seen: Set<String>?,
    installed: Set<String>,
): ReelAppSelection {
    val saved = if (stored == null) {
        ReelApps.official + ReelApps.knownPatched
    } else {
        stored.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && ReelApps.family(it) != null }
            .toSet()
    }
    val firstPass = seen == null
    val previouslySeen = (seen ?: saved)
        .filterTo(mutableSetOf()) { ReelApps.family(it) != null }
    val newcomers = installed.filter { packageName ->
        ReelApps.family(packageName) != null &&
            packageName !in previouslySeen &&
            !(firstPass && packageName in ReelApps.official)
    }
    return ReelAppSelection(
        enabled = saved + newcomers,
        seen = previouslySeen + installed.filter { ReelApps.family(it) != null },
    )
}
