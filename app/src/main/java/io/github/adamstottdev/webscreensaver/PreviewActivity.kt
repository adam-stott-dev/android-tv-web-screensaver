package io.github.adamstottdev.webscreensaver

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager

/** Shows the page as the screensaver will. Back closes it. */
class PreviewActivity : Activity() {
    private var page: WebPage? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        page = WebPage(this, Prefs(this).interactive).also { setContentView(it) }
    }

    override fun onDestroy() {
        page?.destroy()
        page = null
        super.onDestroy()
    }
}
