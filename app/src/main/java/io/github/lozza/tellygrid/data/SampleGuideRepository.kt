package io.github.lozza.tellygrid.data

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/** Demo rows for when no guide can be loaded. They open their channels like real rows. */
class SampleGuideRepository(private val clock: Clock = Clock.systemUTC()) {
    fun channels(): List<GuideChannel> {
        val hour = Instant.now(clock).truncatedTo(ChronoUnit.HOURS)
        return listOf(
            channel("vtm", hour, "Familie", "VTM Nieuws"),
            channel("vrt1", hour, "Dagelijkse kost", "Het Journaal"),
            channel("play", hour, "Gert Late Night", "Blind getrouwd"),
            channel("vrt-canvas", hour, "Terzake", "De afspraak"),
            channel("ketnet", hour, "Karrewiet", "#LikeMe"),
        )
    }

    private fun channel(id: String, hour: Instant, nowTitle: String, nextTitle: String): GuideChannel {
        val catalog = ChannelCatalog.byId.getValue(id)
        val firstStart = hour.minus(30, ChronoUnit.MINUTES)
        val firstEnd = firstStart.plus(Duration.ofMinutes(60))
        return GuideChannel(
            id = id,
            number = catalog.number,
            name = catalog.displayName,
            providerLabel = catalog.providerLabel,
            accentArgb = catalog.accentArgb,
            logoUri = catalog.logoUri,
            category = catalog.category,
            playback = PlaybackTarget.ProviderHandoff(catalog.provider, catalog.channelUri),
            programmes = listOf(
                Programme("$id-now", nowTitle, "Illustrative guide data — connect a licensed EPG for production.", firstStart, firstEnd),
                Programme("$id-next", nextTitle, "Up next", firstEnd, firstEnd.plus(Duration.ofMinutes(60))),
            ),
        )
    }
}
