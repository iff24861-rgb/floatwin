package com.example.floatwin

import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val permBtn = Button(this).apply {
            text = "1) Overlay permission দিন"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        }
        val browserBtn = Button(this).apply {
            text = "2) ভাসমান ব্রাউজার চালু করুন"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "আগে permission দিন", Toast.LENGTH_SHORT).show()
                } else {
                    startService(Intent(this@MainActivity, FloatingService::class.java)
                        .putExtra("url", "https://www.google.com"))
                }
            }
        }
        val devBtn = Button(this).apply {
            text = "3) Developer options খুলুন (অ্যাপ ফ্লোটিং করতে)"
            setOnClickListener { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
        }
        val hint = TextView(this).apply {
            text = "অন্য অ্যাপ ছোট উইন্ডোতে চালাতে Developer options-এ \"Enable freeform windows\" ও " +
                "\"Force activities to be resizable\" চালু করে ফোন রিস্টার্ট দিন। তারপর নিচের তালিকা থেকে অ্যাপে ট্যাপ করুন।"
            setPadding(0, 16, 0, 16)
        }
        val list = ListView(this)

        root.addView(permBtn); root.addView(browserBtn); root.addView(devBtn)
        root.addView(hint); root.addView(list)
        setContentView(root)

        val pm = packageManager
        val apps = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1,
            apps.map { it.loadLabel(pm).toString() })
        list.setOnItemClickListener { _, _, pos, _ ->
            launchFloating(apps[pos].activityInfo.packageName)
        }
    }

    private fun launchFloating(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        val dm = resources.displayMetrics
        val w = (dm.widthPixels * 0.85).toInt()
        val h = (dm.heightPixels * 0.55).toInt()
        val left = (dm.widthPixels - w) / 2
        val top = (dm.heightPixels * 0.2).toInt()
        val opts = ActivityOptions.makeBasic().setLaunchBounds(Rect(left, top, left + w, top + h))
        try {
            startActivity(intent, opts.toBundle())
        } catch (e: Exception) {
            Toast.makeText(this, "চালু করা যায়নি: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
