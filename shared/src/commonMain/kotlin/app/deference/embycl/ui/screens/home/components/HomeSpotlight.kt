package app.deference.embycl.ui.screens.home.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.LocalDeviceConfiguration
import app.deference.embycl.ui.core.adaptive.DeviceConfiguration
import app.deference.embycl.ui.core.focusRing
import app.deference.embycl.ui.screens.home.model.HomeCardKind
import app.deference.embycl.ui.screens.home.model.HomeCardUi
import app.deference.embycl.ui.screens.home.model.HomeSpotlightKind
import app.deference.embycl.ui.screens.home.model.HomeSpotlightUi
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.home_kicker_continue
import embyex.shared.generated.resources.home_kicker_continue_single
import embyex.shared.generated.resources.home_kicker_just_added
import embyex.shared.generated.resources.home_more_options
import embyex.shared.generated.resources.home_open_details
import embyex.shared.generated.resources.home_play
import embyex.shared.generated.resources.home_play_label
import embyex.shared.generated.resources.home_resume
import embyex.shared.generated.resources.home_resume_label
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun HomeSpotlight(
    spotlight: HomeSpotlightUi,
    layout: HomeLayout,
    onPlay: (HomeCardUi) -> Unit,
    onOpenDetails: (HomeCardUi) -> Unit,
    onOpenMenu: (HomeCardUi) -> Unit,
    modifier: Modifier = Modifier,
    menu: @Composable () -> Unit
) {
    if (spotlight.items.isEmpty()) return

    val background = MaterialTheme.colorScheme.background
    val deviceConfig = LocalDeviceConfiguration.current

    //we will later configure height for each screen size
    val height = when(deviceConfig){
        DeviceConfiguration.MOBILE_PORTRAIT -> 480.dp
        DeviceConfiguration.MOBILE_LANDSCAPE -> 480.dp
        DeviceConfiguration.TABLET_PORTRAIT -> 480.dp
        DeviceConfiguration.TABLET_LANDSCAPE -> 480.dp
        DeviceConfiguration.DESKTOP -> 480.dp
    }

    val items = spotlight.items
    val itemSize = spotlight.items.size
    val pageCount = Int.MAX_VALUE

    val initialPage = (pageCount / 2) - ((pageCount / 2) % items.size)
    val state = rememberPagerState(initialPage = initialPage) { pageCount }
    val isDragged by state.interactionSource.collectIsDraggedAsState()
    val actualPageIndex = state.settledPage % itemSize

    LaunchedEffect(state.settledPage, isDragged, itemSize) {
        if (isDragged || itemSize < 2) return@LaunchedEffect
        delay(5.seconds)
        state.animateScrollToPage((state.currentPage + 1) % pageCount,animationSpec = tween(durationMillis = 700))
    }
    val scope = rememberCoroutineScope()
    val scrollTo: (Int) -> Unit = {
        scope.launch {
            state.animateScrollToPage((it) % pageCount,animationSpec = tween(durationMillis = 700))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Box{
            HorizontalPager(
                state = state,
                modifier = Modifier
                    .height(height),
                userScrollEnabled = itemSize >= 2
            ) { virtualPage ->
                val pageIndex = virtualPage % itemSize
                val card = items[pageIndex]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .carouselReveal(state = state, page = virtualPage),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(),
                    ) {
                        HomeArtwork(
                            url = card.backdropUrl,
                            modifier = Modifier
                                .fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.verticalGradient(
                                        0.3f to Color.Transparent,
                                        0.8f to background
                                    )
                                )
                        )
                    }
                    SpotlightInfo(
                        card = card,
                        layout = layout,
                        onPlay = onPlay,
                        onOpenDetails = onOpenDetails,
                        onOpenMenu = onOpenMenu,
                        menu = menu,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        position = pageIndex + 1,
                        count = itemSize,
                        kind = spotlight.kind
                    )
                }
            }
            if(itemSize >= 2)  when(deviceConfig){
                DeviceConfiguration.MOBILE_PORTRAIT,DeviceConfiguration.TABLET_PORTRAIT -> { }
                DeviceConfiguration.MOBILE_LANDSCAPE, DeviceConfiguration.TABLET_LANDSCAPE, DeviceConfiguration.DESKTOP -> {
                    CarouselIndicator(
                        itemSize = itemSize,
                        currentIndex = actualPageIndex,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 24.dp, bottom = 18.dp),
                        onClick = scrollTo
                    )
                }
            }
        }
        if(itemSize >= 2) when(deviceConfig){
            DeviceConfiguration.MOBILE_PORTRAIT,DeviceConfiguration.TABLET_PORTRAIT -> {
                CarouselIndicator(
                    itemSize = itemSize,
                    currentIndex = actualPageIndex,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally),
                    onClick = scrollTo
                )
            }
            DeviceConfiguration.MOBILE_LANDSCAPE, DeviceConfiguration.TABLET_LANDSCAPE, DeviceConfiguration.DESKTOP -> {

            }
        }
    }
}

