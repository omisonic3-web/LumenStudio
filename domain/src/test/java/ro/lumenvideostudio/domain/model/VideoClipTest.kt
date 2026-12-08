package ro.lumenvideostudio.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VideoClipTest {
    private val clip = VideoClip(
        id = "clip",
        projectId = "project",
        sourceUri = "content://media/1",
        displayName = "take.mp4",
        durationMs = 10_000L,
        trimStartMs = 0L,
        trimEndMs = 10_000L,
        order = 0
    )

    @Test
    fun withTrimUpdatesRangeAndDuration() {
        val trimmed = clip.withTrim(1_500L, 7_000L)

        assertEquals(1_500L, trimmed.trimStartMs)
        assertEquals(7_000L, trimmed.trimEndMs)
        assertEquals(5_500L, trimmed.trimmedDurationMs)
    }

    @Test
    fun withTrimRejectsEmptyOrOutOfBoundsRanges() {
        assertThrows(IllegalArgumentException::class.java) { clip.withTrim(4_000L, 4_000L) }
        assertThrows(IllegalArgumentException::class.java) { clip.withTrim(-1L, 4_000L) }
        assertThrows(IllegalArgumentException::class.java) { clip.withTrim(0L, 10_001L) }
    }

    @Test
    fun moveClipReordersAndNormalizesPositions() {
        val project = projectWithThreeClips()

        val reordered = project.moveClip("second", -1)

        assertEquals(listOf("second", "first", "third"), reordered.clips.map(VideoClip::id))
        assertEquals(listOf(0, 1, 2), reordered.clips.map(VideoClip::order))
    }

    @Test
    fun moveClipKeepsBoundaryClipsInPlaceAndRejectsUnknownClips() {
        val project = projectWithThreeClips()

        assertEquals(project.clips.map(VideoClip::id), project.moveClip("first", -1).clips.map(VideoClip::id))
        assertThrows(IllegalArgumentException::class.java) { project.moveClip("missing", 1) }
        assertThrows(IllegalArgumentException::class.java) { project.moveClip("first", 2) }
    }

    private fun projectWithThreeClips() = VideoProject(
        id = "project",
        name = "Project",
        createdAtMs = 0L,
        updatedAtMs = 0L,
        clips = listOf(
            clip.copy(id = "first", order = 0),
            clip.copy(id = "second", order = 1),
            clip.copy(id = "third", order = 2)
        )
    )
}
