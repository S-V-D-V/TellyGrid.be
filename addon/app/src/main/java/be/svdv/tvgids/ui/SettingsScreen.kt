package be.svdv.tvgids.ui

import android.app.AlertDialog
import android.content.Intent
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import be.svdv.tvgids.BuildConfig
import be.svdv.tvgids.R
import be.svdv.tvgids.ui.Ui.dp

class SettingsScreen(host: MainActivity) : Screen(host) {
    private val list = Ui.vertical(ctx, 8)

    override val view: View = ScrollView(ctx).apply {
        clipChildren = false; clipToPadding = false
        isVerticalScrollBarEnabled = false
        val col = Ui.vertical(ctx, 18)
        col.addView(Ui.text(ctx, "Instellingen", 30f, bold = true))
        col.addView(list)
        addView(col, Ui.lp())
        build()
    }

    private fun build() {
        val p = repo.prefs
        list.removeAllViews()
        row("Dubbele zenders samenvoegen", if (p.mergeDuplicates) "Aan: zenders met dezelfde tvg-id uit verschillende bronnen staan er één keer, en hun streams en apps zijn elkaars reserve" else "Uit: elke bron houdt haar eigen kopie") {
            repo.setMerge(!p.mergeDuplicates); build()
        }
        row("Lengte van de gids", "${p.guideDays} dag${if (p.guideDays == 1) "" else "en"} programma's. Een langere gids neemt meer plaats in en leest trager") {
            p.guideDays = when (p.guideDays) { 1 -> 2; 2 -> 3; 3 -> 7; else -> 1 }; build()
            Toast.makeText(ctx, "Geldt vanaf de volgende vernieuwing", Toast.LENGTH_SHORT).show()
        }
        row("Vernieuwen bij het openen", if (p.refreshHours == 0) "Nooit vanzelf; gebruik Vernieuwen" else "Als de laatste vernieuwing ouder is dan ${p.refreshHours} uur. Niets draait op de achtergrond") {
            p.refreshHours = when (p.refreshHours) { 6 -> 12; 12 -> 24; 24 -> 0; else -> 6 }; build()
        }
        row("Een zender starten bij het openen",
            if (p.autoPlay) "Aan: de laatst bekeken zender, of het laagste nummer"
            else "Uit: de app opent op de gids") {
            p.autoPlay = !p.autoPlay; build()
        }
        row("Animaties", if (p.animations) "Aan" else "Uit: geen zoom bij focus en geen scrollbeweging, voor trage tv's") {
            p.animations = !p.animations; build()
        }
        row("Laatst bekeken wissen", "Maakt de rij Laatst bekeken leeg") {
            repo.clearRecents(); Toast.makeText(ctx, "Gewist", Toast.LENGTH_SHORT).show()
        }
        row("Welkomstscherm opnieuw", "Het scherm van de eerste start, om bronnen toe te voegen") {
            ctx.startActivity(Intent(ctx, OnboardingActivity::class.java))
        }
        row("Over deze app en licenties", "${ctx.getString(R.string.app_name)} ${BuildConfig.VERSION_NAME}, gebaseerd op TV Hub (MIT-licentie)") { about() }
    }

    private fun row(title: String, sub: String, onClick: () -> Unit) {
        val r = Ui.vertical(ctx, 4).apply {
            isFocusable = true; isClickable = true
            background = Ui.focusable(ctx)
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setOnClickListener {
                val idx = list.indexOfChild(this)
                onClick()
                list.getChildAt(idx)?.requestFocus()
            }
        }
        r.addView(Ui.text(ctx, title, 20f, bold = true))
        r.addView(Ui.text(ctx, sub, 15f, Ui.DIM, lines = 2))
        list.addView(r)
    }

    private fun about() {
        val text = ctx.assets.open("licenses.txt").bufferedReader().use { it.readText() }
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("${ctx.getString(R.string.app_name)} ${BuildConfig.VERSION_NAME}")
            .setView(ScrollView(ctx).apply {
                isFocusable = true
                addView(TextView(ctx).apply { this.text = text; setTextColor(Ui.TEXT); textSize = 14f; setPadding(dp(28), dp(8), dp(28), dp(8)) })
            })
            .setPositiveButton("Sluiten", null).show()
    }

    override fun focusFirst(): Boolean = list.getChildAt(0)?.requestFocus() ?: false
}
