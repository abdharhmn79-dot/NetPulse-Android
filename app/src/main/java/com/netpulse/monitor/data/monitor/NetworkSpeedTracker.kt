package com.netpulse.monitor.data.monitor

import android.net.TrafficStats
import android.os.SystemClock
import com.netpulse.monitor.domain.model.SpeedSnapshot

/**
 * Tracks real-time download/upload throughput using TrafficStats delta counters.
 */
class NetworkSpeedTracker {

    private var lastTimeMs: Long = 0L
    private var lastTotalRx: Long = TrafficStats.UNSUPPORTED.toLong()
    private var lastTotalTx: Long = TrafficStats.UNSUPPORTED.toLong()
    private var lastMobileRx: Long = TrafficStats.UNSUPPORTED.toLong()
    private var lastMobileTx: Long = TrafficStats.UNSUPPORTED.toLong()

    fun reset() {
        lastTimeMs = 0L
        lastTotalRx = TrafficStats.UNSUPPORTED.toLong()
        lastTotalTx = TrafficStats.UNSUPPORTED.toLong()
        lastMobileRx = TrafficStats.UNSUPPORTED.toLong()
        lastMobileTx = TrafficStats.UNSUPPORTED.toLong()
    }

    fun sample(): SpeedSnapshot {
        val nowElapsed = SystemClock.elapsedRealtime()
        val currentTotalRx = TrafficStats.getTotalRxBytes()
        val currentTotalTx = TrafficStats.getTotalTxBytes()
        val currentMobileRx = TrafficStats.getMobileRxBytes()
        val currentMobileTx = TrafficStats.getMobileTxBytes()

        if (currentTotalRx == TrafficStats.UNSUPPORTED.toLong() ||
            currentTotalTx == TrafficStats.UNSUPPORTED.toLong()
        ) {
            return SpeedSnapshot()
        }

        if (lastTimeMs == 0L || lastTotalRx < 0L || lastTotalTx < 0L) {
            lastTimeMs = nowElapsed
            lastTotalRx = currentTotalRx
            lastTotalTx = currentTotalTx
            lastMobileRx = currentMobileRx
            lastMobileTx = currentMobileTx
            return SpeedSnapshot()
        }

        val elapsedSec = ((nowElapsed - lastTimeMs).coerceAtLeast(100L)) / 1000.0
        val deltaTotalRx = (currentTotalRx - lastTotalRx).coerceAtLeast(0L)
        val deltaTotalTx = (currentTotalTx - lastTotalTx).coerceAtLeast(0L)

        val deltaMobileRx = if (currentMobileRx >= 0L && lastMobileRx >= 0L) {
            (currentMobileRx - lastMobileRx).coerceAtLeast(0L)
        } else 0L

        val deltaMobileTx = if (currentMobileTx >= 0L && lastMobileTx >= 0L) {
            (currentMobileTx - lastMobileTx).coerceAtLeast(0L)
        } else 0L

        val deltaWifiRx = (deltaTotalRx - deltaMobileRx).coerceAtLeast(0L)
        val deltaWifiTx = (deltaTotalTx - deltaMobileTx).coerceAtLeast(0L)

        lastTimeMs = nowElapsed
        lastTotalRx = currentTotalRx
        lastTotalTx = currentTotalTx
        lastMobileRx = currentMobileRx
        lastMobileTx = currentMobileTx

        return SpeedSnapshot(
            timestampMs = System.currentTimeMillis(),
            downloadBytesPerSec = (deltaTotalRx / elapsedSec).toLong(),
            uploadBytesPerSec = (deltaTotalTx / elapsedSec).toLong(),
            mobileDownloadBytesPerSec = (deltaMobileRx / elapsedSec).toLong(),
            mobileUploadBytesPerSec = (deltaMobileTx / elapsedSec).toLong(),
            wifiDownloadBytesPerSec = (deltaWifiRx / elapsedSec).toLong(),
            wifiUploadBytesPerSec = (deltaWifiTx / elapsedSec).toLong()
        )
    }
}
