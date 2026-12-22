package app.deference.embycl.ui.screens.settings

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.navigation3.scene.SceneStrategy
import app.deference.embycl.ui.Screen

/*
 * Settings shows its list and the open page side by side on wide windows,
 * through Material 3's list-detail scene for Navigation 3. That API is
 * experimental, so every use of it, and its opt-in, stays in this file.
 */

private const val SETTINGS_SCENE = "settings"

/**
 * Shows a list entry and its detail entry side by side when the window is wide
 * enough; other entries, and narrow windows, fall through to one pane.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun rememberSettingsSceneStrategy(): SceneStrategy<Screen> = rememberListDetailSceneStrategy()

/**
 * Metadata for the Settings list entry. The placeholder stays blank: the list
 * opens its first category as soon as two panes show.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun settingsListPane(): Map<String, Any> = ListDetailSceneStrategy.listPane(sceneKey = SETTINGS_SCENE)

/** Metadata for a [SettingsPageScreen] entry. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun settingsDetailPane(): Map<String, Any> = ListDetailSceneStrategy.detailPane(sceneKey = SETTINGS_SCENE)

/** True while this entry is shown beside another pane of the Settings scene. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun isShownBesidePane(): Boolean = LocalListDetailSceneScope.current != null

/** [onBack], or null while the page is shown beside the Settings list, which already has one. */
@Composable
internal fun settingsPageBack(onBack: () -> Unit): (() -> Unit)? {
    val besideList = isShownBesidePane()
    return if (besideList) null else onBack
}

