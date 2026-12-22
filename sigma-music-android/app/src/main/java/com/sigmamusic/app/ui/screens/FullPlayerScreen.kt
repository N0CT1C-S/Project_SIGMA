package com.sigmamusic.app.ui.screens
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectTapGestures

import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import coil.imageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.material.icons.rounded.Share
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.PaddingValues

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.LyricLine
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.player.MusicPlayerManager
import com.sigmamusic.app.ui.components.SigmaTextSecondary
import com.sigmamusic.app.ui.components.TrackArtwork
import kotlinx.coroutines.delay

@Composable
fun FullPlayerScreen(
    track: TrackDto,
    mvVideoId: String?,
    queue: List<TrackDto>,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    shuffleOn: Boolean,
    repeatMode: Int,
    sleepMinutes: Int,
    lyricLines: List<LyricLine>,
    isLoadingLyrics: Boolean,
    isTranslatingLyrics: Boolean,
    showTranslatedLyrics: Boolean,
    playerManager: MusicPlayerManager,
    onTogglePlayPause: () -> Unit,
    onToggleTranslateLyrics: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onSelectQueueTrack: (TrackDto) -> Unit,
    onArtistClick: (String) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var viewMode by remember { mutableStateOf("cover") }
    var showPosterSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(track.id, isPlaying) {
        while (true) {
            if (!isDragging) {
                positionMs = runCatching { playerManager.currentPositionMs() }.getOrDefault(0L)
                durationMs = runCatching { playerManager.durationMs() }.getOrDefault(0L)
            }
            delay(350L)
        }
    }

    val activeLyricIndex = remember(positionMs, lyricLines) {
        lyricLines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= positionMs }
    }

    val sliderValue = if (isDragging) {
        dragFraction
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
    ) {
        val ambientCover = remember(track.coverUrl) {
            NetworkModule.upgradeCoverUrl(track.coverUrl)
        }
        if (!ambientCover.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(ambientCover)
                    .size(64)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.78f)
                    .blur(48.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x2609090D), Color(0x4D09090D), Color(0x9909090D))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Tutup",
                        tint = Color(0xE6FFFFFF),
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 88.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "MEMUTAR",
                        color = Color(0x99FFFFFF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = track.album.ifBlank { "Σ-Music" },
                        color = Color(0xF2FFFFFF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sleepMinutes > 0) Color.White else Color(0x14FFFFFF))
                            .clickable(onClick = onCycleSleepTimer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Sleep Timer",
                            tint = if (sleepMinutes > 0) Color.Black else Color(0xE6FFFFFF),
                            modifier = Modifier.size(14.dp)
                        )
                        if (sleepMinutes > 0) {
                            Text(
                                text = "${sleepMinutes}m",
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Menu Lainnya",
                                tint = Color(0xE6FFFFFF),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = Color(0x38121218),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.border(0.85.dp, Color(0x38FFFFFF), RoundedCornerShape(16.dp))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Download lagu", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xE6FFFFFF), modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMoreMenu = false
                                    downloadTrackToDevice(context, track.id, track.title, track.artist)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x24FFFFFF))
                    .border(0.85.dp, Color(0x38FFFFFF), CircleShape)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(
                    "cover" to "Cover",
                    "mv" to "MV",
                    "lyrics" to "Lirik",
                    "queue" to "Antrean"
                ).forEach { (mode, label) ->
                    val active = viewMode == mode
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) Color(0x2EFFFFFF) else Color.Transparent)
                            .clickable { viewMode = mode }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else Color(0x99FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Reuse cached MV player from MusicPlayerManager so exiting/re-entering FullPlayerScreen doesn't re-buffer
            val targetMvId = mvVideoId ?: track.id
            val mvBuffering by playerManager.mvBuffering.collectAsState()
            val mvFirstFrameRendered by playerManager.mvFirstFrameReady.collectAsState()
            val mvAspectRatio by playerManager.mvAspectRatio.collectAsState()
            var activeMvPlayer by remember(targetMvId) {
                mutableStateOf(playerManager.getCachedMvPlayer(targetMvId))
            }

            LaunchedEffect(viewMode, isPlaying, targetMvId) {
                if (viewMode == "mv") {
                    val mp = playerManager.getOrPrepareMvPlayer(targetMvId)
                    activeMvPlayer = mp
                    mp.playWhenReady = isPlaying
                    while (true) {
                        val audioPos = playerManager.currentPositionMs()
                        val diff = kotlin.math.abs(mp.currentPosition - audioPos)
                        if (audioPos > 500L && (mp.currentPosition < 500L || diff > 1500L)) {
                            mp.seekTo(audioPos)
                        }
                        if (mp.playWhenReady != isPlaying) {
                            mp.playWhenReady = isPlaying
                        }
                        kotlinx.coroutines.delay(1000L)
                    }
                } else {
                    playerManager.pauseMvPlayer()
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    playerManager.pauseMvPlayer()
                }
            }

            AnimatedContent(
                targetState = viewMode,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "player_tab_transition"
            ) { mode ->
            when (mode) {
                "mv" -> {
                    androidx.compose.foundation.layout.BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val availW = maxWidth
                        val availH = maxHeight
                        val fitW = minOf(availW, availH * mvAspectRatio)
                        val fitH = fitW / mvAspectRatio
                        val isFloating = fitW < (availW - 2.dp)
                        val cornerRadius = if (isFloating) 22.dp else 18.dp

                        Box(
                            modifier = Modifier
                                .size(width = fitW, height = fitH)
                                .clip(RoundedCornerShape(cornerRadius))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            key(targetMvId, activeMvPlayer) {
                                AndroidView(
                                    factory = { ctx ->
                                        android.view.TextureView(ctx).apply {
                                            alpha = if (mvBuffering || !mvFirstFrameRendered) 0f else 1f
                                            activeMvPlayer?.setVideoTextureView(this)
                                        }
                                    },
                                    update = { view ->
                                        activeMvPlayer?.setVideoTextureView(view)
                                        view.alpha = if (mvBuffering || !mvFirstFrameRendered) 0f else 1f
                                    },
                                    onRelease = { view ->
                                        activeMvPlayer?.clearVideoTextureView(view)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (mvBuffering || !mvFirstFrameRendered) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = Color(0xCCFFFFFF),
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text("Memuat MV...", color = Color(0x99FFFFFF), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                "lyrics" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Poster 3D mini mengambang di header tab Lirik
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        rotationY = -14f
                                        rotationX = 6f
                                        cameraDistance = 12f * density
                                        shadowElevation = 18f
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp))
                            ) {
                                TrackArtwork(
                                    coverUrl = track.coverUrl,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 10,
                                    decodeSizePx = 240
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (showTranslatedLyrics) "Mode Terjemahan ID" else track.artist,
                                    color = if (showTranslatedLyrics) Color(0xFF7DD3FC) else Color(0x99FFFFFF),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x1AFFFFFF))
                                    .clickable { showPosterSheet = true }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share Poster",
                                        tint = Color(0xE6FFFFFF),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (showTranslatedLyrics) Color.White else Color(0x1AFFFFFF))
                                    .clickable { onToggleTranslateLyrics() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isTranslatingLyrics) {
                                    CircularProgressIndicator(
                                        color = if (showTranslatedLyrics) Color.Black else Color(0xE6FFFFFF),
                                        strokeWidth = 1.8.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = "Terjemahkan ID",
                                        tint = if (showTranslatedLyrics) Color.Black else Color(0xE6FFFFFF),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        if (isLoadingLyrics) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = Color(0xCCFFFFFF),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        } else {
                            if (showTranslatedLyrics && lyricLines.isNotEmpty() && lyricLines.none { !it.translated.isNullOrBlank() }) {
                                val statusMsg = if (isTranslatingLyrics) {
                                    "Sedang menerjemahkan lirik ke Bahasa Indonesia..."
                                } else {
                                    "Terjemahan tidak dikembalikan oleh server untuk lagu ini."
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x18FFFFFF))
                                        .border(0.8.dp, Color(0x2EFFFFFF), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = statusMsg,
                                        color = Color(0xCCBAE6FD),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            val lyricsListState = rememberLazyListState()
                            LaunchedEffect(activeLyricIndex, lyricLines.size) {
                                if (activeLyricIndex in lyricLines.indices) {
                                    val targetIdx = (activeLyricIndex - 1).coerceAtLeast(0)
                                    runCatching { lyricsListState.animateScrollToItem(targetIdx) }
                                }
                            }
                            LazyColumn(
                                state = lyricsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                itemsIndexed(
                                    items = lyricLines,
                                    key = { index, _ -> "fp_lyr_$index" }
                                ) { index, line ->
                                    val isCurrentLine = index == activeLyricIndex
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = line.timeMs != null) {
                                                line.timeMs?.let { onSeek(it) }
                                            }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = line.text,
                                            color = if (isCurrentLine) Color.White else Color(0x59FFFFFF),
                                            fontSize = if (isCurrentLine) 26.sp else 19.sp,
                                            lineHeight = if (isCurrentLine) 33.sp else 26.sp,
                                            fontWeight = if (isCurrentLine) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            letterSpacing = (-0.5).sp
                                        )
                                        if (!line.romanized.isNullOrBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = line.romanized,
                                                color = if (isCurrentLine) Color(0xCC7DD3FC) else Color(0x407DD3FC),
                                                fontSize = if (isCurrentLine) 13.sp else 11.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (showTranslatedLyrics) {
                                            Spacer(Modifier.height(3.dp))
                                            val transText = when {
                                                !line.translated.isNullOrBlank() -> line.translated
                                                isTranslatingLyrics -> "Menerjemahkan..."
                                                else -> "Terjemahan belum tersedia"
                                            }
                                            Text(
                                                text = transText,
                                                color = when {
                                                    !line.translated.isNullOrBlank() && isCurrentLine -> Color(0xFF7DD3FC)
                                                    !line.translated.isNullOrBlank() -> Color(0x667DD3FC)
                                                    else -> Color(0x55FFFFFF)
                                                },
                                                fontSize = if (isCurrentLine) 14.sp else 12.sp,
                                                fontWeight = if (isCurrentLine) FontWeight.Medium else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "queue" -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = queue,
                            key = { idx, item -> "fp_q_${idx}_${item.id}" }
                        ) { _, item ->
                            val current = item.id == track.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (current) Color(0x2EFFFFFF) else Color(0x14FFFFFF))
                                    .border(
                                        0.85.dp,
                                        if (current) Color(0x4DFFFFFF) else Color(0x24FFFFFF),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectQueueTrack(item) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackArtwork(
                                    coverUrl = item.coverUrl,
                                    modifier = Modifier.size(42.dp),
                                    cornerRadius = 9,
                                    decodeSizePx = 160
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        color = SigmaTextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    var swipeOffsetX by remember(track.id) { mutableStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(track.id) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        when {
                                            swipeOffsetX < -120f -> onNext()
                                            swipeOffsetX > 120f -> onPrevious()
                                        }
                                        swipeOffsetX = 0f
                                    },
                                    onDragCancel = { swipeOffsetX = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        swipeOffsetX = (swipeOffsetX + dragAmount).coerceIn(-240f, 240f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val tiltY = (-6f + swipeOffsetX * 0.09f).coerceIn(-22f, 22f)
                        val tiltX = (3f - kotlin.math.abs(swipeOffsetX) * 0.015f).coerceIn(-4f, 6f)
                        val cardScale = (1f - kotlin.math.abs(swipeOffsetX) / 1400f).coerceIn(0.88f, 1f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    translationX = swipeOffsetX * 0.45f
                                    rotationY = tiltY
                                    rotationX = tiltX
                                    scaleX = cardScale
                                    scaleY = cardScale
                                    cameraDistance = 14f * density
                                    shadowElevation = 44f
                                    shape = RoundedCornerShape(22.dp)
                                    clip = false
                                }
                        ) {
                            // Bayangan/glow kedalaman di belakang poster 3D
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationY = 18f
                                        translationX = 8f
                                        scaleX = 0.96f
                                        scaleY = 0.96f
                                        alpha = 0.45f
                                    }
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black)
                            )
                            TrackArtwork(
                                coverUrl = track.coverUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(1.2.dp, Color(0x40FFFFFF), RoundedCornerShape(22.dp)),
                                cornerRadius = 22,
                                decodeSizePx = 1200
                            )
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = track.artist,
                        color = Color(0xFFD4D4D8),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onArtistClick(track.artist) }
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val dlContext = androidx.compose.ui.platform.LocalContext.current
                IconButton(
                    onClick = {
                        downloadTrackToDevice(dlContext, track.id, track.title, track.artist)
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download Lagu",
                        tint = Color(0xCCFFFFFF),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onAddToPlaylist,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = "Tambah Playlist",
                        tint = Color(0xCCFFFFFF),
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Suka",
                        tint = if (isLiked) Color(0xFFFB7185) else Color(0xCCFFFFFF),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Custom Apple Music-style thin pill scrubber (no M3 thumb line or stop dot)
            val displayFraction = sliderValue.coerceIn(0f, 1f)
            val displayPosMs = if (isDragging && durationMs > 0L) (dragFraction * durationMs).toLong() else positionMs
            val remainingMs = (durationMs - displayPosMs).coerceAtLeast(0L)
            val trackHeightDp = if (isDragging) 10.dp else 6.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(durationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (durationMs > 0L && size.width > 0) {
                                    isDragging = true
                                    dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                if (durationMs > 0L && size.width > 0) {
                                    change.consume()
                                    dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                }
                            },
                            onDragEnd = {
                                if (durationMs > 0L) {
                                    val target = (dragFraction * durationMs).toLong()
                                    positionMs = target
                                    onSeek(target)
                                }
                                isDragging = false
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            if (durationMs > 0L && size.width > 0) {
                                val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val target = (fraction * durationMs).toLong()
                                positionMs = target
                                onSeek(target)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeightDp)
                        .clip(CircleShape)
                        .background(Color(0x38FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(displayFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (isDragging) Color.White else Color(0xD9FFFFFF))
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(displayPosMs),
                    color = Color(0x99FFFFFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (durationMs > 0L) "-${formatTime(remainingMs)}" else track.duration.ifBlank { "--:--" },
                    color = Color(0x99FFFFFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Acak",
                        tint = if (shuffleOn) Color.White else Color(0x70FFFFFF),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Sebelumnya",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(30.dp),
                            strokeWidth = 2.8.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = Color.White,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Ulangi",
                        tint = if (repeatMode > 0) Color.White else Color(0x70FFFFFF),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showPosterSheet) {
        com.sigmamusic.app.ui.components.LyricPosterSheet(
            title = track.title,
            artist = track.artist,
            coverUrl = track.coverUrl,
            lyricLines = lyricLines,
            initialIndex = activeLyricIndex.coerceAtLeast(0),
            onDismiss = { showPosterSheet = false }
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

private fun centerCropSrcRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Rect {
    val srcRatio = srcW.toFloat() / srcH.toFloat()
    val dstRatio = dstW / dstH
    return if (srcRatio > dstRatio) {
        val cropW = (srcH * dstRatio).toInt()
        val left = (srcW - cropW) / 2
        Rect(left, 0, left + cropW, srcH)
    } else {
        val cropH = (srcW / dstRatio).toInt()
        val top = (srcH - cropH) / 2
        Rect(0, top, srcW, top + cropH)
    }
}

private fun shareLyricPoster(
    context: Context,
    coverUrl: String?,
    title: String,
    artist: String,
    lines: List<Pair<Boolean, String>>,
    subLyric: String? = null,
    progress: Float = 0.35f
) {
    CoroutineScope(Dispatchers.IO).launch {
        val coverBitmap: Bitmap? = run {
            val candidates = NetworkModule.coverUrlCandidates(coverUrl)
            val loader = context.imageLoader
            var found: Bitmap? = null
            for (url in candidates) {
                val bmp = runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .size(1080)
                        .allowHardware(false)
                        .build()
                    val res = loader.execute(req)
                    (res.drawable as? BitmapDrawable)?.bitmap
                }.getOrNull()
                if (bmp != null) {
                    found = bmp
                    break
                }
            }
            found
        }

        val w = 1080
        val h = 1920
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Ambient blurred background dengan CENTER-CROP asli (anti gepeng)
        canvas.drawColor(0xFF0A0A0C.toInt())
        if (coverBitmap != null && coverBitmap.width > 0 && coverBitmap.height > 0) {
            val bgSrc = centerCropSrcRect(coverBitmap.width, coverBitmap.height, w.toFloat(), h.toFloat())
            val croppedBg = Bitmap.createBitmap(coverBitmap, bgSrc.left, bgSrc.top, bgSrc.width(), bgSrc.height())
            val tiny = Bitmap.createScaledBitmap(croppedBg, 36, 64, true)
            val blurPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(tiny, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), blurPaint)
            tiny.recycle()
            if (croppedBg != coverBitmap) croppedBg.recycle()
        }
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0x8809090B.toInt(), 0xBD09090B.toInt(), 0xEA050507.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrimPaint)

        // 2. Ukur tinggi lirik dulu biar tinggi card pas & proporsional (nggak melompong)
        val cardLeft = 88f
        val cardRight = w - 88f
        val innerPad = 60f
        val contentX = cardLeft + innerPad
        val contentW = (cardRight - cardLeft - innerPad * 2).toInt()

        val lyricLayouts = lines.map { (isActive, text) ->
            val lPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isActive) 0xFFFFFFFF.toInt() else 0x70FFFFFF
                textSize = if (isActive) 62f else 46f
                typeface = Typeface.create(Typeface.DEFAULT, if (isActive) Typeface.BOLD else Typeface.NORMAL)
            }
            StaticLayout.Builder
                .obtain(text, 0, text.length, lPaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(14f, 1f)
                .build()
        }

        val subLayout = if (!subLyric.isNullOrBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x99FFFFFF.toInt()
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            StaticLayout.Builder
                .obtain(subLyric, 0, subLyric.length, subPaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(8f, 1f)
                .build()
        } else null

        val artSize = 148f
        val headerH = artSize + 36f
        val lyricsH = lyricLayouts.sumOf { it.height + 34 } - 10
        val subH = if (subLayout != null) subLayout.height + 24 else 0
        val footerH = 128f
        val totalCardH = (innerPad * 2 + headerH + 40f + lyricsH + subH + 44f + footerH).coerceIn(720f, 1440f)
        val cardTop = (h - totalCardH) / 2f
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardTop + totalCardH)

        // 3. Card glassmorphism
        val cardRadius = 48f
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x38FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardFill)
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardBorder)

        // 4. Cover art 1:1 dengan CENTER-CROP asli
        val artTop = cardTop + innerPad
        val artRect = RectF(contentX, artTop, contentX + artSize, artTop + artSize)
        if (coverBitmap != null && coverBitmap.width > 0 && coverBitmap.height > 0) {
            val clipPath = Path().apply {
                addRoundRect(artRect, 24f, 24f, Path.Direction.CW)
            }
            val thumbSrc = centerCropSrcRect(coverBitmap.width, coverBitmap.height, artSize, artSize)
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(coverBitmap, thumbSrc, artRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
            canvas.drawRoundRect(artRect, 24f, 24f, cardBorder)
        } else {
            canvas.drawRoundRect(artRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2AFFFFFF })
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xBDFFFFFF.toInt()
            textSize = 33f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val metaX = contentX + artSize + 30f
        canvas.drawText(title.take(22), metaX, artTop + 64f, titlePaint)
        canvas.drawText(artist.take(26), metaX, artTop + 112f, artistPaint)

        // Garis pemisah tipis
        val divY = artTop + artSize + 36f
        canvas.drawLine(contentX, divY, cardRight - innerPad, divY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x26FFFFFF
            strokeWidth = 2f
        })

        // 5. Render lirik
        var cursorY = divY + 46f
        lyricLayouts.forEach { layout ->
            canvas.save()
            canvas.translate(contentX, cursorY)
            layout.draw(canvas)
            canvas.restore()
            cursorY += layout.height + 34f
        }
        if (subLayout != null) {
            canvas.save()
            canvas.translate(contentX, cursorY - 6f)
            subLayout.draw(canvas)
            canvas.restore()
        }

        // 6. Progress bar & footer Σ-MUSIC
        val barY = cardRect.bottom - innerPad - 78f
        val barW = cardRight - cardLeft - innerPad * 2
        val barFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEEFFFFFF.toInt() }
        canvas.drawRoundRect(RectF(contentX, barY, contentX + barW, barY + 8f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF })
        val fillW = barW * progress.coerceIn(0.08f, 1f)
        canvas.drawRoundRect(RectF(contentX, barY, contentX + fillW, barY + 8f), 4f, 4f, barFg)
        canvas.drawCircle(contentX + fillW, barY + 4f, 10f, barFg)

        canvas.drawText(
            "Σ-MUSIC",
            contentX,
            cardRect.bottom - innerPad,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x90FFFFFF.toInt()
                textSize = 27f
                letterSpacing = 0.16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val outFile = File(dir, "sigma_poster_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            fos.flush()
        }
        bitmap.recycle()

        withContext(Dispatchers.Main) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$title - $artist")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Poster Lirik"))
        }
    }
}


private fun downloadTrackToDevice(
    context: android.content.Context,
    videoId: String,
    title: String,
    artist: String
) {
    try {
        val url = com.sigmamusic.app.data.remote.NetworkModule.buildStreamUrl(videoId)
        val safeTitle = "$artist - $title"
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .take(80)
        val request = android.app.DownloadManager.Request(android.net.Uri.parse(url))
            .setTitle("$title - $artist")
            .setDescription("Mengunduh audio Σ-Music...")
            .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(
                android.os.Environment.DIRECTORY_MUSIC,
                "SigmaMusic/$safeTitle.mp3"
            )
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val dm = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
        dm.enqueue(request)
        android.widget.Toast.makeText(context, "Mengunduh: $title", android.widget.Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        android.widget.Toast.makeText(context, "Gagal mengunduh: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
    }
}
