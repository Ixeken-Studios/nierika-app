package com.ixeken.nierika.core.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationBarStyleTest {

    @Test
    fun `isFloating returns true for floating variants and false for docked`() {
        assertTrue(NavigationBarStyle.FLOATING_PILL.isFloating)
        assertTrue(NavigationBarStyle.EXPERIMENTAL_PILL.isFloating)
        assertFalse(NavigationBarStyle.DOCKED_BAR.isFloating)
    }
}
