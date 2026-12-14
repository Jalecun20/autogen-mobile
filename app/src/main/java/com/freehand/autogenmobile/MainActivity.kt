package com.freehand.autogenmobile

import android.os.Bundle
import android.view.Gravity
import android.webkit.WebView
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var webView: WebView
    private lateinit var rootfsDir: File
    private lateinit var prootBin: File
    private var serverProc: Process? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rootfsDir = File(filesDir, "autogen-rootfs")
        prootBin = File(filesDir, "proot")

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 10, 16, 10); setBackgroundColor(0xFF1A2332.toInt())
        }
        status = TextView(this).apply {
            setTextColor(0xFF8FB8FF.toInt()); textSize = 13f; layoutWeight = 1f
            text = "检查环境..."
        }
        val stopBtn = Button(this).apply { text = "停止"; setBackgroundColor(0xFF3A4A66.toInt()); setTextColor(0xFFEEEEEE.toInt()) }
        val startBtn = Button(this).apply { text = "启动"; setBackgroundColor(0xFF2E7D32.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        bar.addView(status, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(startBtn); bar.addView(stopBtn)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : android.webkit.WebViewClient() {}
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(bar, LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        startBtn.setOnClickListener { bootServer() }
        stopBtn.setOnClickListener { stopServer() }

        Thread {
            val marker = File(rootfsDir, ".ready")
            if (!marker.exists()) prepareSandbox() else runOnUiThread { status.text = "沙盒已就绪，正在启动..." }
            bootServer()
        }.start()
    }

    private fun prepareSandbox() {
        try {
            status("解压 rootfs（首次约2-5分钟）...")
            if (!File(rootfsDir, "usr/bin/python3").exists()) {
                assets.open("rootfs.tar.gz").use { TarGzExtractor().extract(it, rootfsDir) }
            }
            status("解压应用文件...")
            assets.open("apppkg.tar.gz").use {
                TarGzExtractor().extract(it, File(rootfsDir, "root/autogen-mobile"))
            }
            if (!prootBin.exists()) {
                copyAssetFromLibs(prootBin)
                prootBin.setExecutable(true, false)
            }
            File(rootfsDir, ".ready").writeText("ok")
            runOnUiThread { status.text = "沙盒就绪，正在启动后端..." }
        } catch (e: Exception) {
            runOnUiThread { status.text = "准备失败: ${e.message}" }
        }
    }

    private fun copyAssetFromLibs(dst: File) {
        val soFile = File(applicationInfo.nativeLibraryDir, "libproot.so")
        soFile.copyTo(dst, overwrite = true)
    }

    private fun bootServer() {
        if (!rootfsDir.exists()) { runOnUiThread { status.text = "沙盒未就绪" }; return }
        Thread {
            try {
                val tmp = File(filesDir, "proot-tmp"); tmp.mkdirs()
                status("启动 proot 沙盒...")
                val cmd = listOf(prootBin.absolutePath, "-0", "-r", rootfsDir.absolutePath,
                    "-b", "/dev", "-b", "/proc", "-b", "/sys", "-b", "/tmp:" + tmp.absolutePath,
                    "-w", "/root", "sh", "-c",
                    "cd /root/autogen-mobile && . ./config.env && " +
                    "if [ -f server.pid ] && kill -0 \$(cat server.pid) 2>/dev/null; then echo ALREADY; " +
                    "else nohup python3 server.py > server.log 2>&1 & echo \$! > server.pid; sleep 5; fi")
                serverProc = ProcessBuilder(*cmd.toTypedArray()).redirectErrorStream(true).start()
                val out = serverProc!!.inputStream.bufferedReader().readText()
                runOnUiThread { status.text = if (out.contains("ALREADY")) "后端已在运行" else "后端已启动，正在连接..." }
                loadWithRetry(0)
            } catch (e: Exception) {
                runOnUiThread { status.text = "启动失败: ${e.message}" }
            }
        }.start()
    }

    private fun loadWithRetry(n: Int) {
        if (n > 20) { runOnUiThread { status.text = "连接超时，请检查日志" }; return }
        Thread {
            try {
                val ok = with(org.apache.http.client.HttpClient) { false }
            } catch (_: Throwable) {}
            try {
                val conn = (java.net.URL("http://127.0.0.1:8000/health").openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 1500 }
                if (conn.responseCode == 200) {
                    runOnUiThread {
                        status.text = "✅ 在线 (127.0.0.1:8000)"
                        webView.loadUrl("http://127.0.0.1:8000/")
                    }
                } else delayNext(n)
            } catch (e: Exception) { delayNext(n) }
        }.start()
    }
    private fun delayNext(n: Int) { Thread { Thread.sleep(2000); loadWithRetry(n + 1) }.start() }

    private fun stopServer() {
        Thread {
            try {
                val pid = File(rootfsDir, "root/autogen-mobile/server.pid").readText().trim()
                Runtime.getRuntime().exec(arrayOf("sh", "-c", "kill $pid 2>/dev/null; sleep 1; kill -9 $pid 2>/dev/null")).waitFor()
                runOnUiThread { status.text = "已停止" }
            } catch (e: Exception) { runOnUiThread { status.text = "停止失败: ${e.message}" } }
        }.start()
    }

    private fun status(msg: String) = runOnUiThread { status.text = msg }
}
