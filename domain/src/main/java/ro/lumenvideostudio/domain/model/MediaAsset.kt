package ro.lumenvideostudio.domain.model

data class MediaAsset(
    val id: String,
    val projectId: String,
    val sourceUri: String,
    val displayName: String,
    val mimeType: String,
    val mediaType: MediaAssetType,
    val sizeBytes: Long,
    val durationMs: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val importedAtMs: Long
)

enum class MediaAssetType {
    IMAGE,
    AUDIO,
    VIDEO
}
