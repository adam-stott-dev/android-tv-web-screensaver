package io.github.adamstottdev.webscreensaver

import android.service.dreams.DreamService

/** The screensaver: shows the chosen web page full screen. */
class WebDreamService : DreamService() {
    private var page: WebPage? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val prefs = Prefs(this)
        // Not interactive: any button wakes the TV as usual. Interactive: Back does.
        isInteractive = prefs.interactive
        isFullscreen = true
        isScreenBright = prefs.keepBright
        page = WebPage(this, prefs.interactive).also { setContentView(it) }
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        isRunning = true
    }

    override fun onDreamingStopped() {
        isRunning = false
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        isRunning = false
        page?.destroy()
        page = null
        super.onDetachedFromWindow()
    }

    companion object {
        @Volatile
        var isRunning = false
            private set
    }
}
