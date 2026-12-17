package io.github.lozza.tellygrid

import io.github.lozza.tellygrid.data.ChannelCatalog
import io.github.lozza.tellygrid.data.GuideChannel
import io.github.lozza.tellygrid.data.GuideFilter
import io.github.lozza.tellygrid.data.GuideSettings
import io.github.lozza.tellygrid.data.ProviderId
import io.github.lozza.tellygrid.data.ProviderRegistry
import io.github.lozza.tellygrid.data.XmlTvGuideParser
import io.github.lozza.tellygrid.data.forGuideSettings
import io.github.lozza.tellygrid.data.hasUsableListings
import io.github.lozza.tellygrid.playback.InstalledTvApp
import io.github.lozza.tellygrid.playback.recognises
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory

/** Unit tests run in app/, so repository files are one level up. */
class FlandersGuideTest {
    private val fixtureNow = Instant.parse("2026-12-16T19:00:00Z")

    private fun parseFixture(): List<GuideChannel> =
        javaClass.getResourceAsStream("/open-epg-fragment.xml")!!.use { XmlTvGuideParser().parse(it, fixtureNow) }

    private fun GuideChannel.hasListings() = programmes.any { !it.id.endsWith("-listings-unavailable") }

    @Test
    fun `catalogue and epg channel list name the same open-epg channels`() {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("../epg/flanders.channels.xml"))
        val nodes = document.getElementsByTagName("channel")
        val listed = (0 until nodes.length).associate { index ->
            val node = nodes.item(index)
            node.attributes.getNamedItem("id").nodeValue to node.textContent
        }

