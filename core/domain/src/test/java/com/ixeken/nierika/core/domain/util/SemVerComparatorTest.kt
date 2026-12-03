package com.ixeken.nierika.core.domain.util

import com.ixeken.nierika.core.domain.model.SemVerComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerComparatorTest {

    @Test
    fun compare_standardAndPrefixedVersions() {
        assertTrue(SemVerComparator.compare("1.1.0", "v1.2.0")!! < 0)
        assertTrue(SemVerComparator.compare("1.2.0", "V1.1.9")!! > 0)
        assertEquals(0, SemVerComparator.compare("v1.1.0", "1.1"))
        assertEquals(0, SemVerComparator.compare("1.1.0+build42", "v1.1.0"))
    }

    @Test
    fun compare_preReleasePrecedence() {
        assertTrue(SemVerComparator.compare("1.2.0-beta.1", "1.2.0")!! < 0)
        assertTrue(SemVerComparator.compare("1.2.0", "v1.2.0-beta.1")!! > 0)
        assertTrue(SemVerComparator.compare("1.2.0-alpha.1", "1.2.0-beta.1")!! < 0)
        assertTrue(SemVerComparator.compare("1.2.0-beta.2", "1.2.0-beta.10")!! < 0)
    }

    @Test
    fun compare_emptyOrInvalidReturnsNull() {
        assertNull(SemVerComparator.compare("1.1.0", ""))
        assertNull(SemVerComparator.compare("1.1.0", "nightly-build"))
        assertNull(SemVerComparator.compare("", "1.2.0"))
    }

    @Test
    fun extractTagFromReleaseLocation_parsesValidAndRejectsInvalid() {
        assertEquals(
            "v1.2.0",
            SemVerComparator.extractTagFromReleaseLocation(
                "https://github.com/Ixeken-Studios/nierika-app/releases/tag/v1.2.0"
            )
        )
        assertEquals(
            "v1.3.0-rc.1",
            SemVerComparator.extractTagFromReleaseLocation(
                "https://github.com/Ixeken-Studios/nierika-app/releases/tag/v1.3.0-rc.1/?ref=app"
            )
        )
        assertNull(
            SemVerComparator.extractTagFromReleaseLocation(
                "https://github.com/Ixeken-Studios/nierika-app/releases"
            )
        )
        assertNull(SemVerComparator.extractTagFromReleaseLocation(null))
    }

    @Test
    fun shouldRunStartupCheck_respects24HourCooldown() {
        val cooldown = SemVerComparator.DEFAULT_STARTUP_COOLDOWN_MS
        assertFalse(SemVerComparator.shouldRunStartupCheck(false, 0L, 1_000L))
        assertTrue(SemVerComparator.shouldRunStartupCheck(true, 0L, 1_000L))
        assertFalse(SemVerComparator.shouldRunStartupCheck(true, 1_000L, 1_000L + cooldown - 1L))
        assertTrue(SemVerComparator.shouldRunStartupCheck(true, 1_000L, 1_000L + cooldown))
    }

    @Test
    fun isVersionSkipped_normalizesPrefix() {
        assertTrue(SemVerComparator.isVersionSkipped("v1.2.0", "1.2.0"))
        assertTrue(SemVerComparator.isVersionSkipped("1.2.0", "V1.2.0"))
        assertFalse(SemVerComparator.isVersionSkipped("v1.2.0", ""))
        assertFalse(SemVerComparator.isVersionSkipped("v1.3.0", "v1.2.0"))
    }
}
