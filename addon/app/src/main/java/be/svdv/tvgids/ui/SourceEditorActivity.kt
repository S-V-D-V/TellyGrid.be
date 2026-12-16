package be.svdv.tvgids.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import be.svdv.tvgids.TvHubApp
import be.svdv.tvgids.model.SourceConfig
import be.svdv.tvgids.model.SourceType
import be.svdv.tvgids.parse.M3uParser
import be.svdv.tvgids.source.Apps
import be.svdv.tvgids.source.HdHomeRun
import be.svdv.tvgids.source.Providers
import be.svdv.tvgids.ui.Ui.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Adds or edits one source. "Check" reads it once without saving, so typos show up before they reach the guide. */
class SourceEditorActivity : Activity() {
    private val scope = MainScope()
    private val repo get() = (application as TvHubApp).repo
    private lateinit var type: SourceType
    private var existing: SourceConfig? = null

    private lateinit var form: LinearLayout
    private lateinit var result: android.widget.TextView
    private val name by lazy { field("Naam", "") }
    private val url by lazy { field("", "", InputType.TYPE_TEXT_VARIATION_URI) }
    private val epg by lazy { field("Adres van de gids (XMLTV), niet verplicht", "", InputType.TYPE_TEXT_VARIATION_URI) }
    private val profile by lazy { field("Uitvoerprofiel, niet verplicht (leeg voor alle zenders)", "") }
    private val headerEpg by lazy { check("Ook de gids gebruiken die de afspeellijst in haar kop noemt (x-tvg-url)") }
    private val transcode by lazy { check("De tuner om H.264 vragen (alleen HDHomeRun EXTEND). Zet dit aan als zenders geluid maar geen beeld geven") }
    private val appChecks = LinkedHashMap<String, CheckBox>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        type = SourceType.valueOf(intent.getStringExtra(EXTRA_TYPE) ?: SourceType.M3U.name)
        val id = intent.getLongExtra(EXTRA_ID, 0)
        existing = repo.sources.value.firstOrNull { it.first.id == id }?.first

        form = Ui.vertical(this, 14).apply { setPadding(dp(64), dp(40), dp(64), dp(40)) }
        result = Ui.text(this, "", 16f, Ui.DIM, lines = 4)
        form.addView(Ui.text(this, SourcesScreen.typeLabel(type) + (if (existing == null) " toevoegen" else " bewerken"), 28f, bold = true))
        when (type) {
            SourceType.M3U -> {
                hint("Het adres van een M3U- of M3U8-afspeellijst die je mag gebruiken. Veel IPTV-diensten geven er een; ze wordt versleuteld op deze tv bewaard.")
                labelled("Adres van de afspeellijst", url, "http://192.168.1.10:8000/playlist.m3u")
                labelled("Naam", name, "Mijn afspeellijst"); add(epg); add(headerEpg)
            }
            SourceType.XMLTV -> {
                hint("Een XMLTV-gids (.xml of .xml.gz). Een programma hoort bij de zender met dezelfde tvg-id, of met dezelfde naam als de zender er geen heeft.")
                labelled("Adres van de gids", url, "http://192.168.1.10:8000/guide.xml")
                labelled("Naam", name, "Mijn gids")
            }
            SourceType.DISPATCHARR -> {
                hint("Het adres van je Dispatcharr-server, zoals je het in een browser opent. Deze app leest er /output/m3u en /output/epg. Krijg je \"weigert de toegang\", laat dan het netwerk van deze tv toe in de M3U/EPG-netwerkinstellingen van Dispatcharr.")
                labelled("Adres van de server", url, "http://192.168.1.10:9191")
                labelled("Naam", name, "Dispatcharr"); add(profile)
            }
            SourceType.HDHOMERUN -> {
                hint("HDHomeRun-tuners worden op het lokale netwerk gezocht. De gids komt niet van de onlinedienst van SiliconDust; voeg een XMLTV-gids toe voor de programma's.")
                val found = Ui.vertical(this, 8)
                add(Ui.button(this, "Netwerk doorzoeken") { scan(found) })
                add(found)
                labelled("Adres van de tuner", url, "192.168.1.50")
                labelled("Naam", name, "Antenne"); add(transcode)
            }
            SourceType.APPS -> {
                hint("De apps die je kiest, staan als snelkoppeling op Start. Ze openen de app zelf; deze app kan hun zenders en gidsen niet lezen.")
                val picked = existing?.packages?.toSet()
                Apps.detected(this).forEach { appCheck(it.pkg, it.label, picked?.contains(it.pkg) ?: true) }
                if (appChecks.isEmpty()) hint("Geen van de live-tv-apps die deze app kent, is geïnstalleerd.")
                val more = Ui.vertical(this, 8)
                add(Ui.button(this, "Alle tv-apps tonen") {
                    Apps.allTvApps(this).filter { it.pkg !in appChecks }.forEach { appCheck(it.pkg, it.label, picked?.contains(it.pkg) == true, more) }
                })
                add(more)
                name.setText("Streaming-apps")
            }
        }
        existing?.let { e ->
            name.setText(e.name); url.setText(e.url); epg.setText(e.epgUrl); profile.setText(e.profile)
            headerEpg.isChecked = e.useHeaderEpg; transcode.isChecked = e.transcode
        } ?: run { headerEpg.isChecked = true }

