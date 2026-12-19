package com.example.appguard

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var tvStatus: TextView
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        tvStatus = findViewById(R.id.tvStatus)
        val etMessage = findViewById<EditText>(R.id.etMessage)
        val switchEnabled = findViewById<SwitchCompat>(R.id.switchEnabled)

        etMessage.setText(prefs.message)
        switchEnabled.isChecked = prefs.enabled
        switchEnabled.setOnCheckedChangeListener { _, checked -> prefs.enabled = checked }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            prefs.message = etMessage.text.toString().ifBlank { Prefs.DEFAULT_MESSAGE }
            Toast.makeText(this, "Message saved", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }

        adapter = AppAdapter { item, checked -> prefs.setProtected(item.pkg, checked) }
        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        loadApps()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val enabledServices = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        val accOn = enabledServices.contains(packageName)
        val overlayOn = Settings.canDrawOverlays(this)
        tvStatus.text = "Accessibility: " + (if (accOn) "ON" else "OFF (required)") +
            "   |   Overlay: " + (if (overlayOn) "ON" else "OFF (recommended)")
    }

    private fun loadApps() {
        Thread {
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val saved = prefs.protectedApps
            val list = pm.queryIntentActivities(intent, 0)
                .distinctBy { it.activityInfo.packageName }
                .filter { it.activityInfo.packageName != packageName }
                .map {
                    AppItem(
                        name = it.loadLabel(pm).toString(),
                        pkg = it.activityInfo.packageName,
                        icon = it.loadIcon(pm),
                        checked = it.activityInfo.packageName in saved
                    )
                }
                .sortedBy { it.name.lowercase() }
            runOnUiThread { adapter.submit(list) }
        }.start()
    }
}
