package io.github.adamstottdev.webscreensaver

import android.content.Context
import android.content.SharedPreferences

/** The screensaver's settings. */
class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("screensaver", Context.MODE_PRIVATE)

    /** The page to show. Empty until the user chooses one. */
    var url: String
        get() = prefs.getString(KEY_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_URL, value).apply()

    /** Reload the page this often, in minutes. 0 means never. */
    var refreshMinutes: Int
        get() = prefs.getInt(KEY_REFRESH, 0)
        set(value) = prefs.edit().putInt(KEY_REFRESH, value).apply()

    /** Page zoom in percent of normal size. 0 means fit the page to the screen. */
    var zoom: Int
        get() = prefs.getInt(KEY_ZOOM, 0)
        set(value) = prefs.edit().putInt(KEY_ZOOM, value).apply()

    /** Keep the screen at full brightness. Off lets the TV dim it, which is kinder to OLED screens. */
    var keepBright: Boolean
        get() = prefs.getBoolean(KEY_BRIGHT, true)
        set(value) = prefs.edit().putBoolean(KEY_BRIGHT, value).apply()

    /** Let the remote move around and click in the page. Back then closes the screensaver. */
    var interactive: Boolean
        get() = prefs.getBoolean(KEY_INTERACTIVE, false)
        set(value) = prefs.edit().putBoolean(KEY_INTERACTIVE, value).apply()

    /** Ask sites for their desktop version instead of the mobile one. */
    var desktopMode: Boolean
        get() = prefs.getBoolean(KEY_DESKTOP, false)
        set(value) = prefs.edit().putBoolean(KEY_DESKTOP, value).apply()

    companion object {
        const val KEY_URL = "url"
        const val KEY_REFRESH = "refresh_minutes"
        const val KEY_ZOOM = "zoom"
        const val KEY_BRIGHT = "keep_bright"
        const val KEY_INTERACTIVE = "interactive"
        const val KEY_DESKTOP = "desktop_mode"

        val REFRESH_CHOICES = intArrayOf(0, 5, 15, 30, 60, 180, 360, 720, 1440)
        val ZOOM_CHOICES = intArrayOf(0, 50, 67, 75, 90, 100, 110, 125, 150, 175, 200)

        /**
         * Tidies a typed address: adds https:// when there's no scheme. Returns null for
         * anything that isn't an http or https address.
         */
        fun normaliseUrl(input: String): String? {
            val text = input.trim()
            if (text.isEmpty()) return null
            val withScheme = if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(text)) text else "https://$text"
            val uri = android.net.Uri.parse(withScheme)
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") return null
            if (uri.host.isNullOrEmpty()) return null
            return withScheme
        }
    }
}
