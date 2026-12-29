/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.core

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun isAndroidIv(): Boolean {
    val context = LocalContext.current
    val pm = context.packageManager
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
    return pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
}