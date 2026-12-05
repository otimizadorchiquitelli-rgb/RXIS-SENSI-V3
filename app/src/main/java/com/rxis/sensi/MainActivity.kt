package com.rxis.sensi

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.webkit.WebView

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = Color.parseColor("#05070d")
        window.navigationBarColor = Color.parseColor("#05070d")
        val w = WebView(this)
        w.setBackgroundColor(Color.parseColor("#05070d"))
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.addJavascriptInterface(Bridge(this), "Android")
        w.loadUrl("file:///android_asset/index.html")
        setContentView(w)
    }
}
