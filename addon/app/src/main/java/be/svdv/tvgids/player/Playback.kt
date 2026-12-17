package be.svdv.tvgids.player

import be.svdv.tvgids.model.Channel
import be.svdv.tvgids.model.StreamRef
import be.svdv.tvgids.parse.M3uParser

/** What OK on a channel does. [Playback.choose] is the one place that decides it. */
sealed interface Playback {
    /** Open the channel in another app: try [steps] in order, the first that resolves wins. */
    data class OpenApp(val steps: List<AppStep>) : Playback

    /** Play in the Media3 player. [queue] holds only channels the player plays, so zapping never lands on an app channel. */
    data class Player(val queue: List<Channel>, val index: Int) : Playback

    companion object {
        /**
         * An app channel always opens an app, even when another source also gives it a stream:
         * the official app is how these channels are watched.
         */
        fun choose(list: List<Channel>, index: Int): Playback? {
            val ch = list.getOrNull(index) ?: return null
            if (ch.opensApp) return OpenApp(appSteps(ch.streams))
            val queue = list.filterNot { it.opensApp }
            return Player(queue, queue.indexOfFirst { it.key == ch.key })
        }

        /**
         * Every app's link first, in stream order, so a link into the channel wins over a start
         * screen; then the start screen of each app, in the same order.
         */
        fun appSteps(streams: List<StreamRef>): List<AppStep> {
            val links: List<AppStep> = streams.mapNotNull { s ->
                s.app?.takeUnless { s.url.startsWith(M3uParser.APP_HOME, ignoreCase = true) }?.let { AppStep.Link(it, s.url) }
            }
            val homes = streams.mapNotNull { it.app }.distinct().map { AppStep.Home(it) }
            return links + homes
        }
    }
}

sealed interface AppStep {
    val pkg: String

    /** ACTION_VIEW of [uri], sent to [pkg] only. */
    data class Link(override val pkg: String, val uri: String) : AppStep

    /** The app's own start screen. */
    data class Home(override val pkg: String) : AppStep
}
