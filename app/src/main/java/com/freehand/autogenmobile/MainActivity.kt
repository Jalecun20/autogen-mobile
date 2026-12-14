package com.freehand.autogenmobile

import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private val key = "base_url"
    private val def = "http://127.0.0.1:8000"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = android.widget.FrameLayout(this).apply {
            setBackgroundColor(0xFF0F1420.toInt())
        }
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
        root.addView(webView, android.widget.FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        val url = (savedInstanceState?.getString(key) ?: def)
        load(url)
        webView.setOnLongClickListener { showUrlDialog(url); true }
    }

    private fun load(url: String) {
        try { webView.loadUrl(url) } catch (e: Exception) {
            Toast.makeText(this, "无效地址: $url", Toast.LENGTH_LONG).show()
        }
    }

    private fun showUrlDialog(current: String) {
        val input = EditText(this).apply {
            setText(current)
            hint = "http://127.0.0.1:8000 或 http://192.168.x.x:8000"
        }
        AlertDialog.Builder(this)
            .setTitle("后端地址（长按修改）")
            .setView(input)
            .setPositiveButton("连接") { _, _ ->
                val u = input.text.toString().trim()
                if (u.isNotEmpty()) load(u)
            }
            .show()
    }
}
