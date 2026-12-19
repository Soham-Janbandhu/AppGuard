package com.example.appguard

import android.graphics.drawable.Drawable

data class AppItem(
    val name: String,
    val pkg: String,
    val icon: Drawable,
    var checked: Boolean
)
