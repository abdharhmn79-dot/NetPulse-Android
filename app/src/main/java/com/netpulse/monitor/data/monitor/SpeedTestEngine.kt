package com.netpulse.monitor.data.monitor

import com.netpulse.monitor.domain.model.SpeedTestPhase
import com.netpulse.monitor.domain.model.SpeedTestState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedInputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.math.abs

/**
 * Lightweight built-in HTTP speed test engine measuring latency, jitter, download, and upload.
 */
class SpeedTestEngine {

    private val pingUrl = "https://speed.cloudflare.com/__down?bytes=0"
    private val downloadUrl = "https://speed.cloudflare.com/__down?bytes=10000000"
    private val uploadUrl = "https://speed.cloudflare.com/__up"

    fun runTest(networkLabel: String): Flow<SpeedTestState> = flow {
        var state = SpeedTestState(
            phase = SpeedTestPhase.PING,
            progress = 0.05f,
            networkLabel = networkLabel
        )
        emit(state)

        try {
            // 1. Latency & Jitter (5 probes)
            val samplesMs = mutableListOf<Double>()
            repeat(5) { idx ->
                currentCoroutineContext().ensureActive()
                val startNs = System.nanoTime()
                val conn = (URL(pingUrl).openConnection() as HttpsURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 7000
                    useCaches = false
                    requestMethod = "GET"
                }
                try {
                    conn.inputStream.use { it.read() }
                    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
                    samplesMs.add(elapsedMs)
                } finally {
                    conn.disconnect()
                }
                val avgPing = samplesMs.average().toFloat()
                val jitter = if (samplesMs.size > 1) {
                    samplesMs.zipWithNext { a, b -> abs(a - b) }.average().toFloat()
                } else 0f

                state = state.copy(
                    pingMs = avgPing,
                    jitterMs = jitter,
                    progress = 0.05f + (idx + 1) * 0.04f
                )
                emit(state)
            }

            // 2. Download Test
            state = state.copy(phase = SpeedTestPhase.DOWNLOAD, currentSpeedMbps = 0f, progress = 0.25f)
            emit(state)

            val dlConn = (URL(downloadUrl).openConnection() as HttpsURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 15000
                useCaches = false
                requestMethod = "GET"
            }

            var finalDlMbps = 0f
            try {
                val dlStartNs = System.nanoTime()
                var totalRead = 0L
                val maxDurationNs = 8_000_000_000L
                val buffer = ByteArray(16 * 1024)
                var lastEmitNs = dlStartNs

                BufferedInputStream(dlConn.inputStream).use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalRead += read
                        val elapsedNs = (System.nanoTime() - dlStartNs).coerceAtLeast(1L)
                        val speedMbps = ((totalRead * 8.0) / (elapsedNs / 1_000_000_000.0) / 1_000_000.0).toFloat()
                        finalDlMbps = speedMbps

                        if (System.nanoTime() - lastEmitNs >= 120_000_000L) {
                            lastEmitNs = System.nanoTime()
                            val dlProgress = (elapsedNs.toFloat() / maxDurationNs.toFloat()).coerceIn(0f, 1f)
                            state = state.copy(
                                currentSpeedMbps = speedMbps,
                                downloadMbps = speedMbps,
                                progress = 0.25f + dlProgress * 0.38f
                            )
                            emit(state)
                        }
                        if (elapsedNs >= maxDurationNs) break
                    }
                }
            } finally {
                dlConn.disconnect()
            }

            state = state.copy(downloadMbps = finalDlMbps, currentSpeedMbps = finalDlMbps, progress = 0.65f)
            emit(state)

            // 3. Upload Test
            state = state.copy(phase = SpeedTestPhase.UPLOAD, currentSpeedMbps = 0f)
            emit(state)

            val ulConn = (URL(uploadUrl).openConnection() as HttpsURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 15000
                doOutput = true
                useCaches = false
                requestMethod = "POST"
                setChunkedStreamingMode(16 * 1024)
                setRequestProperty("Content-Type", "application/octet-stream")
            }

            var finalUlMbps = 0f
            try {
                val payload = ByteArray(16 * 1024) { 0x4E }
                val totalTargetBytes = 4L * 1024L * 1024L
                val maxDurationNs = 8_000_000_000L
                val ulStartNs = System.nanoTime()
                var sentBytes = 0L
                var lastEmitNs = ulStartNs

                ulConn.outputStream.use { output ->
                    while (sentBytes < totalTargetBytes) {
                        currentCoroutineContext().ensureActive()
                        output.write(payload)
                        sentBytes += payload.size
                        val elapsedNs = (System.nanoTime() - ulStartNs).coerceAtLeast(1L)
                        val speedMbps = ((sentBytes * 8.0) / (elapsedNs / 1_000_000_000.0) / 1_000_000.0).toFloat()
                        finalUlMbps = speedMbps

                        if (System.nanoTime() - lastEmitNs >= 120_000_000L) {
                            lastEmitNs = System.nanoTime()
                            val ulProgress = (elapsedNs.toFloat() / maxDurationNs.toFloat()).coerceIn(0f, 1f)
                            state = state.copy(
                                currentSpeedMbps = speedMbps,
                                uploadMbps = speedMbps,
                                progress = 0.65f + ulProgress * 0.33f
                            )
                            emit(state)
                        }
                        if (elapsedNs >= maxDurationNs) break
                    }
                    output.flush()
                }
                runCatching { ulConn.inputStream.use { it.readBytes() } }
            } finally {
                ulConn.disconnect()
            }

            emit(
                state.copy(
                    phase = SpeedTestPhase.DONE,
                    progress = 1f,
                    currentSpeedMbps = 0f,
                    downloadMbps = finalDlMbps,
                    uploadMbps = finalUlMbps
                )
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (ex: Exception) {
            emit(
                state.copy(
                    phase = SpeedTestPhase.ERROR,
                    errorMessage = ex.localizedMessage ?: "Network error"
                )
            )
        }
    }.flowOn(Dispatchers.IO)
}
