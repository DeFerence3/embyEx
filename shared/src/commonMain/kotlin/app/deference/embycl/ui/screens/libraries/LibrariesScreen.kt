package app.deference.embycl.ui.screens.libraries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.ui.core.components.EmptyState
import app.deference.embycl.ui.core.components.LibraryCard
import app.deference.embycl.ui.core.components.LoadState
import app.deference.embycl.ui.core.components.PageIntro
import app.deference.embycl.ui.core.scaffold.DecoratedScaffold
import app.deference.embycl.ui.screens.shell.EmbyTab

@Composable
fun LibrariesContent(
    state: LibrariesState,
    onAction: (LibrariesAction) -> Unit,
    modifier: Modifier = Modifier,
    bottomSpacing: Dp = 0.dp,
    onLibraryClick: (MediaItem) -> Unit,
) {
    LoadState(state.content, modifier, onRetry = { onAction(LibrariesAction.Retry) }) { libraries ->
        DecoratedScaffold(
            title = EmbyTab.Libraries.label
        ) { innerPadding ->
            if (libraries.isEmpty()) {
                EmptyState(
                    title = "Your collection starts here",
                    message = "Available media libraries will appear here.",
                    modifier = Modifier
                        .padding(innerPadding)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)),
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 24.dp + bottomSpacing),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "intro", span = { GridItemSpan(maxLineSpan) }) {
                        PageIntro("${libraries.size} LIBRARIES", "A place for every story.", "Explore your movies, shows, and more.")
                    }
                    items(libraries, key = { it.id }) { library ->
                        LibraryCard(library) { onLibraryClick(library) }
                    }
                }
            }
        }
    }
}
