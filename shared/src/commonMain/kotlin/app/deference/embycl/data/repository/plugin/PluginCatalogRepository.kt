package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.EmbyItemsResult
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.model.download.OfflineAccountKey
import app.deference.embycl.domain.model.EmbyHome
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import app.deference.embycl.domain.model.plugin.PluginCapability
import app.deference.embycl.domain.repository.OfflineUiSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import org.koin.core.annotation.Single
import kotlin.time.Duration

/**
 * The catalogue of a plugin account, shaped like `RemoteEmbyRepository`'s. Where
 * the plugin lacks a feature, EmbyEx's own default applies: a local "hide from
 * Continue watching" list and server details from the plugin's own description.
 * Actions without a default, such as search or favorites, fail with
 * [PluginFailure.UNSUPPORTED], and the Favorites row is left out of Home.
 *
 * When the plugin says the account must sign in again, the account is expired,
 * as a 401 does for Emby.
 */
@Single
internal class PluginCatalogRepository(
    private val backend: PluginBackend,
    private val hiddenFromResume: HiddenFromResumeStore,
    private val session: OfflineUiSession,
) {
    suspend fun serverInfo(account: DownloadConnection.Plugin): ServerDetails = call(account = account) {
        val details = backend.details(id = account.pluginId)
        val info = if (PluginCapability.SERVER_INFO in details.capabilities) {
            backend.serverInfo(account = account)
        } else {
            ServerInfo(
                serverName = session.account.value?.serverName,
                packageName = listOfNotNull(details.displayName, details.versionName).joinToString(separator = " "),
            )
        }
        ServerDetails(info = info)
    }

    /** Like Emby's Home: the visible rows are asked for in parallel, and one failing row doesn't fail Home. */
    suspend fun home(
        account: DownloadConnection.Plugin,
        layout: HomeLayoutPrefs,
    ): EmbyHome = supervisorScope {
        val views = libraries(account = account)
        val capabilities = call(account = account) { backend.details(id = account.pluginId) }.capabilities
        val requested = layout.resolvedFor(libraries = views).visibleSections.filter { id ->
            when (id) {
                HomeSectionId.Downloaded -> false
                HomeSectionId.Favorites -> PluginCapability.FAVORITES in capabilities
                HomeSectionId.ContinueWatching,
                is HomeSectionId.LatestIn,
                -> true
            }
        }
        val sections = requested
            .map { id ->
                async {
                    id to section(
                        account = account,
                        id = id,
                        startIndex = 0,
                    )
                }
            }
            .awaitAll()
            .toMap()
        if (sections.isNotEmpty() && sections.values.all { it == HomeSectionResult.Failed }) {
            throw PluginCallException(failure = PluginFailure.UNAVAILABLE)
        }
        EmbyHome(
            libraries = views,
            sections = sections,
        )
    }

    suspend fun homeSection(
        account: DownloadConnection.Plugin,
        id: HomeSectionId,
        startIndex: Int,
    ): HomeSectionResult = section(
        account = account,
        id = id,
        startIndex = startIndex,
    )

    suspend fun hideFromResume(
        account: DownloadConnection.Plugin,
        itemId: String,
        hide: Boolean,
    ) = call(account = account) {
        if (PluginCapability.HIDE_FROM_RESUME in backend.details(id = account.pluginId).capabilities) {
            backend.setUserState(
                account = account,
                itemId = itemId,
                state = PluginUserState.HIDDEN_FROM_RESUME,
                value = hide,
            )
        } else if (hide) {
            hiddenFromResume.hide(
                account = account.key(),
                itemId = itemId,
                position = backend.item(
                    account = account,
                    itemId = itemId,
                ).resumePosition(),
            )
        } else {
            hiddenFromResume.unhide(
                account = account.key(),
                itemId = itemId,
            )
        }
    }

    suspend fun libraries(account: DownloadConnection.Plugin): List<EmbyItem> = call(account = account) {
        backend.libraries(account = account)
    }

    /** Asks for as many items as Emby's library screen shows. When the plugin doesn't know the total, it counts what arrived. */
    suspend fun items(
        account: DownloadConnection.Plugin,
        parentId: String,
        startIndex: Int,
    ): EmbyItemsResult = call(account = account) {
        val page = backend.children(
            account = account,
            parentId = parentId,
            startIndex = startIndex,
            limit = LIBRARY_PAGE,
        )
        EmbyItemsResult(
            items = page.items,
            totalRecordCount = page.total ?: (startIndex + page.items.size),
        )
    }

    suspend fun search(
        account: DownloadConnection.Plugin,
        term: String,
    ): List<EmbyItem> = call(account = account) {
        requireCapability(
            account = account,
            capability = PluginCapability.SEARCH,
        )
        backend.search(
            account = account,
            term = term.trim(),
            limit = SEARCH_LIMIT,
        ).items
    }

    suspend fun item(
        account: DownloadConnection.Plugin,
        id: String,
    ): EmbyItem = call(account = account) {
        backend.item(
            account = account,
            itemId = id,
        )
    }

    suspend fun toggleFavorite(
        account: DownloadConnection.Plugin,
        itemId: String,
        isFavorite: Boolean,
    ) = setUserState(
        account = account,
        itemId = itemId,
        capability = PluginCapability.FAVORITES,
        state = PluginUserState.FAVORITE,
        value = isFavorite,
    )

    suspend fun togglePlayed(
        account: DownloadConnection.Plugin,
        itemId: String,
        isPlayed: Boolean,
    ) = setUserState(
        account = account,
        itemId = itemId,
        capability = PluginCapability.PLAYED_STATE,
        state = PluginUserState.PLAYED,
        value = isPlayed,
    )

    /** One Home row; any failure other than cancellation becomes [HomeSectionResult.Failed], as for Emby. */
    private suspend fun section(
        account: DownloadConnection.Plugin,
        id: HomeSectionId,
        startIndex: Int,
    ): HomeSectionResult = try {
        call(account = account) {
            when (id) {
                HomeSectionId.ContinueWatching -> continueWatching(
                    account = account,
                    startIndex = startIndex,
                )
                is HomeSectionId.LatestIn -> page(
                    account = account,
                    section = PluginSection.LatestIn(libraryId = id.libraryId),
                    startIndex = startIndex,
                    limit = LATEST_LIMIT,
                )
                HomeSectionId.Favorites -> {
                    requireCapability(
                        account = account,
                        capability = PluginCapability.FAVORITES,
                    )
                    page(
                        account = account,
                        section = PluginSection.Favorites,
                        startIndex = startIndex,
                        limit = FAVORITES_LIMIT,
                    )
                }
                HomeSectionId.Downloaded -> HomeSectionResult.Loaded(
                    items = emptyList(),
                    total = 0,
                )
            }
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        HomeSectionResult.Failed
    }

    /** Without `HIDE_FROM_RESUME`, items hidden on this device are left out of the plugin's row. */
    private suspend fun continueWatching(
        account: DownloadConnection.Plugin,
        startIndex: Int,
    ): HomeSectionResult {
        val page = backend.section(
            account = account,
            section = PluginSection.ContinueWatching,
            startIndex = startIndex,
            limit = CONTINUE_LIMIT,
        )
        if (PluginCapability.HIDE_FROM_RESUME in backend.details(id = account.pluginId).capabilities) {
            return HomeSectionResult.Loaded(
                items = page.items,
                total = page.total,
            )
        }
        val hidden = hiddenFromResume.hidden(account = account.key())
        val visible = page.items.filter { item -> hidden[item.id] != item.resumePosition().inWholeMilliseconds }
        return HomeSectionResult.Loaded(
            items = visible,
            total = page.total?.minus(page.items.size - visible.size),
        )
    }

    private suspend fun page(
        account: DownloadConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): HomeSectionResult {
        val page = backend.section(
            account = account,
            section = section,
            startIndex = startIndex,
            limit = limit,
        )
        return HomeSectionResult.Loaded(
            items = page.items,
            total = page.total,
        )
    }

    private suspend fun setUserState(
        account: DownloadConnection.Plugin,
        itemId: String,
        capability: PluginCapability,
        state: PluginUserState,
        value: Boolean,
    ) = call(account = account) {
        requireCapability(
            account = account,
            capability = capability,
        )
        backend.setUserState(
            account = account,
            itemId = itemId,
            state = state,
            value = value,
        )
    }

    private suspend fun requireCapability(
        account: DownloadConnection.Plugin,
        capability: PluginCapability,
    ) {
        if (capability !in backend.details(id = account.pluginId).capabilities) {
            throw PluginCallException(failure = PluginFailure.UNSUPPORTED)
        }
    }

    /** Expires the account when the plugin says it must sign in again, then rethrows. */
    private suspend fun <T> call(
        account: DownloadConnection.Plugin,
        block: suspend () -> T,
    ): T = try {
        block()
    } catch (exception: PluginCallException) {
        if (exception.failure == PluginFailure.SIGN_IN_REQUIRED) session.expire(connection = account)
        throw exception
    }

    private fun DownloadConnection.Plugin.key() = OfflineAccountKey(
        serverId = serverId,
        userId = userId,
    )

    private fun EmbyItem.resumePosition(): Duration = userData?.playbackPosition ?: Duration.ZERO

    private companion object {
        /** Emby's page sizes, so both kinds of account look the same. */
        const val CONTINUE_LIMIT = 20
        const val LATEST_LIMIT = 24
        const val FAVORITES_LIMIT = 24
        const val LIBRARY_PAGE = 100
        const val SEARCH_LIMIT = 60
    }
}
