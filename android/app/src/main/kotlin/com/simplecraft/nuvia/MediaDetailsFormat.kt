package com.simplecraft.nuvia

import java.text.NumberFormat
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.ResolverStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

internal class MediaDetailsFormat(
    private val locale: Locale = Locale.getDefault(),
    private val zone: ZoneId = ZoneId.systemDefault()
) {
    private val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale)

    fun number(value: Number, digits: Int = 2): String = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = digits
    }.format(value)

    fun size(bytes: Long?): String? {
        if (bytes == null || bytes < 0) return null
        val units = listOf("B", "KiB", "MiB", "GiB", "TiB", "PiB", "EiB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return "${number(value, if (unit == 0) 0 else 1)} ${units[unit]}"
    }

    fun timestamp(millis: Long?): String? = millis?.takeIf { it in 1..253402300799999L }?.let {
        date.format(Instant.ofEpochMilli(it).atZone(zone))
    }

    fun capture(value: String?, offset: String?): String? {
        if (value.isNullOrBlank()) return null
        return try {
            val local = LocalDateTime.parse(value.trim(), EXIF_DATE)
            if (local.year <= 0) return null
            val zoneOffset = exifOffset(offset)
            date.format(local) + if (zoneOffset == null) "" else if (zoneOffset == ZoneOffset.UTC) " UTC" else " UTC$zoneOffset"
        } catch (_: DateTimeException) {
            null
        }
    }

    fun exposure(seconds: Double?): String? {
        if (seconds == null || !seconds.isFinite() || seconds <= 0) return null
        if (seconds < 1) {
            val reciprocal = 1 / seconds
            val rounded = reciprocal.roundToLong()
            if (rounded in 2..100000 && abs(reciprocal - rounded) / reciprocal < .002) return "1/${number(rounded, 0)} s"
        }
        return "${number(seconds, 6)} s"
    }

    fun bitrate(value: Long?): String? = value?.takeIf { it > 0 }?.let {
        if (it >= 1_000_000) "${number(it / 1_000_000.0)} Mb/s" else "${number(it / 1_000.0)} kb/s"
    }

    fun coordinates(lat: Double, lon: Double): String? {
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return String.format(Locale.ROOT, "%.6f, %.6f", lat, lon)
    }

    companion object {
        private val EXIF_DATE = DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT)
        private val OFFSET = Regex("[+-]\\d{2}:\\d{2}")

        private fun exifOffset(offset: String?) = offset?.takeIf(OFFSET::matches)?.let {
            runCatching { ZoneOffset.of(it) }.getOrNull()
        }

        // Match the EXIF import fallback: unknown offsets are interpreted as UTC.
        fun originalCaptureMillis(value: String?, offset: String?, fractionalSeconds: String?): Long? {
            if (value.isNullOrBlank()) return null
            val dateTime = value.trim()
            val normalized = dateTime.take(10).replace('-', ':') + dateTime.drop(10)
            val local = try {
                LocalDateTime.parse(normalized, EXIF_DATE)
            } catch (_: DateTimeException) {
                return null
            }
            if (local.year <= 0) return null
            val millis = fractionalSeconds.orEmpty().take(3).padEnd(3, '0').toIntOrNull()
                ?.takeIf { it in 0..999 } ?: 0
            return (local.toInstant(exifOffset(offset) ?: ZoneOffset.UTC).toEpochMilli() + millis)
                .takeIf { it > 0 }
        }
    }
}
