package com.eva.foundation.time

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime

class LocalizedDateTimeFormatsTest {

    private val dateTime = LocalDateTime(2026, 12, 5, 15, 45)

    private fun locale(tag: String): Locale = Locale.forLanguageTag(tag)

    @Test
    fun `compact format uses localized 24-hour time for German`() {
        val formatted = LocalizedDateTimeFormats.formatCompactDateTime(dateTime, locale("de-DE"))
        assertTrue("15:45" in formatted, formatted)
        assertTrue("2026" in formatted, formatted)
        assertFalse("Dec" in formatted, formatted)
        assertFalse("PM" in formatted, formatted)
    }

    @Test
    fun `compact format localizes month and time for Italian`() {
        val formatted = LocalizedDateTimeFormats.formatCompactDateTime(dateTime, locale("it-IT"))
        assertTrue("dic" in formatted, formatted)
        assertTrue("15:45" in formatted, formatted)
        assertFalse("Dec" in formatted, formatted)
    }

    @Test
    fun `compact format localizes month for Thai`() {
        val formatted = LocalizedDateTimeFormats.formatCompactDateTime(dateTime, locale("th-TH"))
        assertTrue("ธ.ค." in formatted, formatted)
        assertFalse("Dec" in formatted, formatted)
    }

    @Test
    fun `compact format uses localized time marker for Arabic`() {
        val formatted = LocalizedDateTimeFormats.formatCompactDateTime(dateTime, locale("ar-SA"))
        assertTrue("م" in formatted, formatted)
        assertTrue("2026" in formatted, formatted)
        assertFalse("Dec" in formatted, formatted)
        assertFalse("PM" in formatted, formatted)
    }

    @Test
    fun `compact format uses English month for US English`() {
        val formatted = LocalizedDateTimeFormats.formatCompactDateTime(dateTime, locale("en-US"))
        assertTrue("Dec" in formatted, formatted)
        assertTrue("PM" in formatted, formatted)
    }

    @Test
    fun `full format localizes month name for each locale`() {
        assertTrue("December" in LocalizedDateTimeFormats.formatFullDateTime(dateTime, locale("en-US")))
        assertTrue("Dezember" in LocalizedDateTimeFormats.formatFullDateTime(dateTime, locale("de-DE")))
        assertTrue("dicembre" in LocalizedDateTimeFormats.formatFullDateTime(dateTime, locale("it-IT")))
        assertTrue("ธันวาคม" in LocalizedDateTimeFormats.formatFullDateTime(dateTime, locale("th-TH")))
        assertTrue("ديسمبر" in LocalizedDateTimeFormats.formatFullDateTime(dateTime, locale("ar-SA")))
    }
}
