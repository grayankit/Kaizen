package me.ankitgrai.kaizen.data.reel

internal class ClassNameReelDetector(
    private val playerClassNames: List<String>,
    private val ignoredClassNames: List<String>,
    private val playerViewIds: Set<String> = emptySet(),
    private val pages: PageSwipeTracker = PageSwipeTracker(),
) : ReelPlayerDetector {
    override fun isPlayerSwipe(sample: ScrollSample): Boolean {
        val name = sample.className.lowercase()
        val pager = isPlayerView(sample.viewId)
        if (!pager && ignoredClassNames.any { it.lowercase() in name }) return false
        if (!pager && playerClassNames.none { it.lowercase() in name }) return false
        return pages.isOnePageVertical(sample, countIndexStep = pager || "viewpager" in name)
    }

    private fun isPlayerView(viewId: String?): Boolean {
        if (viewId.isNullOrBlank() || playerViewIds.isEmpty()) return false
        return viewId.substringAfterLast('/').lowercase() in playerViewIds
    }
}
