package ro.lumenvideostudio.domain.model

enum class ClipMediaType {
    VIDEO,
    IMAGE
}

enum class TransitionType {
    NONE,
    FADE
}

enum class ColorFilter {
    NORMAL,
    GRAYSCALE,
    INVERT,
    BRIGHT
}

enum class ExportProfile {
    BALANCED_1080P,
    FAST_720P,
    ORIGINAL_RESOLUTION
}

data class TextOverlayElement(
    val id: String,
    val projectId: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val positionX: Float,
    val positionY: Float
)

data class AudioTrack(
    val id: String,
    val projectId: String,
    val sourceUri: String,
    val displayName: String,
    val durationMs: Long,
    val volumePercent: Int,
    val fadeInMs: Long,
    val fadeOutMs: Long
)
