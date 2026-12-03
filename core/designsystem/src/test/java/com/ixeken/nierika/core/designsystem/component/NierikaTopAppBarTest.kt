package com.ixeken.nierika.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.DateFormatSymbols
import java.util.Locale

class NierikaTopAppBarTest {

    @Test
    fun splitSubtitleSegments_reconstructsExactOriginalText() {
        val testCases = listOf(
            "mié, 11 nov, 2026",
            "Wed, Nov 11, 2026",
            "30 de noviembre de 2026",
            "noviembre 2026",
            "2026",
            "1,234 elementos"
        )

        testCases.forEach { text ->
            val segments = splitSubtitleSegments(text)
            val reconstructed = segments.joinToString("") { it.text }
            assertEquals(text, reconstructed)
        }
    }

    @Test
    fun splitSubtitleSegments_correctlyIdentifiesContentAndSeparators() {
        val segments = splitSubtitleSegments("mié, 11 nov, 2026")
        assertEquals(7, segments.size)

        assertFalse(segments[0].isSeparator)
        assertEquals("mié", segments[0].text)

        assertTrue(segments[1].isSeparator)
        assertEquals(", ", segments[1].text)

        assertFalse(segments[2].isSeparator)
        assertEquals("11", segments[2].text)

        assertTrue(segments[3].isSeparator)
        assertEquals(" ", segments[3].text)

        assertFalse(segments[4].isSeparator)
        assertEquals("nov", segments[4].text)

        assertTrue(segments[5].isSeparator)
        assertEquals(", ", segments[5].text)

        assertFalse(segments[6].isSeparator)
        assertEquals("2026", segments[6].text)
    }

    @Test
    fun resolveTokenRank_correctlyResolvesNumericDaysAndYears() {
        val locale = Locale.US
        val symbols = DateFormatSymbols.getInstance(locale)

        val rank30 = resolveTokenRank("30", symbols, locale)
        val rank15 = resolveTokenRank("15", symbols, locale)
        val rank2026 = resolveTokenRank("2026", symbols, locale)
        val rank2025 = resolveTokenRank("2025", symbols, locale)

        assertNotNull(rank30)
        assertNotNull(rank15)
        assertTrue(rank15!! < rank30!!)

        assertNotNull(rank2026)
        assertNotNull(rank2025)
        assertTrue(rank2025!! < rank2026!!)
    }

    @Test
    fun resolveTokenRank_correctlyResolvesMonthsInSpanishAndEnglish() {
        val esLocale = Locale.forLanguageTag("es-MX")
        val esSymbols = DateFormatSymbols.getInstance(esLocale)

        val esNovRank = resolveTokenRank("nov", esSymbols, esLocale)
        val esOctRank = resolveTokenRank("oct", esSymbols, esLocale)
        val esNoviembreRank = resolveTokenRank("noviembre", esSymbols, esLocale)
        val esOctubreRank = resolveTokenRank("octubre", esSymbols, esLocale)

        assertEquals(11, esNovRank)
        assertEquals(10, esOctRank)
        assertEquals(11, esNoviembreRank)
        assertEquals(10, esOctubreRank)
        assertTrue(esOctRank!! < esNovRank!!)

        val enLocale = Locale.US
        val enSymbols = DateFormatSymbols.getInstance(enLocale)

        val enNovRank = resolveTokenRank("Nov", enSymbols, enLocale)
        val enOctRank = resolveTokenRank("Oct", enSymbols, enLocale)
        assertEquals(11, enNovRank)
        assertEquals(10, enOctRank)
        assertTrue(enOctRank!! < enNovRank!!)
    }
}
