package com.example.appguard

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager

class AppGuardService : AccessibilityService() {

    private var allowedPkg: String? = null
    private var prompting = false
    private var promptTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        if (pkg == packageName) return
        if (pkg == "com.android.systemui") return
        if (isKeyboard(pkg)) return

        val prefs = Prefs(this)
        if (!prefs.enabled || pkg !in prefs.protectedApps) {
            // User moved to a non-protected app (or home screen): forget previous approval
            allowedPkg = null
            return
        }

        if (pkg == allowedPkg) return

        val now = SystemClock.elapsedRealtime()
        if (prompting && now - promptTime < 10_000) return

        prompting = true
        promptTime = now
        val i = Intent(this, ConfirmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra(ConfirmActivity.EXTRA_PKG, pkg)
        }
        startActivity(i)
    }

    private fun isKeyboard(pkg: String): Boolean {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        return imm.enabledInputMethodList.any { it.packageName == pkg }
    }

    companion object {
        @Volatile
        private var instance: AppGuardService? = null

        fun allow(pkg: String) {
            instance?.let {
                it.allowedPkg = pkg
                it.prompting = false
            }
        }

        fun deny() {
            instance?.let {
                it.prompting = false
                it.allowedPkg = null
                it.performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }
    }
}
