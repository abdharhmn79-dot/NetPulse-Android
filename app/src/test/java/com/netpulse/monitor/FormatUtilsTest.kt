package com.netpulse.monitor

import com.netpulse.monitor.domain.model.SpeedUnit
import com.netpulse.monitor.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatBytes_scalesCorrectly() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("1 KB", FormatUtils.formatBytes(1024L))
        assertEquals("1.5 MB", FormatUtils.formatBytes(1024L * 1024L * 3 / 2))
        assertEquals("2.00 GB", FormatUtils.formatBytes(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun formatSpeed_bytesMode() {
        assertEquals("0 B/s", FormatUtils.formatSpeed(0L, SpeedUnit.BYTES))
        assertEquals("500 KB/s", FormatUtils.formatSpeed(500L * 1024L, SpeedUnit.BYTES))
        assertEquals("2.5 MB/s", FormatUtils.formatSpeed((2.5 * 1024 * 1024).toLong(), SpeedUnit.BYTES))
    }

    @Test
    fun formatSpeed_bitsMode() {
        assertEquals("800 bps", FormatUtils.formatSpeed(100L, SpeedUnit.BITS))
        assertEquals("8.0 Mbps", FormatUtils.formatSpeed(1_000_000L, SpeedUnit.BITS))
    }

    @Test
    fun formatPercent_boundsSafely() {
        assertEquals("0%", FormatUtils.formatPercent(0f))
        assertEquals("0.5%", FormatUtils.formatPercent(0.005f))
        assertEquals("75%", FormatUtils.formatPercent(0.75f))
    }
}
