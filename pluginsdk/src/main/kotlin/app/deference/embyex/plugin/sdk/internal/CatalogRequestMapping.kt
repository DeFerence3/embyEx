package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.enums.SectionKindParcel
import app.deference.embyex.plugin.request.ChildrenRequestParcel
import app.deference.embyex.plugin.request.ItemRequestParcel
import app.deference.embyex.plugin.request.LibrariesRequestParcel
import app.deference.embyex.plugin.request.SearchRequestParcel
import app.deference.embyex.plugin.request.SectionRequestParcel
import app.deference.embyex.plugin.request.UserStateRequestParcel
import app.deference.embyex.plugin.sdk.model.HomeSection
import app.deference.embyex.plugin.sdk.request.ChildrenRequest
import app.deference.embyex.plugin.sdk.request.ItemRequest
import app.deference.embyex.plugin.sdk.request.LibrariesRequest
import app.deference.embyex.plugin.sdk.request.SearchRequest
import app.deference.embyex.plugin.sdk.request.SectionRequest
import app.deference.embyex.plugin.sdk.request.UserStateRequest

internal fun LibrariesRequest.toParcel(requestId: Long): LibrariesRequestParcel =
    LibrariesRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
    }

internal fun LibrariesRequestParcel.toRequest(): LibrariesRequest = LibrariesRequest(accountId = accountId.requireId())

internal fun SectionRequest.toParcel(requestId: Long): SectionRequestParcel = SectionRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.kind = when (section) {
        HomeSection.ContinueWatching -> SectionKindParcel.CONTINUE_WATCHING
        is HomeSection.LatestInLibrary -> SectionKindParcel.LATEST_IN_LIBRARY
        HomeSection.Favorites -> SectionKindParcel.FAVORITES
    }
    parcel.libraryId = (section as? HomeSection.LatestInLibrary)?.libraryId
    parcel.startIndex = startIndex
    parcel.limit = limit
}

internal fun SectionRequestParcel.toRequest(): SectionRequest = SectionRequest(
    accountId = accountId.requireId(),
    section = when (kind) {
        SectionKindParcel.CONTINUE_WATCHING -> HomeSection.ContinueWatching
        SectionKindParcel.LATEST_IN_LIBRARY -> HomeSection.LatestInLibrary(libraryId = libraryId.requireId())
        SectionKindParcel.FAVORITES -> HomeSection.Favorites
        else -> throw unsupportedValue()
    },
    startIndex = startIndex.requireNonNegative(),
    limit = limit.requirePositive(),
)

internal fun ChildrenRequest.toParcel(requestId: Long): ChildrenRequestParcel = ChildrenRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.parentId = parentId
    parcel.startIndex = startIndex
    parcel.limit = limit
}

internal fun ChildrenRequestParcel.toRequest(): ChildrenRequest = ChildrenRequest(
    accountId = accountId.requireId(),
    parentId = parentId.requireId(),
    startIndex = startIndex.requireNonNegative(),
    limit = limit.requirePositive(),
)

internal fun SearchRequest.toParcel(requestId: Long): SearchRequestParcel = SearchRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.term = term
    parcel.startIndex = startIndex
    parcel.limit = limit
}

internal fun SearchRequestParcel.toRequest(): SearchRequest = SearchRequest(
    accountId = accountId.requireId(),
    term = term.requireText(),
    startIndex = startIndex.requireNonNegative(),
    limit = limit.requirePositive(),
)

internal fun ItemRequest.toParcel(requestId: Long): ItemRequestParcel = ItemRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.itemId = itemId
}

internal fun ItemRequestParcel.toRequest(): ItemRequest = ItemRequest(
    accountId = accountId.requireId(),
    itemId = itemId.requireId(),
)

internal fun UserStateRequest.toParcel(requestId: Long): UserStateRequestParcel =
    UserStateRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
        parcel.itemId = itemId
        parcel.kind = kind.toParcel()
        parcel.value = value
    }

internal fun UserStateRequestParcel.toRequest(): UserStateRequest = UserStateRequest(
    accountId = accountId.requireId(),
    itemId = itemId.requireId(),
    kind = kind.toUserStateKind() ?: throw unsupportedValue(),
    value = value,
)
