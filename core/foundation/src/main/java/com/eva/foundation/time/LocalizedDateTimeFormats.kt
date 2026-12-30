package com.eva.foundation.time

import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDateTime

object LocalizedDateTimeFormats {

    private val compactFormatter: (Locale) -> DateTimeFormatter = { locale ->
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
    }

    private val fullFormatter: (Locale) -> DateTimeFormatter = { locale ->
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT).withLocale(locale)
    }

    fun formatCompactDateTime(dateTime: LocalDateTime, locale: Locale): String =
        compactFormatter(locale).format(dateTime.toJavaLocalDateTime())

    fun formatFullDateTime(dateTime: LocalDateTime, locale: Locale): String =
        fullFormatter(locale).format(dateTime.toJavaLocalDateTime())
}
