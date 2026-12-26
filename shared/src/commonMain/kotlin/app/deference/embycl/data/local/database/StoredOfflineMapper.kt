package app.deference.embycl.data.local.database

import app.deference.embycl.data.remote.emby.EmbyModelMapper
import app.deference.embycl.domain.model.download.DownloadSource
import app.deference.embycl.domain.model.download.DownloadSubtitle
import app.deference.embycl.domain.model.download.PlaybackSyncJournal

/** Maps the offline catalog's stored JSON to domain models and back. */
internal object StoredOfflineMapper {
    fun source(source: StoredDownloadSource): DownloadSource = DownloadSource(
        key = source.key,
        name = source.name,
        container = source.container,
        sizeBytes = source.sizeBytes,
        runtime = source.runTimeTicks?.let { EmbyModelMapper.duration(ticks = it) },
        streams = source.streams.map { EmbyModelMapper.stream(stream = it) },
        subtitles = source.subtitles.map { subtitle ->
            DownloadSubtitle(
                stream = EmbyModelMapper.stream(stream = subtitle.stream),
                availability = subtitle.availability,
                format = subtitle.format,
            )
        },
    )

    fun storedSource(source: DownloadSource): StoredDownloadSource = StoredDownloadSource(
        key = source.key,
        name = source.name,
        container = source.container,
        sizeBytes = source.sizeBytes,
        runTimeTicks = source.runtime?.let { EmbyModelMapper.ticks(duration = it) },
        streams = source.streams.map { EmbyModelMapper.streamDto(stream = it) },
        subtitles = source.subtitles.map { subtitle ->
            StoredDownloadSubtitle(
                stream = EmbyModelMapper.streamDto(stream = subtitle.stream),
                availability = subtitle.availability,
                format = subtitle.format,
            )
        },
    )

    fun journal(journal: StoredSyncJournal): PlaybackSyncJournal = PlaybackSyncJournal(
        block = journal.block,
        serverState = journal.serverState?.let { EmbyModelMapper.userData(userData = it) },
        attempt = journal.attempt,
    )

    fun storedJournal(journal: PlaybackSyncJournal): StoredSyncJournal = StoredSyncJournal(
        block = journal.block,
        serverState = journal.serverState?.let { EmbyModelMapper.userDataDto(userData = it) },
        attempt = journal.attempt,
    )
}
