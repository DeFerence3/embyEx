package app.deference.embycl.data.repository.plugin

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.deference.embycl.data.local.preference.createDataStore
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * The plugins the user approved, in `plugin_trust.preferences_pb`. DataStore
 * allows one instance per file in a process, so this must stay a single instance.
 * Anything unreadable counts as not approved, so failures fail closed.
 */
@Single
internal class PluginTrustStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = createDataStore { appContext.filesDir.resolve(FILE_NAME).absolutePath }
    private val json = Json { ignoreUnknownKeys = true }

    /** Approved plugins by id. */
    val approvals: Flow<Map<PluginId, PluginApproval>> = dataStore.data
        .map { preferences -> decode(preferences = preferences) }
        .catch { exception ->
            if (exception !is IOException) throw exception
            emit(value = emptyMap())
        }
        .distinctUntilChanged()

    /** Saves [approval], replacing any earlier approval of the same plugin. */
    suspend fun approve(approval: PluginApproval) {
        val stored = StoredPluginApproval(
            certificateSha256 = approval.certificateSha256,
            name = approval.name,
            versionName = approval.versionName,
        )
        dataStore.edit { preferences ->
            preferences[key(id = approval.id)] = json.encodeToString(
                serializer = StoredPluginApproval.serializer(),
                value = stored,
            )
        }
    }

    suspend fun revoke(id: PluginId) {
        dataStore.edit { preferences -> preferences.remove(key = key(id = id)) }
    }

    private fun decode(preferences: Preferences): Map<PluginId, PluginApproval> = preferences.asMap()
        .mapNotNull { (key, value) ->
            decode(
                name = key.name,
                value = value,
            )
        }
        .associateBy { it.id }

    private fun decode(
        name: String,
        value: Any,
    ): PluginApproval? {
        val packageName = name.removePrefix(KEY_PREFIX).takeIf { name.startsWith(KEY_PREFIX) && it.isNotBlank() }
        if (packageName == null || value !is String) return null
        val stored = try {
            json.decodeFromString(
                deserializer = StoredPluginApproval.serializer(),
                string = value,
            )
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        return PluginApproval(
            id = PluginId(packageName = packageName),
            certificateSha256 = stored.certificateSha256,
            name = stored.name,
            versionName = stored.versionName,
        )
    }

    private fun key(id: PluginId): Preferences.Key<String> = stringPreferencesKey(name = KEY_PREFIX + id.packageName)

    private companion object {
        const val FILE_NAME = "plugin_trust.preferences_pb"
        const val KEY_PREFIX = "approval:"
    }
}
