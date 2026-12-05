package me.ankitgrai.kaizen.data.reel

/**
 * Starting class-name needles for the YouTube Shorts player.
 * Confirm on a phone. An emulator cannot prove them.
 * A plain RecyclerView is the home feed. Add a class substring from the phone, not "RecyclerView" alone.
 *
 * Current Shorts (stock and Morphe) scroll a ReelRecyclerView. RecyclerView's accessibility
 * delegate rewrites that event's class name to RecyclerView, so the pager is recognized by view id.
 * Shelf ids such as reel_shelf and reel_time_bar are not the player.
 */
internal val YOUTUBE_PLAYER_CLASSES = listOf(
    "viewpager",
    "shorts",
    "reel",
)

internal val YOUTUBE_PLAYER_VIEW_IDS = setOf(
    "reel_recycler",
    "reel_watch_pager",
)

internal val YOUTUBE_IGNORED_CLASSES = listOf(
    "comment",
    "search",
    "engagement",
)

internal fun youtubeShortsDetector(
    pages: PageSwipeTracker = PageSwipeTracker(),
) = ClassNameReelDetector(
    playerClassNames = YOUTUBE_PLAYER_CLASSES,
    ignoredClassNames = YOUTUBE_IGNORED_CLASSES,
    playerViewIds = YOUTUBE_PLAYER_VIEW_IDS,
    pages = pages,
)