        assertEquals(nodes.length, listed.size)
        assertEquals(listed, ChannelCatalog.channels.associate { it.xmlTvId to it.displayName })
    }

    @Test
    fun `parser turns an open-epg fragment into all 13 channels with programmes`() {
        val guide = parseFixture()

        assertEquals(ChannelCatalog.channels.map { it.id }, guide.map { it.id })
        assertEquals(13, guide.size)
        guide.forEach { channel -> assertTrue("${channel.name} has no programmes", channel.hasListings()) }
        val onAir = guide.associate { it.id to it.programmes.first().title }
        assertEquals("Switch BV's", onAir["vrt1"])
        assertEquals("Het Weer", onAir["vtm"])
        assertEquals("De Tafel van Gert", onAir["play"])
    }

    @Test
    fun `parser keeps a full two-day schedule of short programmes`() {
        val xmlTvTime = DateTimeFormatter.ofPattern("yyyyMMddHHmmss Z").withZone(ZoneOffset.UTC)
        val programmes = (0 until 288).joinToString("\n") { index ->
            val start = fixtureNow.plus(Duration.ofMinutes(10L * index))
            val stop = start.plus(Duration.ofMinutes(10))
            """<programme start="${xmlTvTime.format(start)}" stop="${xmlTvTime.format(stop)}" channel="Ketnet.be"><title>Item $index</title></programme>"""
        }
        val guide = XmlTvGuideParser().parse("<tv>$programmes</tv>".byteInputStream(), fixtureNow)
        val ketnet = guide.single { it.id == "ketnet" }

        assertEquals(288, ketnet.programmes.size)
        assertEquals(fixtureNow.plus(Duration.ofDays(2)), ketnet.programmes.last().endsAt)
    }

    @Test
    fun `VRT and Play channels link to their verified site and VTM channels open the app`() {
        val verifiedHost = mapOf(ProviderId.VRT_MAX to "www.vrt.be", ProviderId.PLAY to "www.play.tv")
        ChannelCatalog.channels.forEach { channel ->
            val link = channel.channelUri?.let(::URI)
            when (channel.provider.id) {
                // vtmgo.be publishes no assetlinks.json, so a VTM GO channel opens the app itself.
                ProviderId.VTM_GO -> assertNull("${channel.displayName} must open VTM GO itself", link)
                else -> if (link != null) {
                    assertEquals("${channel.displayName} link scheme", "https", link.scheme)
                    assertEquals("${channel.displayName} link host", verifiedHost[channel.provider.id], link.host)
                }
            }
        }
        // play.tv has no live page for Play Reality (HTTP 404). Every other VRT and Play channel has one.
        val withoutLink = ChannelCatalog.channels.filter { it.provider.id != ProviderId.VTM_GO && it.channelUri == null }
        assertEquals(listOf("play-reality"), withoutLink.map { it.id })
    }

    @Test
    fun `every channel has its own number`() {
        val duplicates = ChannelCatalog.channels.groupingBy { it.number }.eachCount().filterValues { it > 1 }

        assertEquals(emptyMap<Int, Int>(), duplicates)
    }

    @Test
    fun `broadcaster and category filters each show their channels`() {
        val guide = parseFixture()
        fun shown(filter: GuideFilter) = guide.forGuideSettings(GuideSettings(filter = filter)).map { it.id }.toSet()

        assertEquals(setOf("vrt1", "vrt-canvas", "ketnet"), shown(GuideFilter.VRT))
        assertEquals(setOf("vtm", "vtm2", "vtm3", "vtm4", "vtm-gold"), shown(GuideFilter.VTM))
        assertEquals(setOf("play", "play-fictie", "play-actie", "play-reality", "play-crime"), shown(GuideFilter.PLAY))
        // Favourites and TiviMate depend on the viewer. Every other filter must find channels.
        GuideFilter.values().filter { it != GuideFilter.FAVOURITES && it != GuideFilter.TIVIMATE }.forEach { filter ->
            assertTrue("$filter shows no channels", shown(filter).isNotEmpty())
        }
    }

    @Test
    fun `each provider recognises its own app and not Google Play's apps`() {
        val vrtMax = InstalledTvApp("be.vrt.vrtnu", "VRT MAX")
        val vtmGo = InstalledTvApp("be.vmma.vtm.zenderapp", "VTM GO")
        val play = InstalledTvApp("be.goplay.app.tv", "Play")
        val installed = listOf(
            vrtMax,
            vtmGo,
            play,
            InstalledTvApp("com.android.vending", "Google Play Store"),
            InstalledTvApp("com.google.android.play.games", "Google Play Games"),
            InstalledTvApp("com.google.android.videos", "Google Play Movies & TV"),
        )

        assertEquals(listOf(vrtMax), installed.filter { ProviderRegistry.vrtMax.recognises(it) })
        assertEquals(listOf(vtmGo), installed.filter { ProviderRegistry.vtmGo.recognises(it) })
        assertEquals(listOf(play), installed.filter { ProviderRegistry.play.recognises(it) })
    }

    @Test
    fun `a feed counts as usable when two of VRT 1, VTM and Play have programmes`() {
        val guide = parseFixture()
        fun without(vararg ids: String) = guide.map { if (it.id in ids) it.copy(programmes = emptyList()) else it }

        assertTrue(hasUsableListings(without("vtm")))
        assertFalse(hasUsableListings(without("vtm", "play")))
    }

    @Test
    fun `bundled guide snapshot has programmes for every channel`() {
        val guide = File("src/main/assets/flanders-guide.xml").inputStream()
            .use { XmlTvGuideParser().parse(it, Instant.EPOCH) }

        guide.forEach { channel -> assertTrue("${channel.name} has no programmes", channel.hasListings()) }
    }

    @Test
    fun `every channel logo the app uses is a bundled PNG`() {
        val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        ChannelCatalog.channels.mapNotNull { it.logoUri }.forEach { logo ->
            val file = File("src/main/assets/" + logo.removePrefix("asset:///"))
            assertTrue("$logo is not bundled", file.isFile)
            assertArrayEquals("$logo is not a PNG", pngSignature, file.readBytes().copyOf(8))
        }
    }
}
