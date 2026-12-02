package com.arya.videoeditor

import android.graphics.Bitmap
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.Effects
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.ScaleAndRotateTransformation
import java.io.File
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.arya.videoeditor.ui.theme.AryaEditorTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Background = Color(0xFF0B0D12)
private val CardColor = Color(0xFF171B25)
private val Accent = Color(0xFF8B78FF)
private val SecondaryText = Color(0xFF9299AA)

private data class RecentProject(
    val name: String,
    val videoUri: String,
    val updatedAt: Long
)

private fun loadRecentProjects(preferences: android.content.SharedPreferences): List<RecentProject> {
    val raw = preferences.getString("recent_projects", null) ?: return emptyList()
    return try {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val uri = item.optString("videoUri")
                if (uri.isNotBlank()) {
                    add(
                        RecentProject(
                            name = item.optString("name", "Untitled Project"),
                            videoUri = uri,
                            updatedAt = item.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
        }.sortedByDescending { it.updatedAt }.take(10)
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveRecentProjects(
    preferences: android.content.SharedPreferences,
    projects: List<RecentProject>
) {
    val array = JSONArray()
    projects.sortedByDescending { it.updatedAt }.take(10).forEach { project ->
        array.put(
            JSONObject().apply {
                put("name", project.name)
                put("videoUri", project.videoUri)
                put("updatedAt", project.updatedAt)
            }
        )
    }
    preferences.edit().putString("recent_projects", array.toString()).apply()
}

private fun upsertRecentProject(
    preferences: android.content.SharedPreferences,
    projects: List<RecentProject>,
    name: String,
    videoUri: Uri
): List<RecentProject> {
    val updated = RecentProject(
        name = name.ifBlank { "Untitled Project" },
        videoUri = videoUri.toString(),
        updatedAt = System.currentTimeMillis()
    )
    val result = (listOf(updated) + projects.filterNot { it.videoUri == updated.videoUri })
        .take(10)
    saveRecentProjects(preferences, result)
    return result
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AryaEditorTheme {
                AryaEditorApp()
            }
        }
    }
}

@Composable
fun AryaEditorApp() {
    val appContext = LocalContext.current
    val preferences = remember {
        appContext.getSharedPreferences("arya_editor", android.content.Context.MODE_PRIVATE)
    }
    var projectName by remember {
        mutableStateOf(preferences.getString("project_name", "My Project") ?: "My Project")
    }
    var selectedVideo by remember {
        mutableStateOf(preferences.getString("last_video_uri", null)?.let(Uri::parse))
    }
    var recentProjects by remember {
        mutableStateOf(loadRecentProjects(preferences))
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { selectedUri ->
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    selectedUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            selectedVideo = selectedUri
            preferences.edit().putString("last_video_uri", selectedUri.toString()).apply()
            recentProjects = upsertRecentProject(preferences, recentProjects, projectName, selectedUri)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ARYA",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )

                    Text(
                        text = "VIDEO EDITOR",
                        fontSize = 11.sp,
                        color = Accent,
                        letterSpacing = 3.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { newName ->
                            projectName = newName
                            preferences.edit().putString("project_name", newName).apply()
                            selectedVideo?.let { uri ->
                                recentProjects = upsertRecentProject(
                                    preferences, recentProjects, newName, uri
                                )
                            }
                        },
                        singleLine = true,
                        label = { Text("Project name") },
                        modifier = Modifier.width(190.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Accent,
                            unfocusedBorderColor = SecondaryText,
                            focusedLabelColor = Accent,
                            unfocusedLabelColor = SecondaryText
                        )
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardColor
                ) {
                    Text(
                        text = "V 0.1",
                        color = Accent,
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 9.dp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(35.dp))

            Text(
                text = "Create something",
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = "extraordinary.",
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                color = Accent
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Your creative space for video editing.",
                color = SecondaryText,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = CardColor
            ) {
                Column(
                    modifier = Modifier.padding(22.dp)
                ) {
                    Text(
                        text = "NEW PROJECT",
                        color = SecondaryText,
                        fontSize = 12.sp,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "🎬",
                        fontSize = 38.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Start editing",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    Text(
                        text = "Import a video and bring your ideas to life.",
                        color = SecondaryText,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            videoPicker.launch(arrayOf("video/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent
                        )
                    ) {
                        Text(
                            text = "＋  Import Video",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(25.dp))

            if (selectedVideo != null) {
                Text(
                    text = "VIDEO THUMBNAIL",
                    color = Accent,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                VideoThumbnail(videoUri = selectedVideo!!)

                Spacer(modifier = Modifier.height(20.dp))

                VideoPreview(videoUri = selectedVideo!!)

                Spacer(modifier = Modifier.height(25.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Projects",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${recentProjects.size}/10",
                    color = SecondaryText,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            if (recentProjects.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CardColor
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(25.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("📁", fontSize = 35.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No projects yet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(5.dp))
                        Text("Import a video to create your first project.", color = SecondaryText, fontSize = 12.sp)
                    }
                }
            } else {
                recentProjects.forEach { project ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = CardColor
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val uri = Uri.parse(project.videoUri)
                                projectName = project.name
                                selectedVideo = uri
                                preferences.edit()
                                    .putString("project_name", project.name)
                                    .putString("last_video_uri", project.videoUri)
                                    .apply()
                                recentProjects = upsertRecentProject(
                                    preferences, recentProjects, project.name, uri
                                )
                            }.padding(horizontal = 15.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🎬", fontSize = 25.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("Tap to reopen video", color = SecondaryText, fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                recentProjects = recentProjects.filterNot { it.videoUri == project.videoUri }
                                saveRecentProjects(preferences, recentProjects)
                            }) {
                                Text("Remove", color = SecondaryText)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "Made for creators.",
                color = SecondaryText,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(15.dp))
        }
    }
}

@Composable
fun VideoThumbnail(videoUri: Uri) {
    val context = LocalContext.current

    val bitmap = produceState<Bitmap?>(
        initialValue = null,
        key1 = videoUri
    ) {
        value = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(context, videoUri)
                retriever.getFrameAtTime(
                    1_000_000,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
            } catch (e: Exception) {
                null
            } finally {
                retriever.release()
            }
        }
    }

    bitmap.value?.let { frame ->
        Image(
            bitmap = frame.asImageBitmap(),
            contentDescription = "Video Thumbnail",
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
@OptIn(UnstableApi::class)
fun VideoPreview(videoUri: Uri) {
    val context = LocalContext.current
    var exportStatus by remember(videoUri) { mutableStateOf("") }
    var isExporting by remember(videoUri) { mutableStateOf(false) }
    var overlayText by remember(videoUri) { mutableStateOf("") }
    var rotationDegrees by remember(videoUri) { mutableIntStateOf(0) }
    var clipSequence by remember(videoUri) { mutableStateOf(listOf(videoUri)) }
    val addClipsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { selectedUris ->
        if (selectedUris.isNotEmpty()) {
            selectedUris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) { }
            }
            clipSequence = (clipSequence + selectedUris).distinctBy { it.toString() }
        }
    }

    val player = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = false
        }
    }

    LaunchedEffect(player, overlayText, rotationDegrees) {
        player.setVideoEffects(buildVideoEffects(overlayText, rotationDegrees))
    }

    var currentPosition by remember(player) {
        mutableLongStateOf(0L)
    }

    var videoDuration by remember(player) {
        mutableLongStateOf(0L)
    }

    var isPlaying by remember(player) {
        mutableStateOf(false)
    }
    var isMuted by remember(player) {
        mutableStateOf(false)
    }
    var volume by remember(player) { mutableFloatStateOf(1f) }

    var playbackSpeed by remember(player) {
        mutableFloatStateOf(1f)
    }
    var trimStartMs by remember(player) {
        mutableLongStateOf(0L)
    }

    var trimEndMs by remember(player) {
        mutableLongStateOf(0L)
    }
    var lastMediaItemIndex by remember(player) { mutableIntStateOf(-1) }

    LaunchedEffect(player, clipSequence) {
        trimStartMs = 0L
        trimEndMs = 0L
        lastMediaItemIndex = -1
        player.setMediaItems(clipSequence.map { MediaItem.fromUri(it) })
        player.prepare()
        player.seekTo(0, 0L)
    }

    LaunchedEffect(player) {
        while (true) {
            val duration = player.duration
            videoDuration = if (duration > 0) duration else 0L

            if (player.currentMediaItemIndex != lastMediaItemIndex) {
                lastMediaItemIndex = player.currentMediaItemIndex
                trimStartMs = 0L
                trimEndMs = videoDuration
            } else if (videoDuration > 0L && trimEndMs == 0L) {
                trimEndMs = videoDuration
            }

            if (
                player.isPlaying &&
                trimEndMs > trimStartMs &&
                player.currentPosition >= trimEndMs
            ) {
                player.pause()
                player.seekTo(trimStartMs)
            }
            currentPosition = player.currentPosition
                .coerceAtLeast(0L)
                .let { position ->
                    if (videoDuration > 0) {
                        position.coerceAtMost(videoDuration)
                    } else {
                        position
                    }
                }

            isPlaying = player.isPlaying
            delay(200)
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "VIDEO PREVIEW",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CLIP SEQUENCE  •  ${clipSequence.size}", color = Accent, fontSize = 12.sp)
            OutlinedButton(onClick = { addClipsPicker.launch(arrayOf("video/*")) }) {
                Text("＋ Add clips")
            }
        }
        clipSequence.forEachIndexed { index, clipUri ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                shape = RoundedCornerShape(10.dp),
                color = CardColor
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}. ${clipUri.lastPathSegment?.takeLast(24) ?: "Video clip"}",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    TextButton(
                        enabled = index > 0,
                        onClick = {
                            val items = clipSequence.toMutableList()
                            val item = items.removeAt(index)
                            items.add(index - 1, item)
                            clipSequence = items
                        }
                    ) { Text("↑") }
                    TextButton(
                        enabled = index < clipSequence.lastIndex,
                        onClick = {
                            val items = clipSequence.toMutableList()
                            val item = items.removeAt(index)
                            items.add(index + 1, item)
                            clipSequence = items
                        }
                    ) { Text("↓") }
                    TextButton(
                        enabled = clipSequence.size > 1,
                        onClick = { clipSequence = clipSequence.filterIndexed { i, _ -> i != index } }
                    ) { Text("×", color = SecondaryText) }
                }
            }
        }
        Text(
            "Playback follows the clip order shown above. Reordering restarts the sequence.",
            color = SecondaryText,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        ) {
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = false } },
                update = { view -> view.player = player },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(15.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPlaying) "Playing" else "Paused",
                color = SecondaryText,
                fontSize = 13.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    val target = (player.currentPosition - 5_000L)
                        .coerceAtLeast(trimStartMs)
                    player.seekTo(target)
                    currentPosition = target
                }) {
                    Text("-5s", color = Color.White)
                }

                Button(
                    onClick = {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            if (
                                player.currentPosition < trimStartMs ||
                                player.currentPosition >= trimEndMs
                            ) {
                                player.seekTo(trimStartMs)
                            }
                            player.play()
                        }
                        isPlaying = player.isPlaying
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text(if (isPlaying) "Pause" else "Play")
                }

                TextButton(onClick = {
                    val target = (player.currentPosition + 5_000L)
                        .coerceAtMost(trimEndMs)
                    player.seekTo(target)
                    currentPosition = target
                }) {
                    Text("+5s", color = Color.White)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Speed", color = SecondaryText, fontSize = 12.sp)
            listOf(0.5f, 1f, 1.5f, 2f).forEach { speed ->
                val selected = playbackSpeed == speed
                TextButton(
                    onClick = {
                        playbackSpeed = speed
                        player.setPlaybackSpeed(speed)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${speed}x",
                        color = if (selected) Accent else Color.White,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text("Volume", color = SecondaryText, fontSize = 12.sp)
            Slider(
                value = volume,
                onValueChange = { newVolume ->
                    volume = newVolume
                    isMuted = newVolume == 0f
                    player.volume = newVolume
                },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                isMuted = !isMuted
                volume = if (isMuted) 0f else 1f
                player.volume = volume
            }) {
                Text(if (isMuted) "Unmute" else "Mute", color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("TEXT OVERLAY", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        OutlinedTextField(
            value = overlayText,
            onValueChange = { overlayText = it.take(80) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Type text to place on your video") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Accent, unfocusedBorderColor = SecondaryText
            )
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text("ROTATE VIDEO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 90, 180, 270).forEach { degrees ->
                val selected = rotationDegrees == degrees
                OutlinedButton(
                    onClick = { rotationDegrees = degrees },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (selected) Accent else Color.White)
                ) { Text("${degrees}°") }
            }
        }

        Text(
            text = "EDITING TIMELINE",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(5.dp))

        Slider(
            value = currentPosition.toFloat().coerceIn(
                0f,
                videoDuration.toFloat().coerceAtLeast(1f)
            ),
            onValueChange = { newPosition ->
                val lowerBound = trimStartMs
                val upperBound = trimEndMs.takeIf { it > 0L } ?: videoDuration
                currentPosition = newPosition.toLong().coerceIn(lowerBound, upperBound)
                player.seekTo(currentPosition)
            },
            valueRange = 0f..videoDuration.toFloat().coerceAtLeast(1f),
            enabled = videoDuration > 0
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatVideoTime(currentPosition),
                color = Accent,
                fontSize = 12.sp
            )

            Text(
                text = formatVideoTime(videoDuration),
                color = SecondaryText,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        TimelineFilmstrip(
            videoUri = videoUri,
            videoDuration = videoDuration,
            currentPosition = currentPosition,
            onSeek = { position ->
                val boundedPosition = position.coerceIn(
                    trimStartMs,
                    trimEndMs.takeIf { it > 0L } ?: videoDuration
                )
                player.seekTo(boundedPosition)
                currentPosition = boundedPosition
            }
        )
        if (videoDuration > 0L && trimEndMs > 0L) {
            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "TRIM VIDEO",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            Text(
                text = "Select the section you want to keep",
                color = SecondaryText,
                fontSize = 12.sp
            )

            RangeSlider(
                value = trimStartMs.toFloat()..trimEndMs.toFloat(),
                onValueChange = { range ->
                    val minimumGap = 500L.coerceAtMost(videoDuration)
                    val newStart = range.start.toLong()
                        .coerceIn(0L, videoDuration - minimumGap)
                    val newEnd = range.endInclusive.toLong()
                        .coerceIn(newStart + minimumGap, videoDuration)

                    trimStartMs = newStart
                    trimEndMs = newEnd

                    if (currentPosition < trimStartMs || currentPosition > trimEndMs) {
                        player.seekTo(trimStartMs)
                        currentPosition = trimStartMs
                    }
                },
                valueRange = 0f..videoDuration.toFloat()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Start: ${formatVideoTime(trimStartMs)}",
                    color = Accent,
                    fontSize = 12.sp
                )

                Text(
                    text = "End: ${formatVideoTime(trimEndMs)}",
                    color = Accent,
                    fontSize = 12.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        exportTrimmedVideo(
                            context = context,
                            clipUris = clipSequence,
                            trimClipIndex = player.currentMediaItemIndex,
                            startMs = trimStartMs,
                            endMs = trimEndMs,
                            onStatus = { exportStatus = it },
                            onExporting = { isExporting = it },
                            overlayText = overlayText,
                            rotationDegrees = rotationDegrees
                        )
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isExporting && trimEndMs > trimStartMs,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text(if (isExporting) "Exporting..." else "Export trimmed video")
                }
                OutlinedButton(onClick = {
                    trimStartMs = 0L
                    trimEndMs = videoDuration
                    player.seekTo(0L)
                    currentPosition = 0L
                }) {
                    Text("Reset")
                }
            }
            if (exportStatus.isNotBlank()) {
                Text(exportStatus, color = SecondaryText, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun TimelineFilmstrip(
    videoUri: Uri,
    videoDuration: Long,
    currentPosition: Long,
    onSeek: (Long) -> Unit
) {
    val context = LocalContext.current

    val frames by produceState<List<Bitmap>>(
        initialValue = emptyList(),
        key1 = videoUri
    ) {
        value = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(context, videoUri)

                val durationUs = (
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L
                ) * 1_000L

                if (durationUs <= 0L) {
                    emptyList()
                } else {
                    buildList {
                        val frameCount = 10

                        for (index in 0 until frameCount) {
                            val timeUs = durationUs * index / (frameCount - 1)
                            val original = retriever.getFrameAtTime(
                                timeUs,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                            )

                            if (original != null) {
                                val thumbnail = Bitmap.createScaledBitmap(
                                    original,
                                    160,
                                    90,
                                    true
                                )

                                if (thumbnail !== original) {
                                    original.recycle()
                                }

                                add(thumbnail)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                emptyList()
            } finally {
                retriever.release()
            }
        }
    }

    if (frames.isEmpty()) {
        Text(
            text = "Generating timeline thumbnails...",
            color = SecondaryText,
            fontSize = 12.sp
        )
        return
    }

    val playheadFraction = (
        currentPosition.toFloat() /
            videoDuration.coerceAtLeast(1L).toFloat()
        ).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "VIDEO FILMSTRIP",
            color = SecondaryText,
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(7.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(8.dp))
                .pointerInput(videoDuration, frames.size) {
                    fun seekToTouchPosition(x: Float) {
                        if (videoDuration <= 0L || size.width <= 0) return

                        val fraction = (x / size.width)
                            .coerceIn(0f, 1f)

                        onSeek((videoDuration * fraction).toLong())
                    }

                    detectTapGestures { offset ->
                        seekToTouchPosition(offset.x)
                    }
                }
                .pointerInput(videoDuration, frames.size) {
                    fun seekToTouchPosition(x: Float) {
                        if (videoDuration <= 0L || size.width <= 0) return

                        val fraction = (x / size.width)
                            .coerceIn(0f, 1f)

                        onSeek((videoDuration * fraction).toLong())
                    }

                    detectDragGestures(
                        onDragStart = { offset ->
                            seekToTouchPosition(offset.x)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            seekToTouchPosition(change.position.x)
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardColor)
            ) {
                frames.forEach { frame ->
                    Image(
                        bitmap = frame.asImageBitmap(),
                        contentDescription = "Video timeline frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset(x = maxWidth * playheadFraction)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Accent)
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = "Drag across the thumbnails to scrub",
            color = SecondaryText,
            fontSize = 11.sp
        )
    }
}



@OptIn(UnstableApi::class)
private fun buildVideoEffects(text: String, rotationDegrees: Int): List<androidx.media3.effect.GlEffect> {
    val effects = mutableListOf<androidx.media3.effect.GlEffect>()
    if (rotationDegrees % 360 != 0) {
        effects.add(ScaleAndRotateTransformation.Builder().setRotationDegrees(rotationDegrees.toFloat()).build())
    }
    if (text.isNotBlank()) {
        val styledText = SpannableString(text).apply {
            setSpan(ForegroundColorSpan(android.graphics.Color.WHITE), 0, length, 0)
            setSpan(BackgroundColorSpan(android.graphics.Color.argb(170, 0, 0, 0)), 0, length, 0)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, 0)
        }
        val settings = StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, -0.82f)
            .setBackgroundFrameAnchor(0f, -0.82f)
            .build()
        effects.add(OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(styledText, settings))))
    }
    return effects
}

@OptIn(UnstableApi::class)
private fun exportTrimmedVideo(
    context: android.content.Context,
    clipUris: List<Uri>,
    trimClipIndex: Int,
    startMs: Long,
    endMs: Long,
    onStatus: (String) -> Unit,
    onExporting: (Boolean) -> Unit,
    overlayText: String,
    rotationDegrees: Int
) {
    if (endMs <= startMs) {
        onStatus("Choose a valid trim range.")
        return
    }

    val outputFile = File(context.cacheDir, "arya_export_${System.currentTimeMillis()}.mp4")
    onExporting(true)
    onStatus("Preparing ${clipUris.size} clip(s) for export...")

    val editedItems = clipUris.mapIndexed { index, uri ->
        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (index == trimClipIndex) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
        }
        androidx.media3.transformer.EditedMediaItem.Builder(mediaItemBuilder.build())
            .setEffects(
                Effects(
                    emptyList(),
                    buildVideoEffects(overlayText, rotationDegrees)
                )
            )
            .build()
    }
    val videoSequence =
        androidx.media3.transformer.EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)
    val composition = androidx.media3.transformer.Composition.Builder(videoSequence).build()

    val transformer = Transformer.Builder(context)
        .addListener(object : Transformer.Listener {
            override fun onCompleted(
                composition: androidx.media3.transformer.Composition,
                exportResult: ExportResult
            ) {
                try {
                    val location = saveExportToDevice(context, outputFile)
                    onStatus("Export complete: $location")
                } catch (error: Exception) {
                    onStatus("Export finished, but saving failed: ${error.message}")
                } finally {
                    outputFile.delete()
                    onExporting(false)
                }
            }

            override fun onError(
                composition: androidx.media3.transformer.Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                outputFile.delete()
                onStatus("Export failed: ${exportException.message ?: "Unknown error"}")
                onExporting(false)
            }
        })
        .build()

    try {
        transformer.start(composition, outputFile.absolutePath)
    } catch (error: Exception) {
        outputFile.delete()
        onStatus("Could not start export: ${error.message}")
        onExporting(false)
    }
}

private fun saveExportToDevice(context: android.content.Context, source: File): String {
    val fileName = "AryaEditor_${System.currentTimeMillis()}.mp4"
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/AryaEditor")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create output video")
        try {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IllegalStateException("Could not open output stream")
            val completed = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(uri, completed, null, null)
            "Movies/AryaEditor/$fileName"
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
    } else {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        val folder = File(base, "AryaEditor").apply { mkdirs() }
        val destination = File(folder, fileName)
        source.copyTo(destination, overwrite = true)
        destination.absolutePath
    }
}

// Convert milliseconds into MM:SS format
fun formatVideoTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%02d:%02d".format(minutes, seconds)
}
