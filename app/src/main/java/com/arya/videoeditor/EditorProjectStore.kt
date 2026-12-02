package com.arya.videoeditor

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned local project persistence. Stores only stable URI strings and edit metadata;
 * media files remain in their original locations and are never duplicated.
 */
class EditorProjectStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "arya_editor_projects_v1",
        Context.MODE_PRIVATE
    )

    fun save(project: EditorProject) {
        require(project.name.isNotBlank()) { "Project name cannot be empty" }
        val normalized = project.copy(updatedAtMs = System.currentTimeMillis())
        val projects = readAll().filterNot { it.id == normalized.id }.toMutableList()
        projects.add(normalized)
        val root = JSONObject().put("schemaVersion", SCHEMA_VERSION).put(
            "projects",
            JSONArray().apply { projects.sortedByDescending { it.updatedAtMs }.forEach { put(it.toJson()) } }
        )
        check(preferences.edit().putString(KEY_PROJECTS, root.toString()).commit()) {
            "Could not save project"
        }
    }

    fun load(projectId: String): EditorProject? =
        readAll().firstOrNull { it.id == projectId }

    fun list(): List<EditorProject> = readAll().sortedByDescending { it.updatedAtMs }

    fun delete(projectId: String): Boolean {
        val before = readAll()
        val after = before.filterNot { it.id == projectId }
        if (before.size == after.size) return false
        val root = JSONObject().put("schemaVersion", SCHEMA_VERSION).put(
            "projects",
            JSONArray().apply { after.forEach { put(it.toJson()) } }
        )
        return preferences.edit().putString(KEY_PROJECTS, root.toString()).commit()
    }

    private fun readAll(): List<EditorProject> {
        val raw = preferences.getString(KEY_PROJECTS, null) ?: return emptyList()
        return try {
            val root = JSONObject(raw)
            if (root.optInt("schemaVersion", 0) != SCHEMA_VERSION) return emptyList()
            val array = root.optJSONArray("projects") ?: return emptyList()
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    runCatching { add(item.toEditorProject()) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun EditorProject.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("canvas", canvas.name)
        put("updatedAtMs", updatedAtMs)
        put("export", JSONObject().apply {
            put("width", exportSettings.width)
            put("height", exportSettings.height)
            put("frameRate", exportSettings.frameRate)
            put("bitrate", exportSettings.bitrateBitsPerSecond)
        })
        put("clips", JSONArray().apply {
            clips.forEach { clip ->
                put(JSONObject().apply {
                    put("id", clip.id)
                    put("uri", clip.sourceUri)
                    put("duration", clip.sourceDurationMs)
                    put("trimStart", clip.trimStartMs)
                    put("trimEnd", clip.trimEndMs)
                    put("speed", clip.speed.toDouble())
                    put("rotation", clip.rotationDegrees)
                    put("volume", clip.volume.toDouble())
                    put("filter", clip.filter.name)
                    put("transition", clip.transitionAfter.name)
                    put("transitionDuration", clip.transitionDurationMs)
                    put("adjustments", JSONObject().apply {
                        put("brightness", clip.adjustments.brightness.toDouble())
                        put("contrast", clip.adjustments.contrast.toDouble())
                        put("saturation", clip.adjustments.saturation.toDouble())
                        put("temperature", clip.adjustments.temperature.toDouble())
                    })
                })
            }
        })
        put("audioTracks", JSONArray().apply {
            audioTracks.forEach { track ->
                put(JSONObject().apply {
                    put("id", track.id)
                    put("uri", track.sourceUri)
                    put("startAt", track.startAtMs)
                    put("trimStart", track.trimStartMs)
                    put("trimEnd", track.trimEndMs)
                    put("volume", track.volume.toDouble())
                    put("fadeIn", track.fadeInMs)
                    put("fadeOut", track.fadeOutMs)
                    put("muted", track.muted)
                })
            }
        })
        put("textOverlays", JSONArray().apply {
            textOverlays.forEach { overlay ->
                put(JSONObject().apply {
                    put("id", overlay.id)
                    put("text", overlay.text)
                    put("startAt", overlay.startAtMs)
                    put("endAt", overlay.endAtMs)
                    put("x", overlay.normalizedX.toDouble())
                    put("y", overlay.normalizedY.toDouble())
                    put("fontSize", overlay.fontSizeSp.toDouble())
                    put("color", overlay.colorArgb)
                    put("bold", overlay.bold)
                })
            }
        })
    }

    private fun JSONObject.toEditorProject(): EditorProject {
        val export = optJSONObject("export") ?: JSONObject()
        val clipArray = optJSONArray("clips") ?: JSONArray()
        val audioArray = optJSONArray("audioTracks") ?: JSONArray()
        val textArray = optJSONArray("textOverlays") ?: JSONArray()
        val clips = buildList {
            for (i in 0 until clipArray.length()) {
                val item = clipArray.getJSONObject(i)
                val adjustments = item.optJSONObject("adjustments") ?: JSONObject()
                add(ClipSegment(
                    id = item.getString("id"),
                    sourceUri = item.getString("uri"),
                    sourceDurationMs = item.getLong("duration"),
                    trimStartMs = item.optLong("trimStart", 0L),
                    trimEndMs = item.optLong("trimEnd", item.getLong("duration")),
                    speed = item.optDouble("speed", 1.0).toFloat(),
                    rotationDegrees = item.optInt("rotation", 0),
                    volume = item.optDouble("volume", 1.0).toFloat(),
                    filter = enumValueOrDefault(item.optString("filter"), FilterPreset.NONE),
                    transitionAfter = enumValueOrDefault(item.optString("transition"), TransitionType.NONE),
                    transitionDurationMs = item.optLong("transitionDuration", 0L),
                    adjustments = ColorAdjustments(
                        brightness = adjustments.optDouble("brightness", 0.0).toFloat(),
                        contrast = adjustments.optDouble("contrast", 1.0).toFloat(),
                        saturation = adjustments.optDouble("saturation", 1.0).toFloat(),
                        temperature = adjustments.optDouble("temperature", 0.0).toFloat()
                    )
                ))
            }
        }
        val audio = buildList {
            for (i in 0 until audioArray.length()) {
                val item = audioArray.getJSONObject(i)
                add(AudioTrack(
                    id = item.getString("id"),
                    sourceUri = item.getString("uri"),
                    startAtMs = item.optLong("startAt", 0L),
                    trimStartMs = item.optLong("trimStart", 0L),
                    trimEndMs = item.getLong("trimEnd"),
                    volume = item.optDouble("volume", 1.0).toFloat(),
                    fadeInMs = item.optLong("fadeIn", 0L),
                    fadeOutMs = item.optLong("fadeOut", 0L),
                    muted = item.optBoolean("muted", false)
                ))
            }
        }
        val overlays = buildList {
            for (i in 0 until textArray.length()) {
                val item = textArray.getJSONObject(i)
                add(TextOverlayModel(
                    id = item.getString("id"),
                    text = item.getString("text"),
                    startAtMs = item.optLong("startAt", 0L),
                    endAtMs = item.getLong("endAt"),
                    normalizedX = item.optDouble("x", 0.5).toFloat(),
                    normalizedY = item.optDouble("y", 0.85).toFloat(),
                    fontSizeSp = item.optDouble("fontSize", 28.0).toFloat(),
                    colorArgb = item.optLong("color", 0xFFFFFFFF),
                    bold = item.optBoolean("bold", true)
                ))
            }
        }
        return EditorProject(
            id = optString("id"),
            name = optString("name", "Untitled Project"),
            canvas = enumValueOrDefault(optString("canvas"), CanvasPreset.LANDSCAPE_16_9),
            clips = clips,
            audioTracks = audio,
            textOverlays = overlays,
            exportSettings = ExportSettings(
                width = export.optInt("width", 1920),
                height = export.optInt("height", 1080),
                frameRate = export.optInt("frameRate", 30),
                bitrateBitsPerSecond = export.optInt("bitrate", 8_000_000)
            ),
            updatedAtMs = optLong("updatedAtMs", 0L)
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, fallback: T): T =
        runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)

    private companion object {
        const val KEY_PROJECTS = "projects_json"
        const val SCHEMA_VERSION = 1
    }
}
