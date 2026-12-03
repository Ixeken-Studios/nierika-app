package com.ixeken.nierika.feature.viewer.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoExifDetailsTest {
    @Test
    fun formatAspectRatioLabel_resolvesStandardAndRejectsIrregularRatios() {
        assertEquals("16:9", formatAspectRatioLabel(3840, 2160))
        assertEquals("4:3", formatAspectRatioLabel(4000, 3000))
        assertNull(formatAspectRatioLabel(0, 1080))
        assertNull(formatAspectRatioLabel(1921, 1080))
    }
}
