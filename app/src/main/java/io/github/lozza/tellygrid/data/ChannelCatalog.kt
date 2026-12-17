package io.github.lozza.tellygrid.data

data class CatalogChannel(
    /** Stable TellyGrid identity; never use a provider's mutable XMLTV id as state. */
    val id: String,
    val xmlTvId: String,
    /** Telenet channel number, the one Flemish viewers know. */
    val number: Int,
    val displayName: String,
    val providerLabel: String,
    val accentArgb: Long,
    val logoUri: String?,
    val provider: ProviderApp,
    val channelUri: String? = null,
    val category: GuideCategory = GuideCategory.ENTERTAINMENT,
)

object ChannelCatalog {
    private const val VRT = 0xFFFF4F8BL
    private const val VTM = 0xFFFF8A3DL
    private const val PLAY = 0xFF3DD6C4L

    private fun channel(
        id: String,
        xmlTvId: String,
        number: Int,
        name: String,
        accent: Long,
        provider: ProviderApp,
        channelUri: String? = null,
        category: GuideCategory = GuideCategory.ENTERTAINMENT,
    ) = CatalogChannel(
        id = id,
        xmlTvId = xmlTvId,
        number = number,
        displayName = name,
        providerLabel = provider.displayName,
        accentArgb = accent,
        logoUri = ChannelLogoCatalog.logoFor(id),
        provider = provider,
        channelUri = channelUri,
        category = category,
    )

    /**
     * VRT MAX's TV app claims www.vrt.be/vrtmax/livestream/ (measured in its APK). Play's TV app
     * claims www.goplay.be instead of www.play.tv, so these play.tv links probably open Play's home
     * screen: AppHandoffLauncher only sends a link to an app that claims it. A www.goplay.be live
     * link is still untested (docs/dev/toesteltest.md). VTM GO's live link format is unknown and
     * play.tv has no live page for Play Reality, so those channels open the app itself.
     */
    val channels = listOf(
        channel("vtm", "VTM.be", 1, "VTM", VTM, ProviderRegistry.vtmGo),
        channel("vrt1", "VRT1.be", 2, "VRT 1", VRT, ProviderRegistry.vrtMax, "https://www.vrt.be/vrtmax/livestream/video/vrt1/"),
        channel("play", "Play.be", 3, "Play", PLAY, ProviderRegistry.play, "https://www.play.tv/live-kijken/play"),
        channel("vrt-canvas", "CANVAS.be", 4, "VRT Canvas", VRT, ProviderRegistry.vrtMax, "https://www.vrt.be/vrtmax/livestream/video/vrt-canvas/", GuideCategory.DOCUMENTARY),
        channel("vtm2", "VTM2.be", 5, "VTM 2", VTM, ProviderRegistry.vtmGo),
        channel("play-fictie", "PlayFictie.be", 6, "Play Fictie", PLAY, ProviderRegistry.play, "https://www.play.tv/live-kijken/play-fictie"),
        channel("vtm3", "VTM3.be", 7, "VTM 3", VTM, ProviderRegistry.vtmGo),
        channel("vtm4", "VTM4.be", 9, "VTM 4", VTM, ProviderRegistry.vtmGo),
        channel("play-actie", "PlayActie.be", 11, "Play Actie", PLAY, ProviderRegistry.play, "https://www.play.tv/live-kijken/play-actie"),
        channel("ketnet", "Ketnet.be", 12, "Ketnet", VRT, ProviderRegistry.vrtMax, "https://www.vrt.be/vrtmax/livestream/video/ketnet/", GuideCategory.KIDS),
        channel("play-crime", "PlayCrime.be", 14, "Play Crime", PLAY, ProviderRegistry.play, "https://www.play.tv/live-kijken/play-crime"),
        channel("play-reality", "PlayReality.be", 21, "Play Reality", PLAY, ProviderRegistry.play),
        channel("vtm-gold", "VTMGold.be", 23, "VTM Gold", VTM, ProviderRegistry.vtmGo),
    )

    val byId = channels.associateBy { it.id }
    val byXmlTvId = channels.associateBy { it.xmlTvId }
}
