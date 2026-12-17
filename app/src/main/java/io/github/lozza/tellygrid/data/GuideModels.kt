package io.github.lozza.tellygrid.data

import java.time.Instant

enum class ProviderId { VRT_MAX, VTM_GO, PLAY, OWNED_STREAM }

/** A stable, user-facing grouping. It is never derived from an external XMLTV name. */
enum class GuideCategory {
    ENTERTAINMENT,
    KIDS,
    DOCUMENTARY,
}

data class ProviderApp(
    val id: ProviderId,
    val displayName: String,
    val packageCandidates: List<String>,
    val discoveryTerms: List<String>,
    val discoveryUris: List<String>,
)

sealed interface PlaybackTarget {
    /**
     * Use only for media the app owner is contractually allowed to distribute.
     * A manifest URL being technically reachable is not permission to restream it.
     */
    data class LicensedStream(
        val streamUri: String,
        val drmLicenseUri: String? = null,
    ) : PlaybackTarget

    /**
     * `channelUri` only goes to an installed provider app that declares it can open it;
     * otherwise the app opens at its home screen. Null where the provider has no such link.
     */
    data class ProviderHandoff(
        val provider: ProviderApp,
        val channelUri: String? = null,
    ) : PlaybackTarget

    /** A channel row published by an installed app (e.g. TiviMate); opens via the app's own intent. */
    data class PublishedChannel(
        val programme: TvPublishedProgramme,
        val appLabel: String,
    ) : PlaybackTarget

    data class Unavailable(val reason: String) : PlaybackTarget
}

data class Programme(
    val id: String,
    val title: String,
    val synopsis: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val imageUri: String? = null,
    val episodeLabel: String? = null,
)

data class GuideChannel(
    val id: String,
    val number: Int,
    val name: String,
    val providerLabel: String,
    val accentArgb: Long,
    val logoUri: String? = null,
    val category: GuideCategory = GuideCategory.ENTERTAINMENT,
    val playback: PlaybackTarget,
    val programmes: List<Programme>,
)

fun GuideChannel.providerId(): ProviderId? = (playback as? PlaybackTarget.ProviderHandoff)?.provider?.id
