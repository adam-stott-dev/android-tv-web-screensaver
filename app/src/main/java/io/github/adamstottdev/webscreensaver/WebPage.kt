package io.github.adamstottdev.webscreensaver

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

/**
 * A full-screen web page that retries when it can't load, reloads on a timer if asked, and
 * recovers if the browser engine crashes. Used by both the screensaver and the preview.
 */
@SuppressLint("ViewConstructor")
class WebPage(context: Context, private val interactive: Boolean) : FrameLayout(context) {
    private val prefs = Prefs(context)
    private val handler = Handler(Looper.getMainLooper())
    private var web: WebView? = null
    private var url: String = ""

    private val retry = Runnable { web?.loadUrl(url) }
    private val refresh = object : Runnable {
        override fun run() {
            web?.reload()
            scheduleRefresh()
        }
    }

    init {
        setBackgroundColor(Color.BLACK)
        start()
    }

    private fun start() {
        url = prefs.url
        val view = createWebView()
        web = view
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        if (interactive) view.requestFocus()
        if (url.isEmpty()) {
            view.loadDataWithBaseURL(null, NO_URL_PAGE, "text/html", "utf-8", null)
        } else {
            view.loadUrl(url)
            scheduleRefresh()
        }
    }

    private fun scheduleRefresh() {
        handler.removeCallbacks(refresh)
        val minutes = prefs.refreshMinutes
        if (minutes > 0) handler.postDelayed(refresh, minutes * 60_000L)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        val view = WebView(context)
        view.setBackgroundColor(Color.BLACK)
        view.isFocusable = interactive
        view.isFocusableInTouchMode = interactive
        view.isVerticalScrollBarEnabled = false
        view.isHorizontalScrollBarEnabled = false
        @Suppress("DEPRECATION")
        view.systemUiVisibility = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

        val s = view.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.cacheMode = WebSettings.LOAD_NO_CACHE
        s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        s.useWideViewPort = true
        val zoom = prefs.zoom
        if (zoom > 0) {
            s.loadWithOverviewMode = false
            view.setInitialScale(Math.round(zoom * resources.displayMetrics.density))
        } else {
            s.loadWithOverviewMode = true
        }
        if (prefs.desktopMode) s.userAgentString = desktopUserAgent(s.userAgentString)

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(view, false)
        }

        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(v: WebView, loadedUrl: String?) {
                // Keep logins across restarts of the screensaver.
                CookieManager.getInstance().flush()
            }

            override fun onReceivedError(v: WebView, request: WebResourceRequest, error: WebResourceError) {
                // Wi-Fi may not be up yet when the screensaver starts; try again shortly.
                if (request.isForMainFrame) retryLater()
            }

            override fun onReceivedHttpError(v: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame && response.statusCode >= 500) retryLater()
            }

            override fun onRenderProcessGone(v: WebView, detail: RenderProcessGoneDetail): Boolean {
                // The page's engine crashed or was killed for memory. Start again with a new one.
                if (v === web) {
                    stop()
                    handler.post { if (isAttachedToWindow) start() }
                }
                return true
            }
        }
        return view
    }

    private fun retryLater() {
        handler.removeCallbacks(retry)
        handler.postDelayed(retry, RETRY_DELAY_MS)
    }

    private fun stop() {
        handler.removeCallbacksAndMessages(null)
        val view = web ?: return
        web = null
        removeView(view)
        view.stopLoading()
        view.destroy()
    }

    /** Call when the screen goes away. */
    fun destroy() = stop()

    companion object {
        private const val RETRY_DELAY_MS = 30_000L

        private val NO_URL_PAGE = """
            <html><body style="background:#000;color:#ccd;font:28px sans-serif;display:flex;
            align-items:center;justify-content:center;height:90vh;text-align:center">
            <div>No web page chosen yet.<br>Open <b>Web Screensaver</b> from your apps to choose one.</div>
            </body></html>
        """.trimIndent()

        /** The same browser, described as desktop Chrome on Linux. */
        fun desktopUserAgent(default: String): String {
            val chrome = Regex("Chrome/[0-9.]+").find(default)?.value ?: "Chrome/120.0.0.0"
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Safari/537.36"
        }

        /** Removes cookies, saved logins and cached files for every site. */
        fun clearWebsiteData(context: Context) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            WebView(context).apply {
                clearCache(true)
                destroy()
            }
        }
    }
}