        val buttons = Ui.horizontal(this, 16)
        buttons.addView(Ui.button(this, "Opslaan") { save() })
        if (type != SourceType.APPS) buttons.addView(Ui.button(this, "Controleren") { test() })
        buttons.addView(Ui.button(this, "Annuleren") { finish() })
        form.addView(buttons, Ui.lp(Ui.WRAP, Ui.WRAP).apply { topMargin = dp(10) })
        form.addView(result)

        setContentView(ScrollView(this).apply { setBackgroundColor(Ui.BG); addView(form) })
        (if (type == SourceType.APPS) appChecks.values.firstOrNull() else url)?.requestFocus()
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    private fun field(hint: String, value: String, variation: Int = 0) = EditText(this).apply {
        this.hint = hint; setText(value); setHintTextColor(0xFF6B7380.toInt()); setTextColor(Ui.TEXT); textSize = 18f
        isSingleLine = true
        inputType = InputType.TYPE_CLASS_TEXT or variation
        imeOptions = EditorInfo.IME_ACTION_NEXT or EditorInfo.IME_FLAG_NO_FULLSCREEN
        background = Ui.focusable(this@SourceEditorActivity, Ui.SURFACE, 10)
        setPadding(dp(18), dp(12), dp(18), dp(12))
        // An old "Check" result or error no longer applies once the text changes.
        addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { if (::result.isInitialized) result.text = "" }
        })
    }

    private fun check(label: String) = CheckBox(this).apply {
        text = label; setTextColor(Ui.TEXT); textSize = 17f
        background = Ui.focusable(this@SourceEditorActivity, 0x00000000, 10)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        buttonTintList = android.content.res.ColorStateList.valueOf(Ui.ACCENT)
    }

    private fun appCheck(pkg: String, label: String, on: Boolean, into: LinearLayout = form) {
        val c = check(label).apply { isChecked = on }
        appChecks[pkg] = c
        into.addView(c, if (into === form) form.childCount else into.childCount)
    }

    private fun add(v: View) = form.addView(v, Ui.lp(Ui.MATCH, Ui.WRAP))
    private fun hint(s: String) = form.addView(Ui.text(this, s, 16f, Ui.DIM, lines = 0))
    private fun labelled(label: String, f: EditText, example: String) {
        form.addView(Ui.text(this, label, 15f, Ui.DIM))
        f.hint = example
        add(f)
    }

    private fun scan(into: LinearLayout) {
        into.removeAllViews()
        into.addView(Ui.text(this, "Zoeken…", 16f, Ui.DIM))
        scope.launch {
            val devices = withContext(Dispatchers.IO) { runCatching { HdHomeRun.discover() }.getOrDefault(emptyList()) }
            into.removeAllViews()
            if (devices.isEmpty()) into.addView(Ui.text(this@SourceEditorActivity, "Geen tuner antwoordde. Kijk of hij op hetzelfde netwerk zit, of typ zijn adres hieronder.", 16f, Ui.ERROR, lines = 3))
            devices.forEach { d ->
                into.addView(Ui.button(this@SourceEditorActivity, "${d.name} ${d.model} · ${d.host} · ${d.tuners} tuners") {
                    url.setText(d.host)
                    if (name.text.isBlank()) name.setText(d.name)
                    result.text = "${d.host} gekozen. Sla op om hem toe te voegen."
                })
            }
            into.getChildAt(0)?.requestFocus()
        }
    }

    private fun build(): SourceConfig? {
        val u = url.text.toString().trim()
        val n = name.text.toString().trim().ifEmpty { defaultName() }
        val e = epg.text.toString().trim()
        when (type) {
            SourceType.M3U, SourceType.XMLTV, SourceType.DISPATCHARR -> if (!M3uParser.isHttp(u)) return fail("Vul een adres in dat begint met http:// of https://")
            SourceType.HDHOMERUN -> if (u.isEmpty() || u.contains(' ')) return fail("Vul het adres van de tuner in, of zoek hem")
            SourceType.APPS -> Unit
        }
        if (type == SourceType.M3U && e.isNotEmpty() && !M3uParser.isHttp(e)) return fail("Het adres van de gids moet beginnen met http:// of https://")
        return (existing ?: SourceConfig(type = type, name = n)).copy(
            name = n, url = u, epgUrl = e, profile = profile.text.toString().trim(),
            useHeaderEpg = headerEpg.isChecked, transcode = transcode.isChecked,
            packages = appChecks.filterValues { it.isChecked }.keys.toList(),
        )
    }

    private fun defaultName() = when (type) {
        SourceType.M3U -> "Afspeellijst"; SourceType.XMLTV -> "Gids"; SourceType.DISPATCHARR -> "Dispatcharr"
        SourceType.HDHOMERUN -> "Antenne"; SourceType.APPS -> "Streaming-apps"
    }

    private fun fail(msg: String): SourceConfig? { result.setTextColor(Ui.ERROR); result.text = msg; return null }

    private fun save() {
        val s = build() ?: return
        repo.saveSource(s)
        setResult(RESULT_OK, Intent().putExtra(EXTRA_TYPE, type.name))
        finish()
    }

    private fun test() {
        val s = build() ?: return
        result.setTextColor(Ui.DIM); result.text = "Controleren…"
        scope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    if (type == SourceType.XMLTV) {
                        be.svdv.tvgids.data.Http.open(s.url, 256L * 1024 * 1024).use { input ->
                            val head = ByteArray(4096); val n = input.read(head)
                            val t = String(head, 0, maxOf(n, 0))
                            if (t.contains("<tv")) "XMLTV-gids gevonden. Sla op om hem te lezen." else throw java.io.IOException("Op dat adres staat geen XMLTV-gids")
                        }
                    } else {
                        val r = Providers.forType(type).load(s)
                        "${SourcesScreen.plural(r.channels.size, "zender")} gevonden" + (if (r.skipped > 0) ", ${r.skipped} overgeslagen" else "") +
                            (if (r.epgUrls.isNotEmpty()) ", met een gidsadres" else "") + ". Sla op om ze toe te voegen."
                    }
                } catch (e: Exception) { "!" + (be.svdv.tvgids.data.Http.friendly(e).message ?: "Kon het niet lezen") }
            }
            result.setTextColor(if (msg.startsWith("!")) Ui.ERROR else Ui.OK)
            result.text = msg.removePrefix("!")
        }
    }

    companion object {
        const val EXTRA_TYPE = "type"
        const val EXTRA_ID = "id"
        fun intent(c: Context, type: SourceType, id: Long) = Intent(c, SourceEditorActivity::class.java).putExtra(EXTRA_TYPE, type.name).putExtra(EXTRA_ID, id)
        fun start(c: Context, type: SourceType, id: Long) = c.startActivity(intent(c, type, id))
    }
}
