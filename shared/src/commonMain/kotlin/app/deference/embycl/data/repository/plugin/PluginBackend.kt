package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

/**
 * Finds, trusts and talks to plugins. Android binds plugin apps over AIDL;
 * desktop and iOS have no plugins. Every call is main-safe.
 *
 * Plugin management and [verifyAccount] return expected outcomes as results.
 * Catalogue calls throw [PluginCallException]. Everything they return has
 * passed EmbyEx's limits: ids are bounded single lines, text is capped, and
 * pages are never longer than the limit asked for.
 */
internal interface PluginBackend {
    /** Installed plugins plus approved ones that were uninstalled, sorted by name. */
    val plugins: Flow<List<Plugin>>

    /** Pins [certificateSha256] if the installed plugin is still signed with it. */
    suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult

    /** Forgets the approval and drops any binding at once. */
    suspend fun revoke(id: PluginId)

    /**
     * Where the platform finds the sign-in screen of a plugin that is approved,
     * installed, compatible and still signed with the approved certificate.
     * Null otherwise. See [app.deference.embycl.domain.model.plugin.PluginSignInScreen.address].
     */
    suspend fun signInScreenAddress(id: PluginId): String?

    /** Asks the plugin whether [accountId] is signed in, and which server and user it belongs to. */
    suspend fun verifyAccount(
        id: PluginId,
        accountId: String,
    ): PluginAccountCheck

    /** The plugin's name, version and optional features. */
    suspend fun details(id: PluginId): PluginDetails

    /** Only for plugins with `SERVER_INFO`. */
    suspend fun serverInfo(account: AccountConnection.Plugin): ServerInfo

    suspend fun libraries(account: AccountConnection.Plugin): List<MediaItem>

    suspend fun section(
        account: AccountConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage

    /** The items inside a library, folder, series or season. */
    suspend fun children(
        account: AccountConnection.Plugin,
        parentId: String,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage

    /** Only for plugins with `SEARCH`. */
    suspend fun search(
        account: AccountConnection.Plugin,
        term: String,
        limit: Int,
    ): PluginItemPage

    /** One item with its streams, sources and people. */
    suspend fun item(
        account: AccountConnection.Plugin,
        itemId: String,
    ): MediaItem

    /** Only for plugins with the matching feature: `FAVORITES`, `PLAYED_STATE` or `HIDE_FROM_RESUME`. */
    suspend fun setUserState(
        account: AccountConnection.Plugin,
        itemId: String,
        state: PluginUserState,
        value: Boolean,
    )

    /**
     * How to stream [itemId]. [startPosition] is where playback will start, a hint for servers that transcode:
     * the stream still starts at the item's beginning, and EmbyEx seeks to the position itself.
     */
    suspend fun resolvePlayback(
        account: AccountConnection.Plugin,
        itemId: String,
        startPosition: Duration,
    ): PluginPlayback

    /** Only for plugins with `PROGRESS`. [playSessionId] and [mediaSourceId] come from [resolvePlayback]. */
    suspend fun reportPlayback(
        account: AccountConnection.Plugin,
        itemId: String,
        event: PlaybackEvent,
        position: Duration,
        paused: Boolean,
        playSessionId: String?,
        mediaSourceId: String?,
    )

    /** The layout string the account's server keeps for EmbyEx, or null when it has none. Only for `HOME_LAYOUT_SYNC`. */
    suspend fun homeLayout(account: AccountConnection.Plugin): String?

    /** Replaces the layout string the account's server keeps for EmbyEx. Only for `HOME_LAYOUT_SYNC`. */
    suspend fun setHomeLayout(
        account: AccountConnection.Plugin,
        layout: String,
    )

    /**
     * The plugin's events about [account] while collected, which keeps the plugin bound. Doesn't complete; fails with
     * [PluginCallException] when the plugin can't be reached or its process dies.
     */
    fun events(account: AccountConnection.Plugin): Flow<PluginAccountEvent>
}
