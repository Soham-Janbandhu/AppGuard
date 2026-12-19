package com.example.appguard

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.TextView

class AppGuardService : AccessibilityService() {

    private var allowedPkg: String? = null
    private var promptedPkg: String? = null
    private var closingPkg: String? = null
    private var closingUntil = 0L
    private var overlayView: View? = null
    private var stopRunnable: Runnable? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onUnbind(intent: Intent?): Boolean {
        hideOverlay()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideOverlay()
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        if (pkg == packageName) {
            allowedPkg = null
            hideOverlay()
            return
        }
        if (pkg == "com.android.systemui") return
        if (isKeyboard(pkg)) return

        if (SystemClock.elapsedRealtime() >= closingUntil) closingPkg = null
        if (pkg == closingPkg) return

        val prefs = Prefs(this)
        if (!prefs.enabled || pkg !in prefs.protectedApps) {
            allowedPkg = null
            hideOverlay()
            return
        }

        if (pkg == allowedPkg) return
        if (overlayView != null && pkg == promptedPkg) return

        if (!Settings.canDrawOverlays(this)) return

        if (overlayView != null) hideOverlay()
        showOverlay(pkg)
    }

    private fun showOverlay(pkg: String) {
        val label = try {
            @Suppress("DEPRECATION")
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
        val message = Prefs(this).message.replace("{app}", label) +
            "\n\nPlease confirm before proceeding."

        val view = LayoutInflater.from(this).inflate(R.layout.overlay_confirm, null)
        view.findViewById<TextView>(R.id.tvOverlayMessage).text = message
        view.findViewById<Button>(R.id.btnYes).setOnClickListener { allow(pkg) }
        view.findViewById<Button>(R.id.btnNo).setOnClickListener { deny(pkg) }

        try {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            wm.addView(view, overlayParams())
            overlayView = view
            promptedPkg = pkg
        } catch (e: Exception) {
            overlayView = null
            promptedPkg = null
        }
    }

    private fun allow(pkg: String) {
        hideOverlay()
        allowedPkg = pkg
    }

    private fun deny(pkg: String) {
        if (pkg == packageName) return
        closingPkg = pkg
        closingUntil = SystemClock.elapsedRealtime() + 2_000
        hideOverlay()
        allowedPkg = null
        stopRunnable?.let { mainHandler.removeCallbacks(it) }
        performGlobalAction(GLOBAL_ACTION_HOME)
        // Home first so the package is in the background, which is when this stop is allowed.
        val stop = Runnable {
            val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            am.killBackgroundProcesses(pkg)
        }
        stopRunnable = stop
        mainHandler.postDelayed(stop, 400)
    }

    private fun hideOverlay() {
        val view = overlayView ?: return
        overlayView = null
        promptedPkg = null
        try {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            wm.removeView(view)
        } catch (e: Exception) {
            // View was already detached.
        }
    }

    @Suppress("DEPRECATION")
    private fun overlayParams(): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.6f
        }
    }

    private fun isKeyboard(pkg: String): Boolean {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        return imm.enabledInputMethodList.any { it.packageName == pkg }
    }
}
