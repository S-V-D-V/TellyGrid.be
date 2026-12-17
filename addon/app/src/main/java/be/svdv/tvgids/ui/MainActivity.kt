package be.svdv.tvgids.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import be.svdv.tvgids.R
import be.svdv.tvgids.TvHubApp
import be.svdv.tvgids.model.Channel
import be.svdv.tvgids.player.AppLauncher
import be.svdv.tvgids.player.Playback
import be.svdv.tvgids.player.PlayerActivity
import be.svdv.tvgids.ui.Ui.dp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The hub's window: a navigation rail on the left and one page beside it. Moving focus along the
 * rail switches the page; Right enters it; Back returns to the rail, and Back on the rail leaves.
 */
class MainActivity : Activity() {
    val scope = MainScope()
    val repo get() = (application as TvHubApp).repo

    enum class Page(val label: String) { HOME("Start"), LIVE("Zenders"), GUIDE("Gids"), FAVORITES("Favorieten"), SOURCES("Bronnen"), SETTINGS("Instellingen") }

    private lateinit var rail: LinearLayout
    private lateinit var content: FrameLayout
    private lateinit var status: TextView
    private val navItems = LinkedHashMap<Page, TextView>()
    private val screens = HashMap<Page, Screen>()
    private var current: Page? = null
    /**
     * Between leaving this window and getting it back, Android may hand focus to the first rail
     * item (when the view that had it was rebuilt meanwhile). That must not switch the page.
     */
    private var restoring = false
    /** "Een zender starten bij het openen" has already fired for this launch. */
    private var autoPlayed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { setBackgroundColor(Ui.BG) }

        val rail = Ui.vertical(this, 6).apply {
            setPadding(dp(20), dp(28), dp(12), dp(20))
            setBackgroundColor(0xFF0F1216.toInt())
        }
        rail.addView(Ui.text(this, getString(R.string.app_name), 24f, bold = true, lines = 2).apply { setPadding(dp(12), 0, 0, dp(18)) })
        Page.entries.forEach { p ->
            val item = Ui.text(this, p.label, 19f, Ui.DIM, bold = true).apply {
                isFocusable = true; isClickable = true
                background = Ui.focusable(this@MainActivity, 0x00000000, 22, Ui.SURFACE)
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setOnFocusChangeListener { _, has -> if (has && !restoring) show(p); refreshNavColors() }
                setOnClickListener { focusContent() }
                // Right always enters the page at its first control, not whatever sits nearest.
                setOnKeyListener { _, code, e -> code == KeyEvent.KEYCODE_DPAD_RIGHT && e.action == KeyEvent.ACTION_DOWN && focusContent() }
                id = View.generateViewId()
            }
            navItems[p] = item
            rail.addView(item, Ui.lp(Ui.MATCH, Ui.WRAP))
        }
        // The rail ends at both ends instead of wandering into the page.
        navItems.values.first().let { it.nextFocusUpId = it.id }
        navItems.values.last().let { it.nextFocusDownId = it.id }
        rail.addView(View(this), Ui.lp(Ui.MATCH, 0, 1f))
        status = Ui.text(this, "", 13f, Ui.DIM, lines = 3).apply { setPadding(dp(12), 0, dp(4), 0) }
        rail.addView(status, Ui.lp(Ui.MATCH, Ui.WRAP))
        root.addView(rail, LinearLayout.LayoutParams(dp(210), Ui.MATCH))
        this.rail = rail

        content = FrameLayout(this).apply { setPadding(dp(24), dp(28), dp(32), dp(20)) }
        root.addView(content, LinearLayout.LayoutParams(0, Ui.MATCH, 1f))
        setContentView(root)
        // The guide is the point of the app, so it gets the whole width: the rail folds away while
        // focus is in the guide, and Left from its edge or Back brings it back (onKeyDown).
        root.viewTreeObserver.addOnGlobalFocusChangeListener { _, now ->
            rail.visibility = if (current == Page.GUIDE && now != null && isInContent(now)) View.GONE else View.VISIBLE
        }

        scope.launch {
            repo.refresh.collect { st ->
                status.text = st.message
                status.setTextColor(if (!st.running && st.errors > 0) Ui.ERROR else Ui.DIM)
            }
        }

        // The guide is what this app is for, so it opens there; CleanYourTV's card starts it with no extras.
        val start = intent.getStringExtra(EXTRA_PAGE)?.let { runCatching { Page.valueOf(it) }.getOrNull() } ?: Page.GUIDE
        navItems.getValue(start).requestFocus()
        show(start)

