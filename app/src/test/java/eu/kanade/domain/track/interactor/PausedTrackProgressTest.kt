package eu.kanade.domain.track.interactor

import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.domain.track.store.DelayedTrackingStore
import eu.kanade.tachiyomi.data.track.TrackerManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.track.interactor.GetTracks
import tachiyomi.domain.track.model.Track

// KMK -->
class PausedTrackProgressTest {
    private val manga = mockk<Manga>()
    private val getManga = mockk<GetManga> {
        coEvery { await(42L) } returns manga
    }
    private val trackPreferences = mockk<TrackPreferences> {
        every { isTrackProgressPaused(manga) } returns true
    }

    @Test
    fun `refreshing a paused series does not mark its earlier chapters read`() = runBlocking {
        val getChapters = mockk<GetChaptersByMangaId>()
        val remoteTrack = mockk<Track> {
            every { lastChapterRead } returns 6.0
        }
        val sync = SyncChapterProgressWithTrack(mockk(), mockk(), getChapters, getManga, trackPreferences)

        assertNull(sync.sync(42L, remoteTrack, mockk()))
        coVerify(exactly = 0) { getChapters.await(42L) }
    }

    @Test
    fun `a paused series discards queued progress without contacting its tracker`() = runBlocking {
        val track = mockk<Track> {
            every { id } returns 9L
        }
        val getTracks = mockk<GetTracks> {
            coEvery { await(42L) } returns listOf(track)
        }
        val trackerManager = mockk<TrackerManager>()
        val queue = mockk<DelayedTrackingStore>(relaxUnitFun = true)
        val trackChapter = TrackChapter(getTracks, trackerManager, mockk(), queue, getManga, trackPreferences)

        trackChapter.await(mockk(), 42L, 6.0, setupJobOnFailure = false)

        verify { queue.remove(9L) }
        verify(exactly = 0) { trackerManager.get(any()) }
    }
}
// KMK <--
