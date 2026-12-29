package com.example.engine

import com.example.data.model.SpeedTestLiveState
import com.example.data.model.SpeedTestPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Real HTTPS Speed Test Engine using OkHttp against Cloudflare Speed endpoints.
 * Never returns simulated/fake numbers; reports real network errors cleanly.
 */
class SpeedTestEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val pingUrls = listOf(
        "https://speed.cloudflare.com/__down?bytes=0",
        "https://www.google.com/generate_204"
    )
    private val downloadUrl = "https://speed.cloudflare.com/__down?bytes=8000000"
    private val uploadUrl = "https://speed.cloudflare.com/__up"

    fun runRealSpeedTest(): Flow<SpeedTestLiveState> = flow {
        val samples = mutableListOf<Float>()
        try {
            // 1. Ping & Jitter phase
            emit(SpeedTestLiveState(phase = SpeedTestPhase.PING, progress = 0.08f))
            val rtts = mutableListOf<Double>()
            val activePingUrl = resolveWorkingPingUrl()
                ?: throw IOException("Unable to reach test server. Check internet connection.")

            repeat(5) { idx ->
                currentCoroutineContext().ensureActive()
                val startNs = System.nanoTime()
                val req = Request.Builder().url(activePingUrl).header("Cache-Control", "no-store").build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 204) {
                        throw IOException("Server returned HTTP ${resp.code}")
                    }
                    resp.body?.bytes()
                }
                val rttMs = (System.nanoTime() - startNs) / 1_000_000.0
                // Discard initial cold TLS handshake spike if we have subsequent probes
                if (idx > 0 || rtts.isEmpty()) rtts += rttMs
                val meanPing = rtts.average().toFloat()
                val jitter = computeJitter(rtts).toFloat()
                emit(
                    SpeedTestLiveState(
                        phase = SpeedTestPhase.PING,
                        progress = 0.08f + (idx + 1) * 0.04f,
                        pingMs = meanPing,
                        jitterMs = jitter
                    )
                )
            }

            val finalPing = (if (rtts.size > 1) rtts.drop(1) else rtts).average().toFloat()
            val finalJitter = computeJitter(if (rtts.size > 1) rtts.drop(1) else rtts).toFloat()

            // 2. Download phase (8 MB cap to respect mobile data plans)
            emit(
                SpeedTestLiveState(
                    phase = SpeedTestPhase.DOWNLOAD,
                    progress = 0.30f,
                    pingMs = finalPing,
                    jitterMs = finalJitter
                )
            )

            val dlReq = Request.Builder()
                .url(downloadUrl)
                .header("Cache-Control", "no-store")
                .build()

            val dlSpeedSamples = mutableListOf<Float>()
            var totalBytes = 0L
            val dlStartNs = System.nanoTime()
            var lastEmitNs = dlStartNs

            client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Download test failed (HTTP ${resp.code})")
                val stream = resp.body?.byteStream() ?: throw IOException("Empty download response")
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = stream.read(buffer)
                    if (read == -1) break
                    totalBytes += read
                    val nowNs = System.nanoTime()
                    val elapsedSec = ((nowNs - dlStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    if ((nowNs - lastEmitNs) > 120_000_000L) {
                        val mbps = ((totalBytes * 8.0) / 1_000_000.0 / elapsedSec).toFloat()
                        dlSpeedSamples += mbps
                        samples += mbps
                        val prog = (0.30f + (totalBytes / 8_000_000f) * 0.38f).coerceAtMost(0.68f)
                        emit(
                            SpeedTestLiveState(
                                phase = SpeedTestPhase.DOWNLOAD,
                                progress = prog,
                                currentMbps = mbps,
                                downloadMbps = mbps,
                                pingMs = finalPing,
                                jitterMs = finalJitter,
                                throughputSamples = samples.toList()
                            )
                        )
                        lastEmitNs = nowNs
                    }
                }
            }

            val dlDurationSec = ((System.nanoTime() - dlStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            val finalDownloadMbps = ((totalBytes * 8.0) / 1_000_000.0 / dlDurationSec).toFloat()
            if (samples.isEmpty() && finalDownloadMbps > 0f) samples += finalDownloadMbps

            // 3. Upload phase (2 MB real payload)
            emit(
                SpeedTestLiveState(
                    phase = SpeedTestPhase.UPLOAD,
                    progress = 0.70f,
                    currentMbps = 0f,
                    downloadMbps = finalDownloadMbps,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    throughputSamples = samples.toList()
                )
            )

            val uploadSizeBytes = 2 * 1024 * 1024
            val chunk = ByteArray(16 * 1024) { (it * 31 + 7).toByte() }
            var uploadedBytes = 0L
            val ulStartNs = System.nanoTime()

            val body = object : RequestBody() {
                override fun contentType() = "application/octet-stream".toMediaType()
                override fun contentLength() = uploadSizeBytes.toLong()
                override fun writeTo(sink: BufferedSink) {
                    var remaining = uploadSizeBytes
                    while (remaining > 0) {
                        val toWrite = minOf(remaining, chunk.size)
                        sink.write(chunk, 0, toWrite)
                        remaining -= toWrite
                        uploadedBytes += toWrite
                    }
                    sink.flush()
                }
            }

            val ulReq = Request.Builder()
                .url(uploadUrl)
                .post(body)
                .header("Cache-Control", "no-store")
                .build()

            client.newCall(ulReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Upload test failed (HTTP ${resp.code})")
                }
                resp.body?.bytes()
            }

            val ulDurationSec = ((System.nanoTime() - ulStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            val finalUploadMbps = ((uploadedBytes * 8.0) / 1_000_000.0 / ulDurationSec).toFloat()
            samples += finalUploadMbps

            val stability = computeStability(finalJitter, dlSpeedSamples, finalDownloadMbps)

            emit(
                SpeedTestLiveState(
                    phase = SpeedTestPhase.COMPLETE,
                    progress = 1f,
                    currentMbps = 0f,
                    downloadMbps = finalDownloadMbps,
                    uploadMbps = finalUploadMbps,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    stabilityPercent = stability,
                    throughputSamples = samples.toList()
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            emit(
                SpeedTestLiveState(
                    phase = SpeedTestPhase.ERROR,
                    progress = 0f,
                    errorMessage = ex.localizedMessage ?: "Network error during speed test",
                    throughputSamples = samples.toList()
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private fun resolveWorkingPingUrl(): String? {
        for (url in pingUrls) {
            val ok = runCatching {
                val req = Request.Builder().url(url).header("Cache-Control", "no-store").build()
                client.newCall(req).execute().use { it.isSuccessful || it.code == 204 }
            }.getOrDefault(false)
            if (ok) return url
        }
        return null
    }

    private fun computeJitter(rtts: List<Double>): Double {
        if (rtts.size < 2) return 0.0
        val diffs = (1 until rtts.size).map { abs(rtts[it] - rtts[it - 1]) }
        return diffs.average()
    }

    private fun computeStability(jitterMs: Float, dlSamples: List<Float>, meanDl: Float): Int {
        var penalty = 0
        penalty += (jitterMs * 0.8f).toInt().coerceAtMost(40)
        if (dlSamples.size >= 3 && meanDl > 0.1f) {
            val variance = dlSamples.map { (it - meanDl) * (it - meanDl) }.average()
            val cv = sqrt(variance) / meanDl
            penalty += (cv * 35.0).toInt().coerceAtMost(40)
        }
        return (100 - penalty).coerceIn(20, 100)
    }
}
