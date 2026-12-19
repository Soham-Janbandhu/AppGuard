package com.example.appguard

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ConfirmActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pkg = intent.getStringExtra(EXTRA_PKG)
        if (pkg == null) {
            finish()
            return
        }

        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }

        val message = Prefs(this).message.replace("{app}", label) +
            "\n\nPlease confirm before proceeding."

        MaterialAlertDialogBuilder(this)
            .setTitle("Access Confirmation")
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Yes") { _, _ ->
                AppGuardService.allow(pkg)
                finish()
            }
            .setNegativeButton("No") { _, _ ->
                AppGuardService.deny()
                finish()
            }
            .show()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
    }
}
