package be.svdv.tvgids

import be.svdv.tvgids.model.Channel
import be.svdv.tvgids.model.StreamRef
import be.svdv.tvgids.parse.ChannelMerger
import be.svdv.tvgids.parse.M3uParser
import be.svdv.tvgids.player.AppStep.Home
import be.svdv.tvgids.player.AppStep.Link
import be.svdv.tvgids.player.Playback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackTest {
    private fun stream(url: String, app: String? = null) = StreamRef(url, null, null, "Test", app)
    private fun channel(key: String, vararg streams: StreamRef) = Channel(key, key, null, null, null, emptyList(), streams.toList())

    private val news = channel("news", stream("http://h/news.m3u8"))
    private val vrt1 = channel("vrt1", stream("https://www.vrt.be/vrtmax/livestream/video/vrt1/", "be.vrt.vrtnu"))
    private val sport = channel("sport", stream("http://h/sport.ts"))

    @Test fun appChannelOpensTheAppAndNeverThePlayer() {
        assertEquals(
            Playback.OpenApp(listOf(Link("be.vrt.vrtnu", "https://www.vrt.be/vrtmax/livestream/video/vrt1/"), Home("be.vrt.vrtnu"))),
            Playback.choose(listOf(news, vrt1, sport), 1),
        )
    }

    @Test fun playerQueueLeavesAppChannelsOutSoZappingCannotReachThem() {
        assertEquals(Playback.Player(listOf(news, sport), 0), Playback.choose(listOf(news, vrt1, sport), 0))
        assertEquals(Playback.Player(listOf(news, sport), 1), Playback.choose(listOf(news, vrt1, sport), 2))
    }

    @Test fun channelWithAnAppAndAStreamOpensTheApp() {
        val merged = channel("vrt1", stream("http://iptv/vrt1.m3u8"), stream("https://www.vrt.be/vrtmax/livestream/video/vrt1/", "be.vrt.vrtnu"))
        assertEquals(
            Playback.OpenApp(listOf(Link("be.vrt.vrtnu", "https://www.vrt.be/vrtmax/livestream/video/vrt1/"), Home("be.vrt.vrtnu"))),
            Playback.choose(listOf(merged), 0),
        )
    }

    @Test fun appHomeAddressOpensOnlyTheStartScreen() {
        val vtm = channel("vtm", stream("app://be.vmma.vtm.zenderapp", "be.vmma.vtm.zenderapp"))
        assertEquals(Playback.OpenApp(listOf(Home("be.vmma.vtm.zenderapp"))), Playback.choose(listOf(vtm), 0))
    }

    @Test fun noChannelAtThatPosition() {
        assertNull(Playback.choose(emptyList(), 0))
    }

    @Test fun everyLinkIsTriedBeforeAnyStartScreen() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="Play.be" tvg-chno="3" tvg-app="be.goplay.app.tv",Play
            https://www.goplay.be/live-kijken/play4
            #EXTINF:-1 tvg-id="Play.be" tvg-chno="3" tvg-app="be.goplay.app",Play
            https://www.play.tv/live-kijken/play
        """.trimIndent()
        val channels = ChannelMerger.merge(M3uParser.parse(m3u.reader().buffered(), 1, "Vlaanderen").channels, true)
        assertEquals(1, channels.size)
        assertEquals(
            Playback.OpenApp(listOf(
                Link("be.goplay.app.tv", "https://www.goplay.be/live-kijken/play4"),
                Link("be.goplay.app", "https://www.play.tv/live-kijken/play"),
                Home("be.goplay.app.tv"),
                Home("be.goplay.app"),
            )),
            Playback.choose(channels, 0),
        )
    }
}