@Composable
fun CarouselIndicator(
    itemSize: Int,
    currentIndex: Int,
    modifier: Modifier = Modifier,
    onClick: (Int) -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(itemSize) { index ->
            val height = 8.dp
            val width by animateDpAsState(
                targetValue = if (index == currentIndex) 22.dp else height,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "indicatorWidth"
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = height)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                    .semantics {
                        contentDescription = "Page ${index + 1}"
                    }
                    .clickable{
                        onClick(index)
                    }
            )
        }
    }
}

internal fun Modifier.carouselReveal(
    state: PagerState,
    page: Int,
): Modifier = this
    .graphicsLayer {
        val offset = state.getOffsetDistanceInPages(page).coerceIn(-1f, 1f)
        translationX = -offset * size.width / 2f
    }
    .drawWithContent {
        val offset = state.getOffsetDistanceInPages(page).absoluteValue.coerceAtMost(1f)
        val inset = offset * size.width / 2f
        clipRect(left = inset, right = size.width - inset) {
            this@drawWithContent.drawContent()
        }
    }

@Composable
private fun SpotlightInfo(
    position: Int,
    count: Int,
    kind: HomeSpotlightKind,
    card: HomeCardUi,
    layout: HomeLayout,
    onPlay: (HomeCardUi) -> Unit,
    onOpenDetails: (HomeCardUi) -> Unit,
    onOpenMenu: (HomeCardUi) -> Unit,
    menu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resume = card.kind == HomeCardKind.Resume
    val playText =
        stringResource(resource = if (resume) Res.string.home_resume else Res.string.home_play)
    val playLabel = stringResource(
        resource = if (resume) Res.string.home_resume_label else Res.string.home_play_label,
        card.accessibilityLabel(),
    )
    val openLabel = stringResource(
        resource = Res.string.home_open_details,
        card.title,
    )
    val big = layout != HomeLayout.Short
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = if (big) 12.dp else 8.dp),
    ) {
        SpotlightKicker(
            position = position,
            count = count,
            kind = kind
        )
        Text(
            text = card.title,
            style = if (big) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .focusRing(shape = MaterialTheme.shapes.small)
                .clickable(
                    onClickLabel = openLabel,
                    onClick = { onOpenDetails(card) },
                )
                .semantics { heading() },
        )
        card.kicker()?.let {
            Text(
                text = it,
                style = if (big) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val timeLeft = card.timeLeft()
        val progress = card.progress?.coerceIn(0f, 1f)
        if (progress != null || timeLeft != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            ) {
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(weight = 1f)
                            .height(height = 8.dp),
                    )
                }
                timeLeft?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        val buttonHeight = if (big) 64.dp else 56.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            Button(
                onClick = { onPlay(card) },
                contentPadding = PaddingValues(horizontal = 32.dp),
                modifier = Modifier
                    .then(if (layout == HomeLayout.Phone) Modifier.weight(weight = 1f) else Modifier)
                    .focusRing(shape = CircleShape)
                    .heightIn(min = buttonHeight)
                    .semantics { contentDescription = playLabel },
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                )
                Text(
                    text = playText,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Box {
                FilledTonalIconButton(
                    onClick = { onOpenMenu(card) },
                    modifier = Modifier
                        .size(size = buttonHeight)
                        .focusRing(shape = CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(
                            resource = Res.string.home_more_options,
                            card.title,
                        ),
                    )
                }
                menu()
            }
        }
    }
}

@Composable
private fun SpotlightKicker(position: Int, count: Int, kind: HomeSpotlightKind) {
    val text = when (kind) {
        HomeSpotlightKind.ContinueWatching -> if (count == 1) {
            stringResource(resource = Res.string.home_kicker_continue_single)
        } else {
            stringResource(
                resource = Res.string.home_kicker_continue,
                position,
                count,
            )
        }
        HomeSpotlightKind.JustAdded -> stringResource(
            resource = Res.string.home_kicker_just_added,
            position,
            count,
        )
    }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
        ) {
            Icon(
                imageVector = if (kind == HomeSpotlightKind.JustAdded) Icons.Filled.NewReleases else Icons.Filled.History,
                contentDescription = null,
                modifier = Modifier.size(size = 18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
