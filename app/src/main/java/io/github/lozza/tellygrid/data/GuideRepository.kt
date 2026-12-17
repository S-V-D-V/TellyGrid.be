package io.github.lozza.tellygrid.data

import android.content.Context
import io.github.lozza.tellygrid.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class GuideLoadResult(
    val channels: List<GuideChannel>,
    val status: String,
)

class GuideRepository(private val context: Context) {
    private val parser = XmlTvGuideParser()
    private val cacheFile = File(context.filesDir, "flanders-guide.xml")
    private val demoFallback by lazy { SampleGuideRepository().channels() }

    fun load(): GuideLoadResult {
        val bundled by lazy { context.assets.open("flanders-guide.xml").use(parser::parse) }
        val now = System.currentTimeMillis()
        val cachedFresh = cacheFile.exists() && now - cacheFile.lastModified() < 30 * 60 * 1000L
        val cachedResult = if (cachedFresh) {
            runCatching { cacheFile.inputStream().use(parser::parse) }.getOrNull()
                ?.takeIf(::hasUsableListings)
                ?.let { channels ->
                    GuideLoadResult(
                        mergeGuideSchedules(channels, bundled, demoFallback),
                        "Saved listings",
                    )
                }
        } else null
        return if (BuildConfig.EPG_URL.isNotBlank()) {
            cachedResult ?: runCatching { download(BuildConfig.EPG_URL) }.getOrNull()?.let { bytes ->
                val channels = bytes.inputStream().use(parser::parse)
                if (hasUsableListings(channels)) {
                    cacheFile.writeBytes(bytes)
                    GuideLoadResult(
                        mergeGuideSchedules(channels, bundled, demoFallback),
                        "Live listings",
                    )
                } else {
                    null
                }
            }
        } else {
            null
        } ?: if (cacheFile.exists()) {
            runCatching { cacheFile.inputStream().use(parser::parse) }.getOrNull()?.let { channels ->
                if (hasUsableListings(channels)) {
                    GuideLoadResult(
                        mergeGuideSchedules(channels, bundled, demoFallback),
                        "Saved listings — refresh unavailable",
                    )
                } else {
                    null
                }
            }
        } else {
            null
        } ?: if (hasUsableListings(bundled)) {
            GuideLoadResult(
                mergeGuideSchedules(bundled, emptyList(), demoFallback),
                "Listings bundled with this build",
            )
        } else {
            // An APK can outlive its two-day snapshot. Keep the guide usable with
            // relative demo rows rather than rendering a full page of dead
            // "Listings unavailable" placeholders.
            GuideLoadResult(
            SampleGuideRepository().channels(),
            "Listings unavailable — showing demo data",
            )
        }
    }

    private fun download(feedUrl: String): ByteArray {
        val connection = URL(feedUrl).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/xml, text/xml")
            check(connection.responseCode in 200..299) { "EPG server returned ${connection.responseCode}" }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * A feed is only usable when at least two of the main channels (VRT 1, VTM, Play) have
 * real programmes. Listings for a few side channels must not make a broken feed look healthy.
 */
internal fun hasUsableListings(channels: List<GuideChannel>): Boolean {
    val coreIds = setOf("vrt1", "vtm", "play")
    return channels.count { channel ->
        channel.id in coreIds && channel.programmes.any { !it.id.endsWith("-listings-unavailable") }
    } >= 2
}

/** Keeps a fresh hosted feed authoritative while filling newly-added rows from the APK. */
internal fun mergeGuideSchedules(
    primary: List<GuideChannel>,
    bundledFallback: List<GuideChannel>,
    demoFallback: List<GuideChannel> = emptyList(),
): List<GuideChannel> {
    val bundledById = bundledFallback.associateBy { it.id }
    val demoById = demoFallback.associateBy { it.id }
    return primary.map { channel ->
        val hasListings = channel.programmes.any { !it.id.endsWith("-listings-unavailable") }
        val bundled = bundledById[channel.id]
        val bundledHasListings = bundled?.programmes?.any { !it.id.endsWith("-listings-unavailable") } == true
        val demo = demoById[channel.id]
        val demoHasListings = demo?.programmes?.any { !it.id.endsWith("-listings-unavailable") } == true
        when {
            hasListings -> channel
            bundledHasListings -> channel.copy(programmes = bundled!!.programmes)
            demoHasListings -> channel.copy(programmes = demo!!.programmes)
            else -> channel
        }
    }
}
