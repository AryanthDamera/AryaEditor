package com.arya.videoeditor

import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * Platform-independent editing model. UI and Media3 code should translate this model
 * into preview/export operations; timeline math stays deterministic and testable.
 */
enum class CanvasPreset(val width: Int, val height: Int) {
    LANDSCAPE_16_9(1920, 1080),
    PORTRAIT_9_16(1080, 1920),
    SQUARE_1_1(1080, 1080),
    CLASSIC_4_3(1440, 1080),
    CINEMA_21_9(2560, 1080)
}

enum class TransitionType { NONE, FADE, WIPE, SLIDE, ZOOM }
enum class FilterPreset { NONE, WARM, COOL, VINTAGE, MONOCHROME, CINEMATIC, FADE }

data class ColorAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val temperature: Float = 0f
) {
    fun isValid(): Boolean =
        brightness in -1f..1f &&
        contrast in 0f..2f &&
        saturation in 0f..2f &&
        temperature in -1f..1f
}

data class ClipSegment(
    val id: String = UUID.randomUUID().toString(),
    val sourceUri: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1f,
    val rotationDegrees: Int = 0,
    val volume: Float = 1f,
    val filter: FilterPreset = FilterPreset.NONE,
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val transitionAfter: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 0L
) {
    val sourceLengthMs: Long get() = (trimEndMs - trimStartMs).coerceAtLeast(0L)
    val timelineDurationMs: Long
        get() = if (speed > 0f) (sourceLengthMs / speed).toLong() else 0L

    fun validationErrors(): List<String> = buildList {
        if (sourceUri.isBlank()) add("Clip source is missing")
        if (sourceDurationMs <= 0L) add("Clip duration must be positive")
        if (trimStartMs < 0L || trimEndMs > sourceDurationMs || trimEndMs <= trimStartMs) {
            add("Clip trim range is invalid")
        }
        if (speed !in 0.25f..4f) add("Clip speed must be between 0.25x and 4x")
        if (rotationDegrees % 90 != 0) add("Rotation must be a multiple of 90 degrees")
        if (volume !in 0f..1f) add("Clip volume must be between 0 and 1")
        if (!adjustments.isValid()) add("Color adjustment values are out of range")
        if (transitionDurationMs < 0L || transitionDurationMs > timelineDurationMs) {
            add("Transition duration is invalid")
        }
    }
}

data class AudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val sourceUri: String,
    val startAtMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long,
    val volume: Float = 1f,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val muted: Boolean = false
) {
    fun validationErrors(): List<String> = buildList {
        if (sourceUri.isBlank()) add("Audio source is missing")
        if (startAtMs < 0L || trimStartMs < 0L || trimEndMs <= trimStartMs) {
            add("Audio timing is invalid")
        }
        if (volume !in 0f..1f) add("Audio volume must be between 0 and 1")
        if (fadeInMs < 0L || fadeOutMs < 0L ||
            fadeInMs + fadeOutMs > trimEndMs - trimStartMs
        ) add("Audio fade duration is invalid")
    }
}

data class TextOverlayModel(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startAtMs: Long = 0L,
    val endAtMs: Long,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.85f,
    val fontSizeSp: Float = 28f,
    val colorArgb: Long = 0xFFFFFFFF,
    val bold: Boolean = true
) {
    fun validationErrors(): List<String> = buildList {
        if (text.isBlank()) add("Text overlay cannot be empty")
        if (startAtMs < 0L || endAtMs <= startAtMs) add("Text overlay timing is invalid")
        if (normalizedX !in 0f..1f || normalizedY !in 0f..1f) {
            add("Text overlay position must be within the canvas")
        }
        if (fontSizeSp !in 8f..160f) add("Text size must be between 8sp and 160sp")
    }
}

data class ExportSettings(
    val width: Int = 1920,
    val height: Int = 1080,
    val frameRate: Int = 30,
    val bitrateBitsPerSecond: Int = 8_000_000
) {
    fun validationErrors(): List<String> = buildList {
        if (width !in 144..3840 || height !in 144..3840) add("Export dimensions are unsupported")
        if (frameRate !in 24..60) add("Frame rate must be between 24 and 60 FPS")
        if (bitrateBitsPerSecond !in 500_000..80_000_000) add("Export bitrate is out of range")
    }
}

data class EditorProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Project",
    val canvas: CanvasPreset = CanvasPreset.LANDSCAPE_16_9,
    val clips: List<ClipSegment> = emptyList(),
    val audioTracks: List<AudioTrack> = emptyList(),
    val textOverlays: List<TextOverlayModel> = emptyList(),
    val exportSettings: ExportSettings = ExportSettings(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val durationMs: Long get() = TimelineMath.totalDuration(clips)

    fun validationErrors(): List<String> = buildList {
        if (name.isBlank()) add("Project name cannot be empty")
        if (clips.isEmpty()) add("Add at least one video clip")
        clips.forEachIndexed { index, clip ->
            clip.validationErrors().forEach { add("Clip ${index + 1}: $it") }
        }
        audioTracks.forEachIndexed { index, track ->
            track.validationErrors().forEach { add("Audio ${index + 1}: $it") }
        }
        textOverlays.forEachIndexed { index, overlay ->
            overlay.validationErrors().forEach { add("Text ${index + 1}: $it") }
        }
        exportSettings.validationErrors().forEach(::add)
    }
}

data class TimelineClipPosition(
    val clipId: String,
    val startMs: Long,
    val endMs: Long
)

data class SourcePosition(val clipId: String, val sourcePositionMs: Long)

/** Pure timeline calculations, including speed-adjusted clip placement and source seeking. */
object TimelineMath {
    fun positions(clips: List<ClipSegment>): List<TimelineClipPosition> {
        var cursor = 0L
        return clips.map { clip ->
            val start = cursor
            cursor += clip.timelineDurationMs
            TimelineClipPosition(clip.id, start, cursor)
        }
    }

    fun totalDuration(clips: List<ClipSegment>): Long =
        clips.sumOf { it.timelineDurationMs }

    fun sourcePositionAt(
        clips: List<ClipSegment>,
        timelinePositionMs: Long
    ): SourcePosition? {
        if (clips.isEmpty()) return null
        val safePosition = timelinePositionMs.coerceIn(0L, max(0L, totalDuration(clips) - 1L))
        val positions = positions(clips)
        val index = positions.indexOfFirst { safePosition >= it.startMs && safePosition < it.endMs }
        if (index < 0) return null
        val clip = clips[index]
        val localTimelineMs = safePosition - positions[index].startMs
        val sourceOffset = (localTimelineMs * clip.speed).toLong()
        return SourcePosition(
            clipId = clip.id,
            sourcePositionMs = min(clip.trimEndMs - 1L, clip.trimStartMs + sourceOffset)
                .coerceAtLeast(clip.trimStartMs)
        )
    }

    fun reorder(clips: List<ClipSegment>, fromIndex: Int, toIndex: Int): List<ClipSegment> {
        if (fromIndex !in clips.indices || toIndex !in clips.indices || fromIndex == toIndex) {
            return clips
        }
        return clips.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }

    fun split(clip: ClipSegment, sourcePositionMs: Long): Pair<ClipSegment, ClipSegment>? {
        if (sourcePositionMs <= clip.trimStartMs || sourcePositionMs >= clip.trimEndMs) return null
        val left = clip.copy(trimEndMs = sourcePositionMs, transitionAfter = TransitionType.NONE,
            transitionDurationMs = 0L)
        val right = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = sourcePositionMs,
            transitionAfter = clip.transitionAfter
        )
        return left to right
    }
}
