package {{PACKAGE_NAME}}.ui.modes

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.RemoteDataHelper
import {{PACKAGE_NAME}}.utils.formatDurationMs
import kotlinx.coroutines.delay

data class AudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val uriString: String
)

/**
 * Mode 7: AUDIO_PLAYER
 * MP3 / Naat / Podcast player backed by native MediaPlayer with rotating album art,
 * local audio picker, remote playlist, seekbar, and 15/30/60-min Sleep Timer.
 */
@Composable
fun AudioPlayerMode(
    dataUrl: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tracks by remember { mutableStateOf(starterTracks()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember { mutableStateOf(false) }
    var isPreparing by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var sleepSecondsLeft by remember { mutableIntStateOf(0) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Local Audio" } ?: "Local Audio"
            tracks = listOf(
                AudioTrack(
                    id = "local_aud_${System.currentTimeMillis()}",
                    title = label,
                    artist = "Device Audio",
                    uriString = uri.toString()
                )
            ) + tracks
            currentIndex = 0
        }
    }

    LaunchedEffect(dataUrl) {
        if (RemoteDataHelper.sanitizeRemoteDataUrl(dataUrl) == null) return@LaunchedEffect
        val remote = fetchRemoteAudio(dataUrl)
        if (remote.isNotEmpty()) {
            tracks = remote
            currentIndex = 0
        }
    }

    fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        isPrepared = false
        isPlaying = false
        isPreparing = false
        positionMs = 0L
        durationMs = 0L
    }

    fun loadTrack(index: Int, autoStart: Boolean = true) {
        val track = tracks.getOrNull(index) ?: return
        releasePlayer()
        isPreparing = true
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, Uri.parse(track.uriString))
                setOnPreparedListener { mp ->
                    isPreparing = false
                    isPrepared = true
                    durationMs = mp.duration.toLong().coerceAtLeast(0L)
                    if (autoStart) {
                        mp.start()
                        isPlaying = true
                    }
                }
                setOnCompletionListener {
                    isPlaying = false
                    if (currentIndex + 1 < tracks.size) {
                        currentIndex += 1
                    }
                }
                setOnErrorListener { _, _, _ ->
                    isPreparing = false
                    isPlaying = false
                    Toast.makeText(context, "Could not play audio track.", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure {
            isPreparing = false
            Toast.makeText(context, "Invalid audio source.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(currentIndex, tracks.size) {
        if (tracks.isNotEmpty()) {
            loadTrack(currentIndex, autoStart = isPlaying)
        }
    }

    // Track position ticker
    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            runCatching {
                mediaPlayer?.let { positionMs = it.currentPosition.toLong() }
            }
            delay(400L)
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepSecondsLeft > 0) {
        while (sleepSecondsLeft > 0) {
            delay(1000L)
            sleepSecondsLeft -= 1
            if (sleepSecondsLeft == 0) {
                runCatching { mediaPlayer?.pause() }
                isPlaying = false
                Toast.makeText(context, "Sleep timer finished — audio paused.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { releasePlayer() }
    }

    val spinTransition = rememberInfiniteTransition(label = "album_spin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    val currentTrack = tracks.getOrNull(currentIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Now playing hero card
        ThemedSurfaceCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(72.dp)
                            .rotate(if (isPlaying) spinAngle else 0f)
                    )
                }

                Text(
                    text = currentTrack?.title ?: "No Track Selected",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentTrack?.artist ?: "Pick a local file or stream",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { fraction ->
                            val target = (fraction * durationMs).toLong()
                            positionMs = target
                            runCatching { mediaPlayer?.seekTo(target.toInt()) }
                        },
                        enabled = isPrepared && durationMs > 0L
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (tracks.isNotEmpty()) {
                                currentIndex = if (currentIndex > 0) currentIndex - 1 else tracks.lastIndex
                                isPlaying = true
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
                    }

                    FilledIconButton(
                        onClick = {
                            if (isPrepared && mediaPlayer != null) {
                                if (isPlaying) {
                                    mediaPlayer?.pause()
                                    isPlaying = false
                                } else {
                                    mediaPlayer?.start()
                                    isPlaying = true
                                }
                            } else {
                                loadTrack(currentIndex, autoStart = true)
                            }
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (tracks.isNotEmpty()) {
                                currentIndex = (currentIndex + 1) % tracks.size
                                isPlaying = true
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    OutlinedButton(onClick = { showSleepDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = if (sleepSecondsLeft > 0) {
                                "Sleep ${formatDurationMs(sleepSecondsLeft * 1000L)}"
                            } else {
                                "Sleep Timer"
                            }
                        )
                    }
                    if (AppFeatureConfig.ALLOW_USER_ADD_ITEMS) {
                        Button(onClick = { pickAudioLauncher.launch("audio/*") }) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp)
                            )
                            Text(text = "Local MP3")
                        }
                    }
                }
            }
        }

        Text(
            text = "Playlist (${tracks.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            itemsIndexed(tracks, key = { _, item -> item.id }) { idx, track ->
                val selected = idx == currentIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            currentIndex = idx
                            isPlaying = true
                            loadTrack(idx, autoStart = true)
                        },
                    shape = AppFeatureConfig.cardShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (selected && isPlaying) Icons.Rounded.Pause else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text(text = "Sleep Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60).forEach { minutes ->
                        OutlinedButton(
                            onClick = {
                                sleepSecondsLeft = minutes * 60
                                showSleepDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "$minutes minutes")
                        }
                    }
                    if (sleepSecondsLeft > 0) {
                        TextButton(
                            onClick = {
                                sleepSecondsLeft = 0
                                showSleepDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Turn Off Timer")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text(text = "Close")
                }
            }
        )
    }
}

private suspend fun fetchRemoteAudio(url: String): List<AudioTrack> {
    val body = RemoteDataHelper.fetchText(url) ?: return emptyList()
    val array = RemoteDataHelper.extractJsonArray(body, "audio", "tracks", "playlist", "items", "data")
        ?: return emptyList()
    val result = mutableListOf<AudioTrack>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val src = o.optString("url").ifBlank { o.optString("audioUrl") }.trim()
        if (src.isEmpty()) continue
        result.add(
            AudioTrack(
                id = o.optString("id").ifBlank { "remote_aud_$i" },
                title = o.optString("title").trim().ifBlank { "Track ${i + 1}" },
                artist = o.optString("artist").ifBlank { o.optString("category") }.trim().ifBlank { "Audio" },
                uriString = src
            )
        )
    }
    return result
}

private fun starterTracks(): List<AudioTrack> = listOf(
    AudioTrack(
        id = "a1",
        title = "Calm Horizon (Demo)",
        artist = "Sample MP3 Stream",
        uriString = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
    ),
    AudioTrack(
        id = "a2",
        title = "Morning Focus (Demo)",
        artist = "Sample MP3 Stream",
        uriString = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"
    ),
    AudioTrack(
        id = "a3",
        title = "Evening Reflection (Demo)",
        artist = "Sample MP3 Stream",
        uriString = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3"
    )
)
