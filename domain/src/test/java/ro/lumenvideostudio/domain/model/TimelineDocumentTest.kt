package ro.lumenvideostudio.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TimelineDocumentTest {
    private val videoTrack = TimelineTrack(
        id = "video-1",
        projectId = "project",
        name = "Video",
        type = TimelineTrackType.VIDEO,
        order = 0
    )
    private val audioTrack = TimelineTrack(
        id = "audio-1",
        projectId = "project",
        name = "Audio",
        type = TimelineTrackType.AUDIO,
        order = 1
    )
    private val videoClip = TimelineClip(
        id = "clip-1",
        projectId = "project",
        trackId = "video-1",
        type = TimelineClipType.VIDEO,
        sourceUri = "content://video/1",
        displayName = "shot.mp4",
        timelineStartMs = 2_000L,
        sourceStartMs = 1_000L,
        sourceEndMs = 11_000L
    )

    @Test
    fun storesIndependentTracksAndOverlappingClips() {
        val document = TimelineDocument()
            .addTrack(videoTrack)
            .addTrack(audioTrack)
            .addClip(videoClip)
            .addClip(
                TimelineClip(
                    id = "music-1",
                    projectId = "project",
                    trackId = "audio-1",
                    type = TimelineClipType.AUDIO,
                    sourceUri = "content://audio/1",
                    displayName = "music.mp3",
                    timelineStartMs = 0L,
                    sourceStartMs = 0L,
                    sourceEndMs = 20_000L
                )
            )

        assertEquals(2, document.tracks.size)
        assertEquals(2, document.clips.size)
        assertEquals(12_000L, document.clips.first { it.id == "clip-1" }.timelineEndMs)
    }

    @Test
    fun movingClipChangesItsTimelinePositionWithoutChangingSourceTrim() {
        val document = TimelineDocument()
            .addTrack(videoTrack)
            .addClip(videoClip)
            .moveClip("clip-1", 7_000L)

        val moved = document.clips.single()
        assertEquals(7_000L, moved.timelineStartMs)
        assertEquals(1_000L, moved.sourceStartMs)
        assertEquals(11_000L, moved.sourceEndMs)
    }

    @Test
    fun splitCreatesTwoAdjacentClipsWithContinuousSourceRanges() {
        val document = TimelineDocument()
            .addTrack(videoTrack)
            .addClip(videoClip)
            .splitClip("clip-1", 6_000L)

        val parts = document.clips.sortedBy(TimelineClip::timelineStartMs)
        assertEquals(2, parts.size)
        assertEquals(1_000L, parts[0].sourceStartMs)
        assertEquals(5_000L, parts[0].sourceEndMs)
        assertEquals(5_000L, parts[1].sourceStartMs)
        assertEquals(11_000L, parts[1].sourceEndMs)
        assertEquals(6_000L, parts[1].timelineStartMs)
    }

    @Test
    fun rejectsClipOnWrongTrackType() {
        assertThrows(IllegalArgumentException::class.java) {
            TimelineDocument()
                .addTrack(audioTrack)
                .addClip(videoClip.copy(trackId = "audio-1"))
        }
    }
}
