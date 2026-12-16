package io.github.lozza.tellygrid

import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.lozza.tellygrid.data.PlaybackTarget
import io.github.lozza.tellygrid.data.ProviderId
import io.github.lozza.tellygrid.data.SampleGuideRepository
import io.github.lozza.tellygrid.data.ChannelCatalog
import io.github.lozza.tellygrid.data.GuideCategory
import io.github.lozza.tellygrid.data.GuideSettings
import io.github.lozza.tellygrid.data.Programme
import io.github.lozza.tellygrid.data.mergeGuideSchedules
import io.github.lozza.tellygrid.data.mergeProviderSelections
import io.github.lozza.tellygrid.data.forGuideSettings
import io.github.lozza.tellygrid.data.searchGuide
import io.github.lozza.tellygrid.data.searchResultTimelineStart
import io.github.lozza.tellygrid.data.GuideReminder
import io.github.lozza.tellygrid.data.encodeReminder
import io.github.lozza.tellygrid.data.decodeReminder
import io.github.lozza.tellygrid.data.sameProgramme
import io.github.lozza.tellygrid.data.timelineStartForGuideDate
import io.github.lozza.tellygrid.data.sevenDayGuideDates
import java.time.Instant

class PlaybackSafetyTest {
    @Test
    fun `legacy provider migration imports missing choices without replacing new choices`() {
        val migrated = mergeProviderSelections(
            existing = mapOf(ProviderId.VTM_GO to "retail.vtmgo"),
            legacy = mapOf(
                ProviderId.VTM_GO to "old.vtmgo",
                ProviderId.VRT_MAX to "legacy.vrtmax",
            ),
        )

        assertEquals("retail.vtmgo", migrated[ProviderId.VTM_GO])
        assertEquals("legacy.vrtmax", migrated[ProviderId.VRT_MAX])
    }

    @Test
    fun `provider filter combines safely with the visible guide`() {
        val vtmGoOnly = SampleGuideRepository().channels().forGuideSettings(
            GuideSettings(providerFilter = ProviderId.VTM_GO),
        )

        assertEquals(listOf("vtm"), vtmGoOnly.map { it.id })
    }

    @Test
    fun `guide search groups current upcoming and later results without ended listings`() {
        val now = Instant.parse("2026-09-05T12:00:00Z")
        val channel = SampleGuideRepository(java.time.Clock.fixed(now, java.time.ZoneOffset.UTC)).channels().first()
        val results = searchGuide(listOf(channel), "vtm", now)

        assertEquals(listOf("On now", "Starting soon"), results.map { it.section.label })
        assertEquals("Familie", results.first().results.single().programme.title)
        assertEquals("VTM Nieuws", results.last().results.single().programme.title)
    }

    @Test
    fun `search result returns the grid to its containing half hour`() {
        val programme = Programme(
            id = "example",
            title = "Example",
            synopsis = "",
            startsAt = Instant.parse("2026-09-05T12:47:00Z"),
            endsAt = Instant.parse("2026-09-05T13:47:00Z"),
        )

        assertEquals(Instant.parse("2026-09-05T12:30:00Z").toEpochMilli(), searchResultTimelineStart(programme))
    }

    @Test
    fun `guide date starts at local midnight across UK daylight saving changes`() {
        val zone = java.time.ZoneId.of("Europe/London")

        assertEquals(
            Instant.parse("2026-03-29T00:00:00Z"),
            timelineStartForGuideDate(java.time.LocalDate.parse("2026-03-29"), zone),
        )
        assertEquals(
            Instant.parse("2026-10-24T23:00:00Z"),
            timelineStartForGuideDate(java.time.LocalDate.parse("2026-10-25"), zone),
        )
    }

    @Test
    fun `disabled provider rows are excluded without changing saved choices`() {
        val settings = GuideSettings(disabledProviderIds = setOf(ProviderId.VTM_GO))
        val visible = SampleGuideRepository().channels().forGuideSettings(settings)

        assertTrue(visible.none { (it.playback as? PlaybackTarget.ProviderHandoff)?.provider?.id == ProviderId.VTM_GO })
        assertEquals(setOf(ProviderId.VTM_GO), settings.disabledProviderIds)
    }

    @Test
    fun `guide date strip always offers three consecutive local dates across DST`() {
        val zone = java.time.ZoneId.of("Europe/London")
        val start = java.time.LocalDate.parse("2026-10-25")

        val dates = sevenDayGuideDates(emptyList(), zone, start)

        assertEquals(3, dates.size)
        assertEquals(start, dates.first())
        assertEquals(start.plusDays(2), dates.last())
        assertEquals(
            Instant.parse("2026-10-24T23:00:00Z"),
            timelineStartForGuideDate(dates.first(), zone),
        )
    }

    @Test
    fun `reminder persistence format has a stable round trip and rejects corrupt values`() {
        val reminder = GuideReminder(
            "bbc-one",
            "bbc-one-2026-09-05T12:00",
            1_788_603_200_000L,
            "BBC One",
            "A title with tabs\tand punctuation",
        )

        assertEquals(reminder, decodeReminder(encodeReminder(reminder)))
        assertNull(decodeReminder("not-a-reminder"))
        assertNull(decodeReminder("bbc-one\tshow\tnot-a-time"))
    }

    @Test
    fun `old reminder records can still match refreshed programme metadata`() {
        val oldRecord = decodeReminder("bbc-one\tshow\t1788603200000")!!
        val refreshed = GuideReminder("bbc-one", "show", 1_788_603_200_000L, "BBC One", "The Show")

        assertTrue(oldRecord.sameProgramme(refreshed))
    }

    @Test
    fun `bundled schedule fills a new row missing from the hosted guide`() {
        val bundledChannel = SampleGuideRepository().channels().first()
        val placeholder = Programme(
            id = "${bundledChannel.id}-listings-unavailable",
            title = "Listings unavailable",
            synopsis = "",
            startsAt = Instant.EPOCH,
            endsAt = Instant.MAX,
        )
        val merged = mergeGuideSchedules(
            primary = listOf(bundledChannel.copy(programmes = listOf(placeholder))),
            bundledFallback = listOf(bundledChannel),
        )

        assertEquals(bundledChannel.programmes, merged.single().programmes)
    }

    @Test
    fun `sample broadcaster channels never claim direct playback rights`() {
        val broadcasterIds = setOf(ProviderId.VRT_MAX, ProviderId.VTM_GO, ProviderId.PLAY)

        SampleGuideRepository().channels().forEach { channel ->
            val handoff = channel.playback as? PlaybackTarget.ProviderHandoff
            assertTrue("${channel.name} must hand off to its provider app", handoff != null)
            assertTrue(handoff!!.provider.id in broadcasterIds)
        }
    }

    @Test
    fun `catalog always hands off to an authorised provider app`() {
        ChannelCatalog.channels.forEach { channel ->
            assertTrue(channel.provider.id != ProviderId.OWNED_STREAM)
        }
    }

    @Test
    fun `catalogue keeps a unique stable ID separately from upstream XMLTV ID`() {
        assertEquals(ChannelCatalog.channels.size, ChannelCatalog.byId.size)
        ChannelCatalog.channels.forEach { channel ->
            assertEquals(channel, ChannelCatalog.byId.getValue(channel.id))
            assertTrue(channel.xmlTvId.isNotBlank())
        }
    }

    @Test
    fun `every advertised category filter has catalogue rows`() {
        GuideCategory.values().forEach { category ->
            assertTrue(
                "$category filter must contain at least one channel",
                ChannelCatalog.channels.any { it.category == category },
            )
        }
    }

}
