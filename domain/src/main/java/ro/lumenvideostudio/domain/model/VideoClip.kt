package ro.lumenvideostudio.domain.model

data class VideoClip(
    val id: String,
    val projectId: String,
    val sourceUri: String,
    val displayName: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val order: Int
) {
    val trimmedDurationMs: Long
        get() = trimEndMs - trimStartMs

    fun withTrim(startMs: Long, endMs: Long): VideoClip {
        require(startMs >= 0L && startMs < endMs && endMs <= durationMs) {
            "Trim points must be within the clip duration."
        }
        return copy(trimStartMs = startMs, trimEndMs = endMs)
    }
}
