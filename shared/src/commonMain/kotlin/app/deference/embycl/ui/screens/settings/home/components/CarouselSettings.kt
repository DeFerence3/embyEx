/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.screens.settings.home.components

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.core.SettingsPreferences
import app.deference.embycl.ui.core.components.InfoHeader
import app.deference.embycl.ui.screens.settings.components.SettingsToggle
import app.deference.embycl.ui.screens.settings.components.SettingsToggleSection

@Composable
fun CarouselSettings() {
    InfoHeader(
        title = "Carousal",
        onRefresh = null
    )

    val carousalShown = SettingsToggle(
        title = "Home Carousal",
        description = "Show a carousal for opted in items at home screen",
        checked = SettingsPreferences.spotlightEnabled,
        onCheckedChange = { SettingsPreferences.setSpotlight(it)}
    )

    SettingsToggleSection(toggles = listOfNotNull(carousalShown))
}
