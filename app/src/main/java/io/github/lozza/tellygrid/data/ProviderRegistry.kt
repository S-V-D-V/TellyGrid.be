package io.github.lozza.tellygrid.data

object ProviderRegistry {
    val vrtMax = ProviderApp(
        id = ProviderId.VRT_MAX,
        displayName = "VRT MAX",
        packageCandidates = listOf("be.vrt.vrtnu"),
        discoveryTerms = listOf("vrt", "vrt max", "vrtnu"),
        discoveryUris = listOf("https://www.vrt.be/vrtmax/"),
    )
    val vtmGo = ProviderApp(
        id = ProviderId.VTM_GO,
        displayName = "VTM GO",
        packageCandidates = listOf("be.vmma.vtm.zenderapp"),
        discoveryTerms = listOf("vtm", "vtm go"),
        discoveryUris = listOf("https://www.vtmgo.be/vtmgo"),
    )

    /** "goplay" matches both package names; a bare "play" would also match Google Play's own apps. */
    val play = ProviderApp(
        id = ProviderId.PLAY,
        displayName = "Play",
        packageCandidates = listOf("be.goplay.app", "be.goplay.app.tv"),
        discoveryTerms = listOf("goplay"),
        discoveryUris = listOf("https://www.play.tv/"),
    )

    val all = listOf(vrtMax, vtmGo, play)
}
