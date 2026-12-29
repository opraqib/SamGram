package com.exteragram.messenger.downloads

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * SamGram: native port of the "Download Speed & ETA" plugin by @Nedomyzekant.
 * Tracks per-file download speed (EMA) and builds progress label candidates,
 * widest first, so the cell can pick the widest that fits its bubble.
 */
object DownloadEtaTracker {

    private class Stats {
        var lastBytes: Long = -1
        var lastTimeMs: Long = 0
        var emaBytesPerSec: Double = 0.0
    }

    private const val MAX_ENTRIES = 256
    private const val MIN_WINDOW_MS = 350L
    private const val EMA_ALPHA = 0.35

    private val stats = LinkedHashMap<String, Stats>(64, 0.75f, true)

    /**
     * Feed a progress update; returns label candidates (full, compact, percent),
     * or null when there is nothing useful to show yet.
     */
    @JvmStatic
    @Synchronized
    fun update(fileName: String?, downloaded: Long, total: Long, showSpeed: Boolean, showEta: Boolean): Array<String>? {
        if (fileName.isNullOrEmpty() || total <= 0) return null
        val now = System.currentTimeMillis()
        val s = stats.getOrPut(fileName) { Stats() }
        if (stats.size > MAX_ENTRIES) {
            val it = stats.entries.iterator()
            if (it.hasNext()) { it.next(); it.remove() }
        }
        if (s.lastBytes in 0..downloaded && now - s.lastTimeMs >= MIN_WINDOW_MS) {
            val dtSec = (now - s.lastTimeMs) / 1000.0
            val instant = (downloaded - s.lastBytes) / dtSec
            s.emaBytesPerSec = if (s.emaBytesPerSec <= 0) instant
                else s.emaBytesPerSec + EMA_ALPHA * (instant - s.emaBytesPerSec)
            s.lastBytes = downloaded
            s.lastTimeMs = now
        } else if (s.lastBytes < 0 || downloaded < s.lastBytes) {
            s.lastBytes = downloaded
            s.lastTimeMs = now
            s.emaBytesPerSec = 0.0
        }
        if (downloaded >= total) stats.remove(fileName)

        val percent = (min(1f, downloaded.toFloat() / total) * 100).toInt()
        val percentStr = "$percent%"
        val speed = s.emaBytesPerSec
        if (speed <= 0 || (!showSpeed && !showEta)) return arrayOf(percentStr)

        val etaSec = ((total - downloaded) / speed).toLong()
        val etaStr = formatEta(etaSec)
        val speedStr = formatSpeed(speed)
        return when {
            showSpeed && showEta -> arrayOf("$percentStr • $speedStr • $etaStr", "$percentStr • $etaStr", percentStr)
            showSpeed -> arrayOf("$percentStr • $speedStr", percentStr)
            else -> arrayOf("$percentStr • $etaStr", percentStr)
        }
    }

    private fun formatSpeed(bytesPerSec: Double): String {
        val units = arrayOf("B/s", "KB/s", "MB/s", "GB/s")
        var value = bytesPerSec
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) { value /= 1024; unit++ }
        return if (unit == 0) String.format(Locale.US, "%.0f %s", value, units[unit])
            else String.format(Locale.US, "%.1f %s", value, units[unit])
    }

    private fun formatEta(seconds: Long): String {
        val s = max(0, seconds)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
            else String.format(Locale.US, "%d:%02d", m, sec)
    }
}
