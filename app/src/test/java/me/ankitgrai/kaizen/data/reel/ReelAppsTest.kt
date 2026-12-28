package me.ankitgrai.kaizen.data.reel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReelAppsTest {
    @Test
    fun youtubeClientsMatchWithoutMatchingYouTubeMusic() {
        assertEquals(ReelFamily.YouTube, ReelApps.family(ReelApps.YOUTUBE))
        assertEquals(ReelFamily.YouTube, ReelApps.family(ReelApps.MORPHE_YOUTUBE))
        assertEquals(ReelFamily.YouTube, ReelApps.family(ReelApps.REVANCED_YOUTUBE))
        assertNull(ReelApps.family("com.google.android.apps.youtube.music"))
        assertNull(ReelApps.family("com.google.android.apps.youtube.kids"))
    }

    @Test
    fun otherReelFamiliesStillMatch() {
        assertEquals(ReelFamily.Instagram, ReelApps.family(ReelApps.INSTAGRAM))
        assertEquals(ReelFamily.TikTok, ReelApps.family(ReelApps.TIKTOK))
        assertEquals(ReelFamily.TikTok, ReelApps.family(ReelApps.TIKTOK_LITE))
    }

    @Test
    fun youtubeMusicIsDroppedFromStoredAndNewSelections() {
        val music = "com.google.android.apps.youtube.music"
        val selection = reconcileReelSelection(
            stored = "$music,${ReelApps.YOUTUBE}",
            seen = setOf(music, ReelApps.YOUTUBE),
            installed = setOf(music, ReelApps.YOUTUBE),
        )
        assertEquals(setOf(ReelApps.YOUTUBE), selection.enabled)
        assertEquals(setOf(ReelApps.YOUTUBE), selection.seen)
    }
}
