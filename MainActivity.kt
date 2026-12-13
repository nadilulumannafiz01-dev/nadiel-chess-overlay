package com.vero.chesoverlay

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("crash", MODE_PRIVATE)
        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            prefs.edit().putString("log", Log.getStackTraceString(e)).commit()
            android.os.Process.killProcess(android.os.Process.myPid())
        }
        val last = prefs.getString("log", null)
        if (last != null) {
            prefs.edit().remove("log").commit()
            showText("CRASH LOG:\n\n" + last)
            return
        }
        try {
            startWeb(savedInstanceState)
        } catch (e: Throwable) {
            showText("ERROR:\n\n" + Log.getStackTraceString(e))
        }
    }

    private fun startWeb(saved: Bundle?) {
        val js = assets.open("overlay.js").bufferedReader().use { it.readText() }
        val wv = WebView(this)
        wv.setBackgroundColor(Color.BLACK)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.webViewClient = object : WebViewClient() {

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)

        Log.d("NEXCHESS", "Page loaded: $url")

        view.postDelayed({

            view.evaluateJavascript(
                "document.readyState"
            ) { state ->

                Log.d("NEXCHESS", "Document state: $state")

                view.evaluateJavascript(js) { result ->
                    Log.d("NEXCHESS", "Overlay result: $result")
                }
            }

        }, 500)
    }
}

        setContentView(wv)
        webView = wv
        if (saved == null) wv.loadUrl("https://www.chess.com/") else wv.restoreState(saved)
    }

    private fun showText(msg: String) {
        val tv = TextView(this)
        tv.text = msg
        tv.setTextColor(Color.WHITE)
        tv.textSize = 12f
        tv.setPadding(24, 48, 24, 24)
        tv.setTextIsSelectable(true)
        val sv = ScrollView(this)
        sv.setBackgroundColor(Color.BLACK)
        sv.addView(tv)
        setContentView(sv)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView?.saveState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else super.onBackPressed()
    }
}
