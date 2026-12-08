package ro.lumenvideostudio.domain.model

data class VideoProject(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val clips: List<VideoClip>,
    val overlays: List<TextOverlayElement> = emptyList(),
    val audioTracks: List<AudioTrack> = emptyList(),
    val exportProfile: ExportProfile = ExportProfile.BALANCED_1080P,
    val mediaAssets: List<MediaAsset> = emptyList()
) {
    fun moveClip(clipId: String, offset: Int): VideoProject {
        require(offset == -1 || offset == 1) { "Clips can be moved one position at a time." }
        val orderedClips = clips.sortedBy(VideoClip::order).toMutableList()
        val currentIndex = orderedClips.indexOfFirst { it.id == clipId }
        require(currentIndex >= 0) { "Clip does not belong to this project." }
        val targetIndex = (currentIndex + offset).coerceIn(0, orderedClips.lastIndex)
        if (targetIndex == currentIndex) return copy(clips = orderedClips)

        val movedClip = orderedClips.removeAt(currentIndex)
        orderedClips.add(targetIndex, movedClip)
        return copy(clips = orderedClips.mapIndexed { index, clip -> clip.copy(order = index) })
    }
}
