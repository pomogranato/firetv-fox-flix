package com.pomogranato.firetvfox

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast

const val TAG = "FFX"
private const val HOME_URL = "https://www.netflix.com"
private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64; rv:127.0) Gecko/20100101 Firefox/127.0"

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var cursor: CursorView
    private lateinit var root: FrameLayout
    private var cursorMode = true
    private lateinit var adBlocker: AdBlocker

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val hosts = assets.open("blocklist.txt").bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .toSet()
        adBlocker = AdBlocker(hosts)
        Log.i(TAG, "ADBLOCK_ENABLED ${adBlocker.hosts.size} hosts")

        webView = WebView(this)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            userAgentString = DESKTOP_UA
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            loadWithOverviewMode = true
            useWideViewPort = true
        }
        webView.webViewClient = KioskWebViewClient(adBlocker)

        cursor = CursorView(this)
        root = FrameLayout(this)
        root.addView(
            webView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(cursor, FrameLayout.LayoutParams(CURSOR_SIZE, CURSOR_SIZE))
        setContentView(root)
        root.post {
            cursor.translationX = root.width / 2f - CURSOR_SIZE / 2f
            cursor.translationY = root.height / 2f - CURSOR_SIZE / 2f
        }

        Log.i(TAG, "PAGE_STARTED $HOME_URL")
        webView.loadUrl(HOME_URL)

        if (!intent.getBooleanExtra("skipUpdater", false)) {
            Updater.checkForUpdate(this, BuildConfig.VERSION_NAME)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
                webView.goBack()
                return true
            }
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    handleKey(event.keyCode)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleKey(keyCode: Int) {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val stepX = (resources.displayMetrics.widthPixels / 40).coerceAtLeast(12)
                val stepY = (resources.displayMetrics.heightPixels / 30).coerceAtLeast(12)
                if (cursorMode) {
                    when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> cursor.translationY -= stepY
                        KeyEvent.KEYCODE_DPAD_DOWN -> cursor.translationY += stepY
                        KeyEvent.KEYCODE_DPAD_LEFT -> cursor.translationX -= stepX
                        KeyEvent.KEYCODE_DPAD_RIGHT -> cursor.translationX += stepX
                    }
                    cursor.translationX = cursor.translationX.coerceIn(0f, (root.width - CURSOR_SIZE).coerceAtLeast(0).toFloat())
                    cursor.translationY = cursor.translationY.coerceIn(0f, (root.height - CURSOR_SIZE).coerceAtLeast(0).toFloat())
                } else {
                    when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> webView.scrollBy(0, -3 * stepY)
                        KeyEvent.KEYCODE_DPAD_DOWN -> webView.scrollBy(0, 3 * stepY)
                        KeyEvent.KEYCODE_DPAD_LEFT -> webView.scrollBy(-3 * stepX, 0)
                        KeyEvent.KEYCODE_DPAD_RIGHT -> webView.scrollBy(3 * stepX, 0)
                    }
                }
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                clickAtCursor()
            }
            KeyEvent.KEYCODE_MENU -> {
                cursorMode = !cursorMode
                val mode = if (cursorMode) "cursor" else "scroll"
                Toast.makeText(this, "Navigation: $mode", Toast.LENGTH_SHORT).show()
                Log.i(TAG, "NAV_MODE $mode")
            }
            KeyEvent.KEYCODE_BACK -> {
                Log.i(TAG, "BACK at history start")
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                Log.i(TAG, "MEDIA_KEY $keyCode")
            }
        }
    }

    private fun clickAtCursor() {
        val x = cursor.translationX + CURSOR_SIZE / 2f
        val y = cursor.translationY + CURSOR_SIZE / 2f
        val now = System.currentTimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(now, now + 60, MotionEvent.ACTION_UP, x, y, 0)
        try {
            webView.dispatchTouchEvent(down)
            webView.dispatchTouchEvent(up)
            Log.i(TAG, "CURSOR_CLICK $x $y")
        } finally {
            down.recycle()
            up.recycle()
        }
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    private class CursorView(context: android.content.Context) : View(context) {
        private val ring = Paint().apply {
            color = Color.argb(180, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val dot = Paint().apply {
            color = Color.argb(220, 80, 180, 255)
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            canvas.drawCircle(cx, cy, width / 2f - 4f, ring)
            canvas.drawCircle(cx, cy, 8f, dot)
        }
    }

    companion object {
        const val CURSOR_SIZE = 72
    }
}

private class KioskWebViewClient(private val adBlocker: AdBlocker) : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val url = request.url.toString()
        if (adBlocker.isBlocked(url)) {
            Log.i(TAG, "ADBLOCK_BLOCKED $url")
            return WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
        }
        return null
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false

    override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
        Log.i(TAG, "PAGE_STARTED $url")
    }

    override fun onPageFinished(view: WebView, url: String) {
        Log.i(TAG, "PAGE_LOADED $url")
    }
}
