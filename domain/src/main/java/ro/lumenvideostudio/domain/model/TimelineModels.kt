package ro.lumenvideostudio.domain.model

enum class TimelineTrackType {
    VIDEO,
    OVERLAY,
    AUDIO,
    TEXT
}

enum class TimelineClipType {
    VIDEO,
    IMAGE,
    AUDIO,
    TEXT
}

data class TimelineTrack(
    val id: String,
    val projectId: String,
    val name: String,
    val type: TimelineTrackType,
    val order: Int,
    val isMuted: Boolean = false,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val volumePercent: Int = 100
) {
    init {
        require(id.isNotBlank() && projectId.isNotBlank()) { "Track identifiers are required." }
        require(name.isNotBlank()) { "Track name is required." }
        require(order >= 0) { "Track order cannot be negative." }
        require(volumePercent in 0..100) { "Track volume must be between 0 and 100 percent." }
    }
}

data class TimelineClip(
    val id: String,
    val projectId: String,
    val trackId: String,
    val type: TimelineClipType,
    val sourceUri: String?,
    val displayName: String,
    val timelineStartMs: Long,
    val sourceStartMs: Long,
    val sourceEndMs: Long,
    val text: String? = null
) {
    init {
        require(id.isNotBlank() && projectId.isNotBlank() && trackId.isNotBlank()) {
            "Timeline clip identifiers are required."
        }
        require(displayName.isNotBlank()) { "Timeline clip name is required." }
        require(timelineStartMs >= 0L) { "Timeline position cannot be negative." }
        require(sourceStartMs >= 0L && sourceEndMs > sourceStartMs) {
            "Timeline clip source range is invalid."
        }
        if (type == TimelineClipType.TEXT) {
            require(!text.isNullOrBlank()) { "Text clips require text content." }
        } else {
            require(!sourceUri.isNullOrBlank()) { "Media clips require a source URI." }
        }
    }

    val durationMs: Long
        get() = sourceEndMs - sourceStartMs

    val timelineEndMs: Long
        get() = timelineStartMs + durationMs

    fun moveTo(positionMs: Long): TimelineClip {
        require(positionMs >= 0L) { "Timeline position cannot be negative." }
        return copy(timelineStartMs = positionMs)
    }

    fun trimSource(startMs: Long, endMs: Long): TimelineClip {
        require(startMs >= 0L && startMs < endMs) { "Source trim range is invalid." }
        return copy(sourceStartMs = startMs, sourceEndMs = endMs)
    }

    fun splitAt(projectPositionMs: Long): Pair<TimelineClip, TimelineClip> {
        require(projectPositionMs > timelineStartMs && projectPositionMs < timelineEndMs) {
            "Split position must be inside the timeline clip."
        }
        val leftDuration = projectPositionMs - timelineStartMs
        val sourceSplit = sourceStartMs + leftDuration
        val left = copy(sourceEndMs = sourceSplit)
        val right = copy(
            id = "$id-split-$projectPositionMs",
            timelineStartMs = projectPositionMs,
            sourceStartMs = sourceSplit
        )
        return left to right
    }
}

data class TimelineDocument(
    val tracks: List<TimelineTrack> = emptyList(),
    val clips: List<TimelineClip> = emptyList()
) {
    fun addTrack(track: TimelineTrack): TimelineDocument {
        require(tracks.none { it.id == track.id }) { "Track already exists." }
        require(tracks.all { it.projectId == track.projectId }) { "Tracks must belong to one project." }
        return copy(tracks = (tracks + track).sortedBy(TimelineTrack::order))
    }

    fun addClip(clip: TimelineClip): TimelineDocument {
        require(clips.none { it.id == clip.id }) { "Timeline clip already exists." }
        val track = requireNotNull(tracks.firstOrNull { it.id == clip.trackId }) {
            "Timeline track does not exist."
        }
        require(track.projectId == clip.projectId) { "Timeline clip belongs to a different project." }
        require(
            when (track.type) {
                TimelineTrackType.VIDEO -> clip.type == TimelineClipType.VIDEO
                TimelineTrackType.OVERLAY -> clip.type == TimelineClipType.VIDEO || clip.type == TimelineClipType.IMAGE
                TimelineTrackType.AUDIO -> clip.type == TimelineClipType.AUDIO
                TimelineTrackType.TEXT -> clip.type == TimelineClipType.TEXT
            }
        ) { "Timeline clip type does not match its track." }
        return copy(clips = clips + clip)
    }

    fun moveClip(clipId: String, positionMs: Long): TimelineDocument {
        val clip = requireNotNull(clips.firstOrNull { it.id == clipId }) {
            "Timeline clip does not exist."
        }
        return copy(clips = clips.map { if (it.id == clipId) clip.moveTo(positionMs) else it })
    }

    fun splitClip(clipId: String, projectPositionMs: Long): TimelineDocument {
        val clip = requireNotNull(clips.firstOrNull { it.id == clipId }) {
            "Timeline clip does not exist."
        }
        val (left, right) = clip.splitAt(projectPositionMs)
        return copy(clips = clips.filterNot { it.id == clipId } + left + right)
    }
}
