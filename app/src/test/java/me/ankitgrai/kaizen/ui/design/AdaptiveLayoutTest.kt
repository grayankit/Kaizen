package me.ankitgrai.kaizen.ui.design

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveLayoutTest {
    @Test
    fun widthBreakpointsUseMaterialWindowClasses() {
        assertEquals(WindowWidthClass.Compact, windowWidthClassFor(320))
        assertEquals(WindowWidthClass.Compact, windowWidthClassFor(599))
        assertEquals(WindowWidthClass.Medium, windowWidthClassFor(600))
        assertEquals(WindowWidthClass.Medium, windowWidthClassFor(839))
        assertEquals(WindowWidthClass.Expanded, windowWidthClassFor(840))
        assertEquals(WindowWidthClass.Expanded, windowWidthClassFor(1200))
    }
}
