package com.collinsamachi.clonex.data

import android.graphics.drawable.Drawable

data class InstalledApp(
    val label: String,
    val packageName: String,
    val isSystemApp: Boolean,
    val icon: Drawable
)
