package be.svdv.tvgids.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView
import be.svdv.tvgids.R
import be.svdv.tvgids.TvHubApp
import be.svdv.tvgids.model.SourceType
import be.svdv.tvgids.ui.Ui.dp

/**
 * First launch. The Flemish channels are already a source, so this page says so and goes on to the
 * guide; adding other sources stays possible here and later under Bronnen.
 */
class OnboardingActivity : Activity() {
    private val repo get() = (application as TvHubApp).repo
    private val buttons = LinkedHashMap<SourceType, TextView>()
    private val labels = linkedMapOf(
        SourceType.M3U to "Een M3U-afspeellijst toevoegen",
        SourceType.XMLTV to "Een XMLTV-gids toevoegen",
        SourceType.DISPATCHARR to "Dispatcharr koppelen",
        SourceType.HDHOMERUN to "Een HDHomeRun-tuner zoeken",
        SourceType.APPS to "Streaming-apps kiezen",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = Ui.vertical(this, 16).apply { setPadding(dp(96), dp(56), dp(96), dp(40)) }
        col.addView(Ui.text(this, "Welkom bij de " + getString(R.string.app_name), 34f, bold = true))
        col.addView(Ui.text(this, "De 13 Vlaamse zenders staan klaar. OK op een zender opent VRT MAX, VTM GO of Play; die apps moeten dus op deze tv staan.", 18f, Ui.DIM, lines = 0))
        val done = Ui.button(this, "Naar de gids") { finishSetup() }
        col.addView(done, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = dp(12) })
        col.addView(Ui.text(this, "Andere bronnen zijn niet nodig. Je kunt ze hier of later onder Bronnen toevoegen. Gebruik alleen afspeellijsten en diensten waar je recht op hebt.", 16f, Ui.DIM, lines = 0).apply { setPadding(0, dp(24), 0, 0) })
        val list = Ui.vertical(this, 10)
        labels.forEach { (t, l) ->
            val b = Ui.button(this, l) { startActivityForResult(SourceEditorActivity.intent(this, t, 0), 1) }
            b.gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            buttons[t] = b
            list.addView(b, Ui.lp(dp(520), Ui.WRAP))
        }
        col.addView(list)
        setContentView(ScrollView(this).apply { setBackgroundColor(Ui.BG); addView(col) })
        done.requestFocus()
        doneButton = done
    }

    private var doneButton: TextView? = null

    @Deprecated("Activity result API needs androidx.activity; the platform call is enough here")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val t = data?.getStringExtra(SourceEditorActivity.EXTRA_TYPE)?.let { SourceType.valueOf(it) } ?: return
        buttons[t]?.let { it.text = "✓  " + labels[t]; it.setTextColor(Ui.OK) }
        doneButton?.requestFocus()
    }

    @Deprecated("Back is handled here so skipping setup still marks it done")
    override fun onBackPressed() { finishSetup() }

    private fun finishSetup() {
        repo.prefs.onboarded = true
        repo.load()
        finish()
    }
}
