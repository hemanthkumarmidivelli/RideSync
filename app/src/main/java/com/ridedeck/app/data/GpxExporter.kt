package com.ridedeck.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class GpxPoint(
    val lat: Double,
    val lon: Double,
    val timestampMs: Long,
)

object GpxBuilder {
    fun buildGpx(trackName: String, points: List<GpxPoint>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val escapedName = escapeXml(trackName.ifBlank { "RoadSync Ride" })
        return buildString(points.size * 96 + 256) {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<gpx version=\"1.1\" creator=\"RoadSync\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
            append("  <trk>\n")
            append("    <name>").append(escapedName).append("</name>\n")
            append("    <trkseg>\n")
            for (pt in points) {
                val iso = fmt.format(Date(pt.timestampMs))
                append(String.format(Locale.US, "      <trkpt lat=\"%.6f\" lon=\"%.6f\"><time>%s</time></trkpt>\n", pt.lat, pt.lon, iso))
            }
            append("    </trkseg>\n")
            append("  </trk>\n")
            append("</gpx>\n")
        }
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}

object GpxExporter {
    fun shareTripGpx(context: Context, tripId: String, title: String, points: List<GpxPoint>): Boolean {
        if (points.isEmpty()) return false
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeId = tripId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(dir, "roadsync_$safeId.gpx")
            file.writeText(GpxBuilder.buildGpx(title, points), Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/gpx+xml"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export GPX").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
