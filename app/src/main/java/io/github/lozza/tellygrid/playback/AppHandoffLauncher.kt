package io.github.lozza.tellygrid.playback

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.lozza.tellygrid.data.PlaybackTarget
import io.github.lozza.tellygrid.data.TvPublishedProgramme

sealed interface LaunchResult {
    data class Opened(val destination: String) : LaunchResult
    data class Failed(val message: String) : LaunchResult
}

class AppHandoffLauncher(private val context: Context) {
    private val discovery = TvAppDiscovery(context)

    /**
     * Selection is supplied from the immutable app state rather than read from a
     * second preference store. This keeps routing deterministic and testable.
     */
    fun launch(target: PlaybackTarget.ProviderHandoff, selectedPackage: String? = null): LaunchResult {
        val provider = target.provider

        val packages = buildList {
            selectedPackage?.let(::add)
            addAll(provider.packageCandidates)
            addAll(discovery.suggestedApps(provider).map { it.packageName })
        }.distinct()

        // Only send a channel link to an installed app that declares it can handle it.
        target.channelUri?.let { uri ->
            packages.forEach { packageName ->
                if (!discovery.canHandle(packageName, uri)) return@forEach
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                    setPackage(packageName)
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStart(intent)) return LaunchResult.Opened("${provider.displayName} live channel")
            }
        }

        // Fall back to the installed provider app. Never send the TV to an app store instead.
        packages.forEach { packageName ->
            context.packageManager.getLeanbackLaunchIntentForPackage(packageName)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (tryStart(intent)) return LaunchResult.Opened(provider.displayName)
            }
            context.packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (tryStart(intent)) return LaunchResult.Opened(provider.displayName)
            }
        }

        return LaunchResult.Failed("No ${provider.displayName} app is mapped. Open App setup to choose the preinstalled TV app.")
    }

    fun launch(app: InstalledTvApp): LaunchResult {
        val intent = context.packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: context.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: return LaunchResult.Failed("${app.label} cannot be opened on this TV")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(intent)) LaunchResult.Opened(app.label) else LaunchResult.Failed("Could not open ${app.label}")
    }

    /** Launch the provider-issued intent carried by an Android TV Home card. */
    fun launch(programme: TvPublishedProgramme): LaunchResult {
        val intent = runCatching { Intent.parseUri(programme.intentUri, Intent.URI_INTENT_SCHEME) }
            .getOrNull() ?: return LaunchResult.Failed("Invalid TV recommendation link")
        if (programme.packageName.isBlank() ||
            intent.component?.packageName?.let { it != programme.packageName } == true ||
            intent.`package`?.let { it != programme.packageName } == true ||
            intent.selector != null
        ) return LaunchResult.Failed("Recommendation does not target its provider app")
        intent.setPackage(programme.packageName)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(intent)) LaunchResult.Opened(programme.title)
        else LaunchResult.Failed("Could not open ${programme.title}")
    }

    private fun tryStart(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

}
