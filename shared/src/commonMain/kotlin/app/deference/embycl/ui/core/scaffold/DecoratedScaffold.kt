/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.core.scaffold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DecoratedScaffold(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit) = {},
    bottomBar: @Composable (() -> Unit) = {},
    actions: @Composable (RowScope.() -> Unit) = {},
    fab: @Composable (() -> Unit) = {},
    content: @Composable ((PaddingValues) -> Unit)
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        modifier = Modifier.padding(4.dp),
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = navigationIcon,
                actions = {
                    actions()
                    TitleControls()
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        floatingActionButton = fab,
        bottomBar = {
            Box(modifier = Modifier.navigationBarsPadding()) {
                bottomBar()
            }
        }
    ) { paddingValues ->
        // Add additional padding with scaffold's inner padding for uniformity
        val additionalPadding = PaddingValues(12.dp)
        val totalPadding = paddingValues.plus(additionalPadding)
        content(totalPadding)
    }
}