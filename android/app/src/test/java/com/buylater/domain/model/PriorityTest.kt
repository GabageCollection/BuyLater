package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PriorityTest {

    @Test
    fun displayNames_areCorrect() {
        assertEquals("高优先级", Priority.MUST_BUY.displayName)
        assertEquals("想要", Priority.OPTIONAL.displayName)
        assertEquals("只是看看", Priority.CASUAL.displayName)
    }

    @Test
    fun fromId_returnsCorrectPriority() {
        assertEquals(Priority.MUST_BUY, Priority.fromId("must"))
        assertEquals(Priority.OPTIONAL, Priority.fromId("optional"))
        assertEquals(Priority.CASUAL, Priority.fromId("casual"))
    }

    @Test
    fun fromId_unknown_returnsOptional() {
        assertEquals(Priority.OPTIONAL, Priority.fromId("unknown"))
    }

    @Test
    fun fromStars_mapsCorrectly() {
        assertEquals(Priority.MUST_BUY, Priority.fromStars(5))
        assertEquals(Priority.MUST_BUY, Priority.fromStars(4))
        assertEquals(Priority.OPTIONAL, Priority.fromStars(3))
        assertEquals(Priority.OPTIONAL, Priority.fromStars(2))
        assertEquals(Priority.CASUAL, Priority.fromStars(1))
        assertEquals(Priority.CASUAL, Priority.fromStars(0))
    }
}
