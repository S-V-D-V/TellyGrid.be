package be.svdv.tvgids.player

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import be.svdv.tvgids.model.Channel
import be.svdv.tvgids.source.Apps
import be.svdv.tvgids.util.Log

/**
 * Carries out [Playback.OpenApp] on the TV. A link goes only to its own app, and only when that
 * app declares it can open it, so a wrong link falls through to the next step instead of a browser.
 */
object AppLauncher {
    /** False when no installed app could open [ch]; the owner is then told which app to install. */
    fun open(activity: Activity, ch: Channel, steps: List<AppStep>): Boolean {
        val pm = activity.packageManager
        for (step in steps) {
            val intent = when (step) {
                is AppStep.Link -> Intent(Intent.ACTION_VIEW, Uri.parse(step.uri)).setPackage(step.pkg)
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).takeIf { it.resolveActivity(pm) != null }
                is AppStep.Home -> Apps.launchIntent(activity, step.pkg)
            } ?: continue
            try {
                activity.startActivity(intent)
                Log.i("${ch.name}: opened ${step.pkg} with ${if (step is AppStep.Link) "its link" else "its start screen"}")
                return true
            } catch (e: ActivityNotFoundException) {
                Log.w("${ch.name}: ${step.pkg} did not start", e)
            } catch (e: SecurityException) {
                Log.w("${ch.name}: ${step.pkg} refused to start", e)
            }
        }
        val app = steps.firstOrNull()?.let { Apps.label(activity, it.pkg) } ?: "de app"
        Log.i("${ch.name}: no app could open it")
        Toast.makeText(activity, "Installeer $app om ${ch.name} te kijken", Toast.LENGTH_LONG).show()
        return false
    }
}
