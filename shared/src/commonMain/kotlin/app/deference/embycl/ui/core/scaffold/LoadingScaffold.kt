/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.core.scaffold

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.deference.embycl.ui.core.components.LoadState

@Composable
fun <T> LoadingScaffold(
	state: Result<T>?,
	modifier: Modifier = Modifier,
	onRetry: () -> Unit,
    topBar: @Composable () -> Unit = {},
	content: @Composable (T) -> Unit,
) {
	Scaffold(
		modifier = modifier,
        topBar = topBar,
	) { padding ->
		LoadState(state, Modifier.padding(padding), onRetry = onRetry) { item ->
			content(item)
		}
	}
}
