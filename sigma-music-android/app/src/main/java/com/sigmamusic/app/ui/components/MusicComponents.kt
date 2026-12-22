package com.sigmamusic.app.ui.components

import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Maximize
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.TrackDto

val SigmaBg = Color(0xFF0C0C0F)
val SigmaGlassCard = Color(0x0DFFFFFF)
val SigmaGlassElevated = Color(0x181C1C24)
val SigmaBorder = Color(0x24FFFFFF)
val SigmaTextPrimary = Color(0xFFFAFAFA)
val SigmaTextSecondary = Color(0xC2E4E4E7)

@Composable
fun TrackArtwork(
    coverUrl: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 12,
    decodeSizePx: Int = 800
) {
    val candidates = androidx.compose.runtime.remember(coverUrl) {
        NetworkModule.coverUrlCandidates(coverUrl)
    }
    var candidateIndex by androidx.compose.runtime.remember(coverUrl) {
        androidx.compose.runtime.mutableIntStateOf(0)
    }
    val activeUrl = candidates.getOrNull(candidateIndex)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(Color(0xFF1A1A20))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(cornerRadius.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!activeUrl.isNullOrBlank()) {
            val ctx = LocalContext.current
            val req = androidx.compose.runtime.remember(activeUrl, decodeSizePx) {
                ImageRequest.Builder(ctx)
                    .data(activeUrl)
                    .size(decodeSizePx)
                    .crossfade(false)
                    .allowHardware(true)
                    .build()
            }
            val needsLetterboxCrop = activeUrl.contains("ytimg.com") && (
                activeUrl.contains("/hqdefault.jpg") ||
                    activeUrl.contains("/sddefault.jpg") ||
                    activeUrl.contains("/default.jpg")
                )
            val cropScale = if (needsLetterboxCrop) 1.38f else 1.0f
            AsyncImage(
                model = req,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = {
                    if (candidateIndex + 1 < candidates.size) {
                        candidateIndex += 1
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = cropScale
                        scaleY = cropScale
                    }
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = SigmaTextSecondary
            )
        }
    }
}


@Composable
fun PlaylistCollageArtwork(
    coverUrls: List<String>,
    fallbackCoverUrl: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 12
) {
    val cleanCovers = (coverUrls + listOfNotNull(fallbackCoverUrl))
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

    if (cleanCovers.size >= 4) {
        val top4 = cleanCovers.take(4)
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadius.dp))
                .background(Color(0xFF1A1A20))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(cornerRadius.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TrackArtwork(
                        coverUrl = top4[0],
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        cornerRadius = 0,
                        decodeSizePx = 180
                    )
                    TrackArtwork(
                        coverUrl = top4[1],
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        cornerRadius = 0,
                        decodeSizePx = 180
                    )
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TrackArtwork(
                        coverUrl = top4[2],
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        cornerRadius = 0,
                        decodeSizePx = 180
                    )
                    TrackArtwork(
                        coverUrl = top4[3],
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        cornerRadius = 0,
                        decodeSizePx = 180
                    )
                }
            }
        }
    } else {
        TrackArtwork(
            coverUrl = cleanCovers.firstOrNull() ?: fallbackCoverUrl,
            modifier = modifier,
            cornerRadius = cornerRadius,
            decodeSizePx = 256
        )
    }
}

@Composable
fun LiveLyricTickerCard(
    track: TrackDto,
    isPlaying: Boolean,
    lyricPreview: String,
    translatedPreview: String?,
    onOpenLyricsTab: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x241C1C24))
            .border(0.85.dp, Color(0x38FFFFFF), RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenLyricsTab)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TrackArtwork(
            coverUrl = track.coverUrl,
            modifier = Modifier.size(44.dp),
            cornerRadius = 11,
            decodeSizePx = 300
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = SigmaTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = lyricPreview.ifBlank { "Ketuk untuk buka lirik sinkron..." },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!translatedPreview.isNullOrBlank()) {
                Text(
                    text = translatedPreview,
                    color = Color(0xFFD4D4D8),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0x1AFFFFFF))
                .clickable(onClick = onOpenNowPlaying),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Maximize,
                contentDescription = "Buka Now Playing",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun TrackRowItem(
    track: TrackDto,
    isCurrent: Boolean,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onArtistClick: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    val rowBg by androidx.compose.animation.animateColorAsState(
        targetValue = if (isCurrent) Color(0x18FFFFFF) else Color.Transparent,
        animationSpec = androidx.compose.animation.core.tween(260),
        label = "trackRowBg"
    )
    val rowBorder by androidx.compose.animation.animateColorAsState(
        targetValue = if (isCurrent) Color(0x30FFFFFF) else Color.Transparent,
        animationSpec = androidx.compose.animation.core.tween(260),
        label = "trackRowBorder"
    )

    val appearProgress = androidx.compose.runtime.remember(track.id) {
        androidx.compose.animation.core.Animatable(0f)
    }

    androidx.compose.runtime.LaunchedEffect(track.id) {
        appearProgress.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = 220,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = appearProgress.value
                alpha = p
                translationY = (1f - p) * 18f
            }
            .clip(RoundedCornerShape(22.dp))
            .background(rowBg)
            .border(1.dp, rowBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(
            coverUrl = track.coverUrl,
            modifier = Modifier.size(50.dp),
            cornerRadius = 11,
            decodeSizePx = 180
        )
        Spacer(modifier = Modifier.width(11.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = SigmaTextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onArtistClick(track.artist) }
            )
        }
        IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.PlaylistAdd,
                contentDescription = "Tambah ke Playlist",
                tint = SigmaTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onToggleLike, modifier = Modifier.size(30.dp)) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Suka",
                tint = if (isLiked) Color(0xFFFB7185) else SigmaTextSecondary,
                modifier = Modifier.size(17.dp)
            )
        }
        if (onRemoveFromPlaylist != null) {
            IconButton(onClick = onRemoveFromPlaylist, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Hapus dari Playlist",
                    tint = Color(0xFFF87171),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: TrackDto,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val shape = RoundedCornerShape(22.dp)
    val glassModifier = if (hazeState != null) {
        Modifier
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xFF14141C),
                    tint = HazeTint(Color(0x9E14141C)),
                    blurRadius = 28.dp,
                    noiseFactor = 0.04f
                )
            )
    } else {
        Modifier.clip(shape)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(glassModifier)
            .clickable(onClick = onClick),
        color = if (hazeState != null) Color.Transparent else Color(0xB8181822),
        shape = shape,
        border = BorderStroke(0.85.dp, Color(0x47FFFFFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                coverUrl = track.coverUrl,
                modifier = Modifier.size(44.dp),
                cornerRadius = 10,
                decodeSizePx = 280
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBuffering) "Memuat..." else track.artist,
                    color = if (isBuffering) Color(0xCCFFFFFF) else Color(0x8CFFFFFF),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isBuffering) {
                CircularProgressIndicator(
                    color = Color(0xCCFFFFFF),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onNext,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Berikutnya",
                    tint = Color(0xE6FFFFFF),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
