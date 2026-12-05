package com.example.floatwin

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

class FloatingService : Service() {

    private lateinit var wm: WindowManager
    private var root: LinearLayout? = null
    private var web: WebView? = null
    private lateinit var lp: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra("url") ?: "https://www.google.com"
        if (root == null) show(url) else web?.loadUrl(url)
        return START_NOT_STICKY
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility", "SetJavaScriptEnabled")
    private fun show(startUrl: String) {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val dm = resources.displayMetrics

        lp = WindowManager.LayoutParams(
            (dm.widthPixels * 0.9).toInt(), (dm.heightPixels * 0.5).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (dm.widthPixels * 0.05).toInt(); y = dp(120)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = dp(12).toFloat()
                setStroke(dp(2), Color.DKGRAY)
            }
            clipToOutline = true
        }

        // Title bar (drag handle)
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#263238"))
            setPadding(dp(8), dp(4), dp(8), dp(4))
            gravity = Gravity.CENTER_VERTICAL
        }
        val urlBox = EditText(this).apply {
            setText(startUrl); setSingleLine(); setTextColor(Color.WHITE)
            textSize = 13f; imeOptions = EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
        }
        fun btn(t: String, click: () -> Unit) = TextView(this).apply {
            text = t; textSize = 20f; setTextColor(Color.WHITE)
            setPadding(dp(12), 0, dp(12), 0); setOnClickListener { click() }
        }
        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(v: WebView, u: String) { urlBox.setText(u) }
            }
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            loadUrl(startUrl)
        }
        urlBox.setOnEditorActionListener { v, _, _ ->
            var u = v.text.toString().trim()
            if (!u.startsWith("http")) {
                u = if (u.contains(".") && !u.contains(" ")) "https://$u"
                else "https://www.google.com/search?q=" + android.net.Uri.encode(u)
            }
            webView.loadUrl(u); true
        }

        var minimized = false
        val resize = TextView(this).apply {
            text = "◢"; textSize = 18f; gravity = Gravity.END
            setPadding(dp(8), 0, dp(8), 0); setBackgroundColor(Color.parseColor("#ECEFF1"))
        }
        bar.addView(btn("—") {
            minimized = !minimized
            webView.visibility = if (minimized) View.GONE else View.VISIBLE
            resize.visibility = if (minimized) View.GONE else View.VISIBLE
            lp.height = if (minimized) WindowManager.LayoutParams.WRAP_CONTENT
                        else (dm.heightPixels * 0.5).toInt()
            wm.updateViewLayout(container, lp)
        })
        bar.addView(urlBox)
        bar.addView(btn("✕") { stopSelf() })

        // Drag
        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f
        bar.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx + (e.rawX - tx).toInt(); lp.y = sy + (e.rawY - ty).toInt()
                    wm.updateViewLayout(container, lp)
                }
            }
            false
        }

        // Resize
        var sw = 0; var sh = 0
        resize.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sw = lp.width; sh = lp.height; tx = e.rawX; ty = e.rawY }
                MotionEvent.ACTION_MOVE -> {
                    lp.width = (sw + (e.rawX - tx).toInt()).coerceAtLeast(dp(200))
                    lp.height = (sh + (e.rawY - ty).toInt()).coerceAtLeast(dp(200))
                    wm.updateViewLayout(container, lp)
                }
            }
            true
        }

        container.addView(bar); container.addView(webView); container.addView(resize)
        wm.addView(container, lp)
        root = container; web = webView
    }

    override fun onDestroy() {
        web?.destroy()
        root?.let { wm.removeView(it) }
        root = null
        super.onDestroy()
    }
}
