package io.github.adamstottdev.webscreensaver

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.github.adamstottdev.updater.AppUpdater

/**
 * The app's only screen: choose the page and how it's shown. Everything works with a TV remote.
 *
 * Typing a long address with a remote is slow, so every setting can also be sent from a
 * computer with adb. See the README for the full list.
 *
 *   adb shell am start -n io.github.adamstottdev.webscreensaver/.SettingsActivity --es url "https://example.com"
 */
class SettingsActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var urlInput: EditText
    private lateinit var refreshRow: Button
    private lateinit var zoomRow: Button
    private lateinit var brightRow: Button
    private lateinit var interactiveRow: Button
    private lateinit var desktopRow: Button
    private lateinit var autoUpdateRow: Button
    private lateinit var betaRow: Button
    private lateinit var versionText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        applyIntent(intent)
        setContentView(buildLayout())
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        applyIntent(intent)
        urlInput.setText(prefs.url)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        AppUpdater.showIfAvailable(this)
    }

    override fun onPause() {
        saveUrl(quiet = true)
        super.onPause()
    }

    // ---- Layout -------------------------------------------------------------------------------

    private fun buildLayout(): View {
        val pad = dp(48)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, dp(32), pad, pad)
        }

        column.addView(text(getString(R.string.app_name), 30f, Color.WHITE))
        column.addView(text("Shows a web page as your TV's screensaver.", 16f, MUTED).apply {
            setPadding(0, dp(4), 0, dp(24))
        })

        column.addView(heading("Web address"))
        urlInput = EditText(this).apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_DONE
            hint = "https://example.com"
            setTextColor(Color.WHITE)
            setHintTextColor(MUTED)
            setText(prefs.url)
            setOnEditorActionListener { _, actionId, event ->
                val done = actionId == EditorInfo.IME_ACTION_DONE ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP)
                if (done) saveUrl(quiet = false)
                false
            }
        }
        column.addView(urlInput)
        column.addView(note("If the page needs a password or key, preview it once and sign in; the screensaver remembers it."))

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, 0)
        }
        val save = button("Save") { saveUrl(quiet = false) }
        buttons.addView(save)
        buttons.addView(button("Preview") {
            if (saveUrl(quiet = false)) startActivity(Intent(this, PreviewActivity::class.java))
        })
        column.addView(buttons)

        column.addView(heading("Display"))
        refreshRow = row {
            prefs.refreshMinutes = next(Prefs.REFRESH_CHOICES, prefs.refreshMinutes)
            refresh()
        }
        column.addView(refreshRow)
        zoomRow = row {
            prefs.zoom = next(Prefs.ZOOM_CHOICES, prefs.zoom)
            refresh()
        }
        column.addView(zoomRow)
        brightRow = row {
            prefs.keepBright = !prefs.keepBright
            refresh()
        }
        column.addView(brightRow)
        interactiveRow = row {
            prefs.interactive = !prefs.interactive
            refresh()
        }
        column.addView(interactiveRow)
        column.addView(note("When on, the remote moves around the page and Back closes the screensaver."))
        desktopRow = row {
            prefs.desktopMode = !prefs.desktopMode
            refresh()
        }
        column.addView(desktopRow)

        column.addView(heading("Screensaver"))
        column.addView(row("Use as the screensaver") { openScreensaverSettings() })
        column.addView(row("Clear website data") { confirmClearData() })
        column.addView(note("Signs out of every site and removes saved data and cached files."))

        column.addView(heading("Updates"))
        column.addView(row("Check for updates") { AppUpdater.checkNow(this) })
        autoUpdateRow = row {
            AppUpdater.setAutoCheckEnabled(this, !AppUpdater.isAutoCheckEnabled(this))
            refresh()
        }
        column.addView(autoUpdateRow)
        betaRow = row {
            AppUpdater.setBetaEnabled(this, !AppUpdater.isBetaEnabled(this))
            refresh()
        }
        column.addView(betaRow)
        versionText = note("")
        column.addView(versionText)

        save.requestFocus()
        return ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            isFillViewport = true
            fitsSystemWindows = true
            addView(column)
        }
    }

    private fun refresh() {
        if (!::refreshRow.isInitialized) return
        refreshRow.text = "Reload the page: ${refreshLabel(prefs.refreshMinutes)}"
        zoomRow.text = "Page zoom: ${if (prefs.zoom == 0) "Fit to screen" else "${prefs.zoom}%"}"
        brightRow.text = "Screen brightness: ${if (prefs.keepBright) "Full" else "Let the TV dim it"}"
        interactiveRow.text = "Use the remote in the page: ${onOff(prefs.interactive)}"
        desktopRow.text = "Desktop version of sites: ${onOff(prefs.desktopMode)}"
        autoUpdateRow.text = "Check for updates automatically: ${onOff(AppUpdater.isAutoCheckEnabled(this))}"
        betaRow.text = "Get beta versions: ${onOff(AppUpdater.isBetaEnabled(this))}"
        val checked = AppUpdater.lastCheckTime(this)
        val last = if (checked == 0L) "never" else DateUtils.getRelativeTimeSpanString(checked).toString().lowercase()
        versionText.text = "Version ${AppUpdater.installedVersion(this)}. Last checked for updates: $last."
    }

    // ---- Actions ------------------------------------------------------------------------------

    /** Saves the typed address. Returns false if it isn't a web address. */
    private fun saveUrl(quiet: Boolean): Boolean {
        if (!::urlInput.isInitialized) return false
        val typed = urlInput.text.toString()
        if (typed.isBlank()) {
            if (!quiet) toast("Type a web address first")
            return false
        }
        val url = Prefs.normaliseUrl(typed)
        if (url == null) {
            if (!quiet) toast("That isn't a web address")
            return false
        }
        val changed = url != prefs.url
        prefs.url = url
        if (urlInput.text.toString() != url) urlInput.setText(url)
        if (!quiet && changed) toast("Saved")
        return true
    }

    private fun openScreensaverSettings() {
        val dream = Intent(Settings.ACTION_DREAM_SETTINGS)
        if (dream.resolveActivity(packageManager) != null) {
            try {
                startActivity(dream)
                return
            } catch (_: Exception) {
                // Some TVs list the screen but don't let apps open it.
            }
        }
        // Google TV removed the screensaver menu, so the only way is one adb command.
        val component = ComponentName(this, WebDreamService::class.java).flattenToShortString()
        AlertDialog.Builder(this)
            .setTitle("Use as the screensaver")
            .setMessage(
                "This TV has no menu for choosing a screensaver. From a computer, run:\n\n" +
                    "adb shell settings put secure screensaver_components $component\n\n" +
                    "The README on GitHub explains how to connect adb to your TV.",
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun confirmClearData() {
        AlertDialog.Builder(this)
            .setTitle("Clear website data?")
            .setMessage("You'll need to sign in to the page again.")
            .setPositiveButton("Clear") { _, _ ->
                WebPage.clearWebsiteData(this)
                toast("Website data cleared")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /** Settings sent with adb, such as --es url "https://..." --ei refresh_minutes 60. */
    private fun applyIntent(intent: Intent?) {
        val extras = intent?.extras ?: return
        var changed = false
        extras.getString(Prefs.KEY_URL)?.let { raw ->
            val url = Prefs.normaliseUrl(raw)
            if (url != null) {
                prefs.url = url
                changed = true
            } else {
                toast("Ignored the address: it isn't a web address")
            }
        }
        if (extras.containsKey(Prefs.KEY_REFRESH)) {
            prefs.refreshMinutes = extras.getInt(Prefs.KEY_REFRESH).coerceIn(0, 7 * 24 * 60)
            changed = true
        }
        if (extras.containsKey(Prefs.KEY_ZOOM)) {
            prefs.zoom = extras.getInt(Prefs.KEY_ZOOM).let { if (it <= 0) 0 else it.coerceIn(25, 400) }
            changed = true
        }
        if (extras.containsKey(Prefs.KEY_BRIGHT)) {
            prefs.keepBright = extras.getBoolean(Prefs.KEY_BRIGHT)
            changed = true
        }
        if (extras.containsKey(Prefs.KEY_INTERACTIVE)) {
            prefs.interactive = extras.getBoolean(Prefs.KEY_INTERACTIVE)
            changed = true
        }
        if (extras.containsKey(Prefs.KEY_DESKTOP)) {
            prefs.desktopMode = extras.getBoolean(Prefs.KEY_DESKTOP)
            changed = true
        }
        if (changed) toast("Settings updated")
    }

    // ---- Small helpers ------------------------------------------------------------------------

    private fun next(choices: IntArray, current: Int): Int {
        val i = choices.indexOf(current)
        return choices[(i + 1) % choices.size]
    }

    private fun refreshLabel(minutes: Int) = when {
        minutes == 0 -> "Never"
        minutes < 60 -> "Every $minutes minutes"
        minutes == 60 -> "Every hour"
        minutes % 1440 == 0 && minutes > 1440 -> "Every ${minutes / 1440} days"
        minutes == 1440 -> "Once a day"
        minutes % 60 == 0 -> "Every ${minutes / 60} hours"
        else -> "Every $minutes minutes"
    }

    private fun onOff(on: Boolean) = if (on) "On" else "Off"

    private fun text(value: String, sizeSp: Float, color: Int) = TextView(this).apply {
        text = value
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    }

    private fun heading(value: String) = text(value, 20f, ACCENT).apply {
        setPadding(0, dp(28), 0, dp(8))
    }

    private fun note(value: String) = text(value, 14f, MUTED).apply {
        setPadding(dp(4), dp(2), 0, dp(10))
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun row(label: String = "", onClick: () -> Unit) = button(label, onClick).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int) = Math.round(v * resources.displayMetrics.density)

    private companion object {
        val MUTED = Color.parseColor("#8B93A7")
        val ACCENT = Color.parseColor("#7CC4FF")
    }
}