        // The Flemish channel list is a source from the first launch on, so refresh before setup too.
        repo.refreshIfStale()
        if (!repo.prefs.onboarded) startActivity(Intent(this, OnboardingActivity::class.java))
        else {
            // savedInstanceState == null: a fresh launch, not Android rebuilding the window, so
            // coming back from the player with Back leaves you on the hub instead of looping.
            // An explicit page (EXTRA_PAGE) means the caller asked for that screen, so opening the
            // player over it would throw the request away.
            val askedForPage = intent.hasExtra(EXTRA_PAGE)
            if (savedInstanceState == null && !askedForPage && repo.prefs.autoPlay) autoPlayWhenReady()
        }
    }

    override fun onResume() {
        super.onResume()
        current?.let { screens[it]?.onShow() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || !restoring) return
        content.post {
            restoring = false
            val f = currentFocus
            val cur = current ?: return@post
            if (f == null || (navItems.values.any { it === f } && f !== navItems[cur])) focusRail()
        }
    }

    override fun onPause() {
        restoring = true
        current?.let { screens[it]?.onHide() }
        super.onPause()
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    fun show(p: Page) {
        if (current == p) return
        current?.let { screens[it]?.onHide() }
        current = p
        val s = screens.getOrPut(p) {
            when (p) {
                Page.HOME -> HomeScreen(this)
                Page.LIVE -> ChannelsScreen(this, favoritesOnly = false)
                Page.GUIDE -> GuideScreen(this)
                Page.FAVORITES -> ChannelsScreen(this, favoritesOnly = true)
                Page.SOURCES -> SourcesScreen(this)
                Page.SETTINGS -> SettingsScreen(this)
            }
        }
        content.removeAllViews()
        // A margin inside the page where focused controls can grow (scaleOnFocus) without being cut.
        s.view.setPadding(dp(8), s.view.paddingTop, dp(8), s.view.paddingBottom)
        (s.view as? android.view.ViewGroup)?.clipToPadding = false
        content.addView(s.view, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        // The rail item to the left of the page is the current one, so Left from the page returns to it.
        s.view.nextFocusLeftId = navItems.getValue(p).id
        navItems.values.forEach { it.nextFocusRightId = View.NO_ID }
        s.onShow()
        refreshNavColors()
    }

    private fun refreshNavColors() {
        navItems.forEach { (p, v) ->
            v.isSelected = p == current && !v.isFocused
            v.setTextColor(if (p == current || v.isFocused) Ui.TEXT else Ui.DIM)
        }
    }

    fun focusContent(): Boolean = current?.let { screens[it]?.focusFirst() } ?: false

    fun go(p: Page) { navItems.getValue(p).requestFocus(); show(p); content.post { focusContent() } }

    /**
     * Start the player once the channels are in: the last channel watched, or the first of the list,
     * which ChannelMerger has already ordered by channel number. Waits rather than giving up, because
     * on a cold start the channels are still being read from the database.
     */
    private fun autoPlayWhenReady() {
        scope.launch {
            val all = repo.channels.first { it.isNotEmpty() }
            if (autoPlayed || isFinishing || isDestroyed) return@launch
            autoPlayed = true
            val last = repo.recents().firstOrNull()
            val index = last?.let { l -> all.indexOfFirst { it.key == l.key } }?.takeIf { it >= 0 } ?: 0
            play(all, index)
        }
    }

    /** OK on a channel: open its app, or play it. Every page goes through here. */
    fun play(list: List<Channel>, index: Int) {
        when (val p = Playback.choose(list, index)) {
            is Playback.OpenApp -> if (AppLauncher.open(this, list[index], p.steps)) repo.addRecent(list[index].key)
            is Playback.Player -> PlayerActivity.start(this, p.queue, p.index)
            null -> Unit
        }
    }

    private fun focusRail() {
        rail.visibility = View.VISIBLE
        current?.let { navItems.getValue(it).requestFocus() }
    }

    private fun isInContent(v: View): Boolean {
        var p: android.view.ViewParent? = v.parent
        while (p != null) { if (p === content) return true; p = p.parent }
        return false
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Left at the page's edge with the rail folded away: open the rail on the current item.
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && rail.visibility != View.VISIBLE) {
            val focus = currentFocus
            if (focus == null || android.view.FocusFinder.getInstance().findNextFocus(content, focus, View.FOCUS_LEFT) == null) {
                focusRail(); return true
            }
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            val focus = currentFocus
            if (focus != null && navItems.values.none { it === focus }) { focusRail(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    companion object {
        const val EXTRA_PAGE = "page"
    }
}

/** Gravity helper for one-off centred text. */
internal fun TextView.centered(): TextView = apply { gravity = Gravity.CENTER }
