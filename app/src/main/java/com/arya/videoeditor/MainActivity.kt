
package com.arya.videoeditor

import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.DisposableEffect
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arya.videoeditor.ui.theme.AryaEditorTheme

private val Background = Color(0xFF0B0D12)
private val CardColor = Color(0xFF171B25)
private val Accent = Color(0xFF8B78FF)
private val SecondaryText = Color(0xFF9299AA)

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

    var selectedVideo by remember {
        mutableStateOf<Uri?>(null)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedVideo = uri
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

            // App Header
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

            // Welcome section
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

            // New project card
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
                            videoPicker.launch("video/*")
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

            // Video Preview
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

            // Recent projects
            Text(
                text = "Recent Projects",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(15.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = CardColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(25.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = "📁",
                        fontSize = 35.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "No projects yet",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "Your editing projects will appear here.",
                        color = SecondaryText,
                        fontSize = 12.sp
                    )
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
fun VideoPreview(videoUri: Uri) {

    val context = LocalContext.current

    val player = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = false
        }
    }

    var currentPosition by remember(player) {
        mutableStateOf(0L)
    }

    var videoDuration by remember(player) {
        mutableStateOf(0L)
    }

    var isPlaying by remember(player) {
        mutableStateOf(false)
    }

    // Update timeline while video plays
    LaunchedEffect(player) {
        while (true) {
            val duration = player.duration

            videoDuration = if (duration > 0) duration else 0L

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

            kotlinx.coroutines.delay(200)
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

        // Video screen
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                }
            },
            update = { view ->
                view.player = player
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Spacer(modifier = Modifier.height(15.dp))

        // Playback controls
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

            Button(
                onClick = {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        player.play()
                    }
                    isPlaying = player.isPlaying
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent
                )
            ) {
                Text(if (isPlaying) "Pause" else "Play")
            }
        }

        // Timeline heading
        Text(
            text = "EDITING TIMELINE",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(5.dp))

        // Functional seek slider
        Slider(
            value = currentPosition.toFloat().coerceIn(
                0f,
                videoDuration.toFloat().coerceAtLeast(1f)
            ),
            onValueChange = { newPosition ->
                currentPosition = newPosition.toLong()
                player.seekTo(currentPosition)
            },
            valueRange = 0f..videoDuration.toFloat().coerceAtLeast(1f),
            enabled = videoDuration > 0
        )

        // Current time and total duration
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
    }
}

// Convert milliseconds into MM:SS format
fun formatVideoTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%02d:%02d".format(minutes, seconds)
}



