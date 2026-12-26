package app.deference.embycl.data.remote.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * Emby's item JSON. Saved downloads also store their item snapshot in this shape, so changing a field name or
 * default breaks existing downloads.
 */
@Serializable
internal data class EmbyItemDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String = "Untitled",
    @SerialName("Type") val type: String = "",
    @SerialName("MediaType") val mediaType: String? = null,
    @SerialName("Container") val container: String? = null,
    @SerialName("CollectionType") val collectionType: String? = null,
    @SerialName("IsFolder") val isFolder: Boolean = false,
    @SerialName("Overview") val overview: String? = null,
    @SerialName("Genres") val genres: List<String> = emptyList(),
    @SerialName("ProductionYear") val productionYear: Int? = null,
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("CommunityRating") val communityRating: Float? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("SeriesName") val seriesName: String? = null,
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("SeasonName") val seasonName: String? = null,
    @SerialName("SeasonId") val seasonId: String? = null,
    @SerialName("ParentId") val parentId: String? = null,
    @SerialName("IndexNumber") val indexNumber: Int? = null,
    @SerialName("ParentIndexNumber") val parentIndexNumber: Int? = null,
    @SerialName("ImageTags") val imageTags: Map<String, String> = emptyMap(),
    @SerialName("BackdropImageTags") val backdropImageTags: List<String> = emptyList(),
    @SerialName("ParentBackdropItemId") val parentBackdropItemId: String? = null,
    @SerialName("ParentBackdropImageTags") val parentBackdropImageTags: List<String> = emptyList(),
    @SerialName("ParentLogoItemId") val parentLogoItemId: String? = null,
    @SerialName("ParentLogoImageTag") val parentLogoImageTag: String? = null,
    @SerialName("SeriesPrimaryImageTag") val seriesPrimaryImageTag: String? = null,
    @SerialName("PremiereDate") val premiereDate: Instant? = null,
    @SerialName("MediaStreams") val mediaStreams: List<EmbyMediaStreamDto> = emptyList(),
    @SerialName("People") val people: List<EmbyPersonDto> = emptyList(),
    @SerialName("UserData") val userData: EmbyUserDataDto? = null,
    @SerialName("ServerId") val serverId: String? = null,
    @SerialName("CanDownload") val canDownload: Boolean? = null,
    @SerialName("MediaSources") val mediaSources: List<EmbyMediaSourceDto> = emptyList(),
    @SerialName("PartCount") val partCount: Int? = null,
)
