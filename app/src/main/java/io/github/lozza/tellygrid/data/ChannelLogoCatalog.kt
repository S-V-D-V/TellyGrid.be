package io.github.lozza.tellygrid.data

/**
 * Channel icons from open-epg.com's Belgian guide, bundled by scripts/update-channel-logos.py.
 * The rights to these logos are not cleared. The UI has a typographic fallback for channels
 * without a logo here.
 */
object ChannelLogoCatalog {
    private val logos = mapOf(
        "vtm" to "https://images.open-epg.com/252.png",
        "vrt1" to "https://images.open-epg.com/245.png",
        "play" to "https://images.open-epg.com/173.png",
        "vrt-canvas" to "https://images.open-epg.com/246.png",
        "vtm2" to "https://images.open-epg.com/248.png",
        "play-fictie" to "https://images.open-epg.com/174.png",
        "vtm3" to "https://images.open-epg.com/249.png",
        "vtm4" to "https://images.open-epg.com/250.png",
        "play-actie" to "https://images.open-epg.com/170.png",
        "ketnet" to "https://images.open-epg.com/110.png",
        "play-crime" to "https://images.open-epg.com/172.png",
        "play-reality" to "https://images.open-epg.com/171.png",
        "vtm-gold" to "https://images.open-epg.com/x36.png",
    )

    fun logoFor(channelId: String): String? =
        logos[channelId]?.let { "asset:///channel-logos/$channelId.png" }
}
