# Multi-track editor implementation plan

## Product direction

Lumen Studio is moving from an ordered montage editor to a native Android nonlinear editor inspired by the workflow of CapCut. The timeline must show independent, stacked tracks. It must not present audio, text, and video as settings attached to one sequential clip list.

## Target editing workspace

1. **Preview** — portrait/landscape preview canvas, play/pause, playhead timecode, fit/fill.
2. **Main video track** — independently positioned video clips; split at playhead, trim either edge, drag to reorder, delete, duplicate.
3. **Overlay video/image tracks** — additional video and image clips positioned above the main track, with independent start/end times.
4. **Audio tracks** — multiple independent audio clips below video, each with start offset, trim, gain, mute, fade-in and fade-out.
5. **Text tracks** — independent timed text clips, with edit, duration, position, style and layer order.
6. **Timeline navigation** — horizontal zoom, scroll, snapping, selection, multi-track playhead and contextual editing toolbar.
7. **Project persistence** — all track and clip positions survive closing/reopening the project.
8. **Composition export** — render the same layered timeline the preview shows, with audio mixed in parallel and video/image/text layers composited at their timeline positions.

## Data model requirements

- Replace the implicit single ordered montage with explicit `TimelineTrack` and `TimelineClip` domain concepts.
- Every timeline clip needs a stable ID, track ID, media URI/type, timeline start, source in/out points, duration, and optional transform/effect metadata.
- Tracks need stable IDs, type (video, overlay, audio, text), display order, mute/visibility/lock state and volume where applicable.
- Keep project media assets as a reusable bin; adding an asset to the timeline creates a separate timeline clip and must not move or delete the source.
- Migrate existing projects non-destructively: old video clips become sequential clips on the primary video track; audio tracks become clips on an audio track; text overlays become clips on a text track. Preserve source URIs, trim points, settings and project IDs.
- Do not remove the existing database tables until migration and export parity are verified.

## Implementation phases

### Phase 1 — timeline foundation
- Add explicit track and timeline-clip entities, Room relations, DAO methods and repository APIs.
- Add a Room migration that preserves all version 3 projects and converts their current clip/audio/overlay records.
- Add domain validation and unit tests for non-overlapping IDs, non-negative positions, source trim ranges, clip movement and track ordering.

### Phase 2 — editing workspace
- Replace the sequential clip chip row with a vertically stacked, horizontally scrollable timeline.
- Draw a shared time ruler and playhead across every track.
- Support track selection, clip selection, drag movement, edge trimming and split-at-playhead.
- Keep a media bin and add-to-track actions for video, photos, audio and text.

### Phase 3 — synchronized preview
- Build preview playback from the timeline composition rather than only the selected source clip.
- Synchronize video layers, image layers, text and audio against one project clock.
- Add playback tests for clips starting later than project time zero and for overlapping layers.

### Phase 4 — export parity
- Build Media3 Composition sequences from timeline positions and track layers.
- Mix independent audio clips in parallel; composite overlay video, still images and text.
- Ensure preview and exported output use the same timeline timing, trims, transforms and effects.
- Verify export cancellation, progress and output duration.

### Phase 5 — quality and device verification
- Test project migration from the current schema, app restart, URI permission loss, large media, mixed codecs, portrait/landscape sources, overlapping audio and export failures.
- Run unit tests, lint and debug APK build in CI.
- Do not mark the editor complete until the user can create, edit, save, reopen and export a genuinely layered project on a device.

## Current baseline and known gap

The current 0.4.0 implementation is a single ordered video/image montage with separate audio-track and text-overlay settings. It previews one selected clip and exports a sequential composition. It is not yet a multi-track nonlinear editor. The existing CI build is green, but that only verifies compilation, unit-test tasks, lint and APK packaging; it does not prove multi-track editing or device playback.
