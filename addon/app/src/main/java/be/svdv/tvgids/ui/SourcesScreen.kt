package be.svdv.tvgids.ui

import android.app.AlertDialog
import android.view.View
import android.widget.ScrollView
import be.svdv.tvgids.model.SourceConfig
import be.svdv.tvgids.model.SourceStatus
import be.svdv.tvgids.model.SourceType
import be.svdv.tvgids.ui.Ui.dp

/** Every configured source with its last result, and the way to add, edit, refresh or remove one. */
class SourcesScreen(host: MainActivity) : Screen(host) {
    private val actions = Ui.horizontal(ctx, 16)
    private val list = Ui.vertical(ctx, 10)

    override val view: View = ScrollView(ctx).apply {
        clipChildren = false; clipToPadding = false
        isVerticalScrollBarEnabled = false
        val col = Ui.vertical(ctx, 18)
        col.addView(Ui.text(ctx, "Bronnen", 30f, bold = true))
        col.addView(Ui.text(ctx, "Elke bron is een keuze. Zenders met een app openen die app; zenders uit afspeellijsten, Dispatcharr en tuners spelen hier af.", 16f, Ui.DIM, lines = 2))
        actions.addView(Ui.button(ctx, "Bron toevoegen") { addDialog() })
        actions.addView(Ui.button(ctx, "Alles vernieuwen") { repo.refreshAll() })
        col.addView(actions)
        col.addView(list)
        addView(col, Ui.lp())
    }

    override fun onShow() {
        watch(repo.sources) { build(it) }
        watch(repo.refresh) { if (!it.running) repo.load() }
    }

    private fun build(sources: List<Pair<SourceConfig, SourceStatus>>) {
        val hadFocus = list.findFocus() != null
        list.removeAllViews()
        if (sources.isEmpty()) list.addView(Ui.text(ctx, "Nog geen bronnen.", 18f, Ui.DIM))
        sources.forEach { (s, st) ->
            val row = Ui.vertical(ctx, 4).apply {
                isFocusable = true; isClickable = true
                background = Ui.focusable(ctx)
                setPadding(dp(20), dp(14), dp(20), dp(14))
                setOnClickListener { actionsFor(s) }
            }
            row.addView(Ui.text(ctx, s.name + if (!s.enabled) "  (uit)" else "", 20f, if (s.enabled) Ui.TEXT else Ui.DIM, bold = true))
            row.addView(Ui.text(ctx, typeLabel(s.type), 14f, Ui.DIM))
            val line = when {
                !s.enabled -> "Uitgeschakeld"
                s.type == SourceType.APPS -> "${s.packages.size} app${if (s.packages.size == 1) "" else "s"}, als snelkoppeling"
                st.error != null -> st.error
                st.lastRefresh == 0L -> "Nog niet gelezen"
                s.type == SourceType.XMLTV -> "${plural(st.channelCount, "gidszender")} · gelezen ${Ui.dayTime(ctx, st.lastRefresh)}"
                else -> plural(st.channelCount, "zender") + (if (st.skipped > 0) " · ${plural(st.skipped, "regel")} overgeslagen (geen http, https of app, of versleuteld)" else "") + " · gelezen ${Ui.dayTime(ctx, st.lastRefresh)}"
            }
            row.addView(Ui.text(ctx, line, 15f, if (st.error != null && s.enabled) Ui.ERROR else Ui.DIM, lines = 2))
            list.addView(row)
        }
        if (hadFocus) list.getChildAt(0)?.requestFocus()
    }

    private fun actionsFor(s: SourceConfig) {
        val items = arrayOf(
            if (s.type == SourceType.APPS) "Apps kiezen" else "Bewerken",
            if (s.enabled) "Uitschakelen" else "Inschakelen",
            "Alle bronnen nu vernieuwen",
            "Verwijderen",
        )
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(s.name)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> SourceEditorActivity.start(ctx, s.type, s.id)
                    1 -> repo.saveSource(s.copy(enabled = !s.enabled))
                    2 -> repo.refreshAll()
                    3 -> AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                        .setTitle("${s.name} verwijderen?")
                        .setMessage("De zenders ervan verdwijnen uit de gids. Favorieten van zenders die geen andere bron heeft, blijven bewaard voor als je de bron opnieuw toevoegt.")
                        .setPositiveButton("Verwijderen") { _, _ -> repo.deleteSource(s.id) }
                        .setNegativeButton("Annuleren", null).show()
                }
            }.show()
    }

    private fun addDialog() {
        val types = SourceType.entries
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Bron toevoegen")
            .setItems(types.map { typeLabel(it) }.toTypedArray()) { _, i -> SourceEditorActivity.start(ctx, types[i], 0) }
            .show()
    }

    override fun focusFirst(): Boolean = actions.getChildAt(0)?.requestFocus() ?: false

    companion object {
        fun plural(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"

        fun typeLabel(t: SourceType) = when (t) {
            SourceType.M3U -> "M3U-afspeellijst"
            SourceType.XMLTV -> "XMLTV-gids"
            SourceType.DISPATCHARR -> "Dispatcharr"
            SourceType.HDHOMERUN -> "HDHomeRun-tuner (antenne of kabel)"
            SourceType.APPS -> "Streaming-apps (snelkoppelingen)"
        }
    }
}
