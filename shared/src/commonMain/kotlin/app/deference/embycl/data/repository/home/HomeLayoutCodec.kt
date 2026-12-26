package app.deference.embycl.data.repository.home

import app.deference.embycl.domain.model.home.HomeCardSize
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionPref
import app.deference.embycl.domain.model.home.HomeTop
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * EmbyEx's format for the Home layout. Emby keeps the [encode] map in DisplayPreferences; this device and a
 * plugin's server keep it as one string, from [encodeToString].
 */
internal object HomeLayoutCodec {
    private const val TOP = "top"
    private const val CARD_SIZE = "cardSize"
    private const val SECTIONS = "sections"
    private val json = Json { ignoreUnknownKeys = true }
    private val mapSerializer = MapSerializer(String.serializer(), String.serializer().nullable)

    fun encode(layout: HomeLayoutPrefs): Map<String, String> = mapOf(
        TOP to when (layout.top) {
            HomeTop.ContinueWatching -> "continue"
            HomeTop.Off -> "off"
        },
        CARD_SIZE to when (layout.cardSize) {
            HomeCardSize.Comfortable -> "comfortable"
            HomeCardSize.Large -> "large"
        },
        SECTIONS to layout.sections.joinToString(separator = "|") { "${it.id.key}=${if (it.visible) 1 else 0}" },
    )

    /** [layout] as the [encode] map in a JSON object. */
    fun encodeToString(layout: HomeLayoutPrefs): String = json.encodeToString(
        serializer = mapSerializer,
        value = encode(layout = layout),
    )

    /** The layout in [value], or null when it holds none or isn't a JSON object of strings. */
    fun decodeFromString(value: String): HomeLayoutPrefs? = try {
        decode(values = json.decodeFromString(deserializer = mapSerializer, string = value))
    } catch (_: IllegalArgumentException) {
        null
    }

    fun decode(values: Map<String, String?>): HomeLayoutPrefs? {
        if (values[SECTIONS] == null && values[TOP] == null && values[CARD_SIZE] == null) return null
        val sections = values[SECTIONS]
            .orEmpty()
            .split("|")
            .mapNotNull { entry ->
                val key = entry.substringBeforeLast("=", missingDelimiterValue = "")
                val id = HomeSectionId.fromKey(key = key) ?: return@mapNotNull null
                HomeSectionPref(
                    id = id,
                    visible = entry.substringAfterLast("=") != "0",
                )
            }
        return HomeLayoutPrefs(
            top = if (values[TOP] == "off") HomeTop.Off else HomeTop.ContinueWatching,
            cardSize = if (values[CARD_SIZE] == "large") HomeCardSize.Large else HomeCardSize.Comfortable,
            sections = sections,
        )
    }
}
