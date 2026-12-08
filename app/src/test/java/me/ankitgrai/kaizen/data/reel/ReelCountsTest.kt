package me.ankitgrai.kaizen.data.reel

import org.junit.Assert.assertEquals
import org.junit.Test

class ReelCountsTest {
    @Test
    fun includesEnabledAppsWithNoSwipes() {
        val counts = reelCountsByApp(
            recorded = mapOf(ReelApps.INSTAGRAM to 4),
            enabledApps = setOf(ReelApps.INSTAGRAM, ReelApps.YOUTUBE),
        )

        assertEquals(
            listOf(
                AppReelCount(ReelApps.INSTAGRAM, 4),
                AppReelCount(ReelApps.YOUTUBE, 0),
            ),
            counts,
        )
    }

    @Test
    fun dropsAppsThatAreNotEnabled() {
        val counts = reelCountsByApp(
            recorded = mapOf(ReelApps.TIKTOK to 9, ReelApps.INSTAGRAM to 2),
            enabledApps = setOf(ReelApps.INSTAGRAM),
        )

        assertEquals(listOf(AppReelCount(ReelApps.INSTAGRAM, 2)), counts)
    }

    @Test
    fun hidesUninstalledAppsThatHaveNoSwipes() {
        val visible = visibleReelApps(
            enabledApps = ReelApps.official + ReelApps.knownPatched,
            installedApps = setOf(ReelApps.YOUTUBE),
            recorded = mapOf(ReelApps.INSTAGRAM to 0),
        )

        assertEquals(setOf(ReelApps.YOUTUBE), visible)
    }

    @Test
    fun keepsAnUninstalledAppThatAlreadyHasSwipes() {
        val visible = visibleReelApps(
            enabledApps = setOf(ReelApps.INSTAGRAM),
            installedApps = emptySet(),
            recorded = mapOf(ReelApps.INSTAGRAM to 3),
        )

        assertEquals(setOf(ReelApps.INSTAGRAM), visible)
    }

    @Test
    fun knownPackagesDoNotUseTheLastSegmentAsAName() {
        assertEquals("Instagram", ReelApps.label(ReelApps.INSTAGRAM))
        assertEquals("TikTok", ReelApps.label(ReelApps.TIKTOK))
        assertEquals("TikTok Lite", ReelApps.label(ReelApps.TIKTOK_LITE))
    }

    @Test
    fun sortsByCountThenPackage() {
        val counts = reelCountsByApp(
            recorded = mapOf(
                ReelApps.YOUTUBE to 3,
                ReelApps.INSTAGRAM to 3,
                ReelApps.TIKTOK to 8,
            ),
            enabledApps = setOf(ReelApps.YOUTUBE, ReelApps.INSTAGRAM, ReelApps.TIKTOK),
        )

        assertEquals(
            listOf(ReelApps.TIKTOK, ReelApps.YOUTUBE, ReelApps.INSTAGRAM),
            counts.map { it.packageName },
        )
    }
}
