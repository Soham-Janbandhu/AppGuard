package com.example.appguard

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("appguard_prefs", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean(KEY_ENABLED, true)
        set(v) = sp.edit().putBoolean(KEY_ENABLED, v).apply()

    var message: String
        get() = sp.getString(KEY_MESSAGE, DEFAULT_MESSAGE) ?: DEFAULT_MESSAGE
        set(v) = sp.edit().putString(KEY_MESSAGE, v).apply()

    val protectedApps: Set<String>
        get() = (sp.getStringSet(KEY_APPS, emptySet()) ?: emptySet()).toSet()

    fun setProtected(pkg: String, on: Boolean) {
        val s = protectedApps.toMutableSet()
        if (on) s.add(pkg) else s.remove(pkg)
        sp.edit().putStringSet(KEY_APPS, s).apply()
    }

    companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_MESSAGE = "message"
        const val KEY_APPS = "protected_apps"
        const val DEFAULT_MESSAGE = "Are you sure you want to open {app}?"
    }
}
