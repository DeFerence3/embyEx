package app.deference.embycl.ui.screens.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import app.deference.embycl.ui.Screen
import app.deference.embycl.ui.core.LocalNavigator
import app.deference.embycl.ui.screens.downloads.rememberDownloadPermissionRequest
import app.deference.embycl.ui.screens.library.LibraryScreen
import app.deference.embycl.ui.screens.player.PlayerScreen
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Serializable
data class DetailsScreen(val id: String) : Screen {

	@Composable
	override fun Content() {
		val navigator = LocalNavigator.current
		val viewModel = koinViewModel<DetailsViewModel>(parameters = { parametersOf(id) })
		val state by viewModel.state.collectAsStateWithLifecycle()
		val permission = rememberDownloadPermissionRequest()

		LifecycleResumeEffect(key1 = id) {
			viewModel.onAction(action = DetailsAction.Retry)
			onPauseOrDispose { }
		}
		DetailsScreenContent(
			state = state,
			onAction = viewModel::onAction,
			onBack = { navigator.goBack() },
			onPlay = dropUnlessResumed { navigator.goTo(destination = PlayerScreen(id = id)) },
			onPlayFromServer = dropUnlessResumed {
				navigator.goTo(
					destination = PlayerScreen(
						id = id,
						fromServer = true,
					),
				)
			},
			onConfirmDownload = { source ->
				permission { _ ->
					if (viewModel.state.value.choice?.selected == source.key) viewModel.onAction(action = DetailsAction.ConfirmDownload)
				}
			},
			onOpenSeries = { seriesId, seriesName ->
				navigator.goTo(
					destination = LibraryScreen(
						id = seriesId,
						title = seriesName,
					),
				)
			},
			onOpenEpisode = { episodeId -> navigator.goTo(destination = DetailsScreen(id = episodeId)) },
		)
	}
}
