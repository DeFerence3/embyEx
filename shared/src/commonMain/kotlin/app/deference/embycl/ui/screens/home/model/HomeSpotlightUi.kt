package app.deference.embycl.ui.screens.home.model

import androidx.compose.runtime.Immutable

@Immutable
data class HomeSpotlightUi(
    val kind: HomeSpotlightKind,
    val items: List<HomeCardUi>,
)
