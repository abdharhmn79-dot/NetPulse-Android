package com.netpulse.monitor.util

import com.netpulse.monitor.domain.model.SpeedUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {

    private const val KB = 1024.0
    private const val MB = KB * 1024.0
    private const val GB = MB * 1024.0
    private const val TB = GB * 1024.0

    fun formatBytes(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L).toDouble()
        return when {
            safeBytes >= TB -> String.format(Locale.US, "%.2f TB", safeBytes / TB)
            safeBytes >= GB -> String.format(Locale.US, "%.2f GB", safeBytes / GB)
            safeBytes >= MB -> String.format(Locale.US, "%.1f MB", safeBytes / MB)
            safeBytes >= KB -> String.format(Locale.US, "%.0f KB", safeBytes / KB)
            else -> String.format(Locale.US, "%.0f B", safeBytes)
        }
    }

    fun formatSpeed(bytesPerSec: Long, unit: SpeedUnit): String {
        val safe = bytesPerSec.coerceAtLeast(0L).toDouble()
        return when (unit) {
            SpeedUnit.BYTES -> when {
                safe >= GB -> String.format(Locale.US, "%.2f GB/s", safe / GB)
                safe >= MB -> String.format(Locale.US, "%.1f MB/s", safe / MB)
                safe >= KB -> String.format(Locale.US, "%.0f KB/s", safe / KB)
                else -> String.format(Locale.US, "%.0f B/s", safe)
            }

            SpeedUnit.BITS -> {
                val bits = safe * 8.0
                when {
                    bits >= 1_000_000_000.0 -> String.format(Locale.US, "%.2f Gbps", bits / 1_000_000_000.0)
                    bits >= 1_000_000.0 -> String.format(Locale.US, "%.1f Mbps", bits / 1_000_000.0)
                    bits >= 1_000.0 -> String.format(Locale.US, "%.0f Kbps", bits / 1_000.0)
                    else -> String.format(Locale.US, "%.0f bps", bits)
                }
            }
        }
    }

    /**
     * Returns compact two-line value/unit pair suitable for a tiny status bar icon.
     */
    fun formatCompactSpeedParts(bytesPerSec: Long, unit: SpeedUnit): Pair<String, String> {
        val safe = bytesPerSec.coerceAtLeast(0L).toDouble()
        return when (unit) {
            SpeedUnit.BYTES -> when {
                safe >= MB * 100 -> String.format(Locale.US, "%.0f", safe / MB) to "MB/s"
                safe >= MB -> String.format(Locale.US, "%.1f", safe / MB) to "MB/s"
                safe >= KB -> String.format(Locale.US, "%.0f", safe / KB) to "KB/s"
                else -> String.format(Locale.US, "%.0f", safe) to "B/s"
            }

            SpeedUnit.BITS -> {
                val bits = safe * 8.0
                when {
                    bits >= 100_000_000.0 -> String.format(Locale.US, "%.0f", bits / 1_000_000.0) to "Mb/s"
                    bits >= 1_000_000.0 -> String.format(Locale.US, "%.1f", bits / 1_000_000.0) to "Mb/s"
                    bits >= 1_000.0 -> String.format(Locale.US, "%.0f", bits / 1_000.0) to "Kb/s"
                    else -> String.format(Locale.US, "%.0f", bits) to "b/s"
                }
            }
        }
    }

    fun formatPercent(fraction: Float): String {
        val pct = (fraction * 100f).coerceIn(0f, 999f)
        return if (pct > 0f && pct < 1f) {
            String.format(Locale.US, "%.1f%%", pct)
        } else {
            String.format(Locale.US, "%.0f%%", pct)
        }
    }

    fun formatDateTime(timestampMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return fmt.format(Date(timestampMs))
    }

    fun formatShortDay(timestampMs: Long): String {
        val fmt = SimpleDateFormat("MM/dd", Locale.US)
        return fmt.format(Date(timestampMs))
    }

    fun formatMbps(mbps: Float): String {
        val value = abs(mbps)
        return when {
            value >= 100f -> String.format(Locale.US, "%.0f", value)
            value >= 10f -> String.format(Locale.US, "%.1f", value)
            else -> String.format(Locale.US, "%.2f", value)
        }
    }
}
