package me.ankitgrai.kaizen.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphStyleTest {
    @Test
    fun defaultsToLine() {
        assertEquals(GraphStyle.Line, GraphStyle.fromKey(null))
        assertEquals(GraphStyle.Line, GraphStyle.fromKey("unknown"))
    }

    @Test
    fun parsesStoredKeys() {
        assertEquals(GraphStyle.Line, GraphStyle.fromKey("line"))
        assertEquals(GraphStyle.Bar, GraphStyle.fromKey("bar"))
    }
}
