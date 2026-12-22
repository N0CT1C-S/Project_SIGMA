package com.sigmamusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.random.Random
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.ui.components.TrackArtwork

private val BlockedTitleOrArtistRegex = Regex(
    pattern = """\b(top\s*(100|50|40|20|10)|billboard|hot\s*100|chart\s*hits|nonstop|full\s*album|1\s*hour|ai\s*(music|cover|generated|version|remix|voice|singer)|suno|udio|made\s*with\s*ai|by\s*ai)\b|\((ai)\)|\[(ai)\]""",
    option = RegexOption.IGNORE_CASE
)

private fun TrackDto.isCleanRecommendation(): Boolean {
    val haystack = "$title $artist"
    return !BlockedTitleOrArtistRegex.containsMatchIn(haystack)
}

private val FeedTextSecondary = Color(0xFFB3B3C2)
private val FeedCardBg = Color(0x18FFFFFF)
private val FeedCardBorder = Color(0x22FFFFFF)

/**
 * 8 section feed vertikal ala Spotify untuk tab Beranda Σ-Music.
 * Semua data diambil langsung dari pool lagu yang sudah ada di UI state.
 */
fun LazyListScope.spotifyHomeFeed(
    mixTracks: List<TrackDto>,
    trendingTracks: List<TrackDto>,
    likedTracks: List<TrackDto>,
    historyTracks: List<TrackDto>,
    activeTrack: TrackDto?,
    isPlaying: Boolean,
    onPlayTrack: (TrackDto, List<TrackDto>) -> Unit,
    onToggleLike: (TrackDto) -> Unit,
    onAddToPlaylist: (TrackDto) -> Unit,
    onArtistClick: (String) -> Unit
) {
    val rawPool = (historyTracks + mixTracks + trendingTracks + likedTracks).distinctBy { it.id }
    val filteredPool = rawPool.filter { it.isCleanRecommendation() }
    val basePool = if (filteredPool.isNotEmpty()) filteredPool else rawPool
    // Acak urutan berdasarkan jumlah lagu + jam agar rekomendasi tidak selalu itu-itu terus
    val sessionSeed = (System.currentTimeMillis() / 600_000L).toInt() xor basePool.size
    val allPool = basePool.shuffled(Random(sessionSeed))
    val cleanTrending = trendingTracks.filter { it.isCleanRecommendation() }
    val trendingDisplay = (if (cleanTrending.isNotEmpty()) cleanTrending else trendingTracks)
        .shuffled(Random(sessionSeed + 7))
    if (allPool.isEmpty()) return

    val topArtists = allPool
        .groupBy { it.artist.trim() }
        .filter { it.key.isNotBlank() }
        .entries
        .sortedByDescending { it.value.size }
        .take(10)

    val primaryArtist = topArtists.firstOrNull()?.key ?: allPool.first().artist
    val primaryArtistTracks = topArtists.firstOrNull()?.value ?: allPool.take(6)
    val featuredTrack = activeTrack ?: mixTracks.firstOrNull() ?: trendingTracks.firstOrNull() ?: allPool.first()
    val madeForYouTrack = mixTracks.getOrNull(1) ?: trendingTracks.firstOrNull() ?: featuredTrack
    val likedIds = likedTracks.map { it.id }.toSet()

    // 1. QUICK GRID (2 kolom di atas)
    val quickItems = allPool.take(6)
    if (quickItems.size >= 2) {
        item(key = "sp_quick_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickItems.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { track ->
                            val isCurrent = track.id == activeTrack?.id
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) Color(0x30FFFFFF) else FeedCardBg)
                                    .border(
                                        0.8.dp,
                                        if (isCurrent) Color(0x66FFFFFF) else FeedCardBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onPlayTrack(track, quickItems) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackArtwork(
                                    coverUrl = track.coverUrl,
                                    modifier = Modifier.size(54.dp),
                                    cornerRadius = 0,
                                    decodeSizePx = 240
                                )
                                Text(
                                    text = track.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    lineHeight = 14.sp,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // 2. CARD PILIHAN UTAMA (Hero / Featured)
    item(key = "sp_hero_featured") {
        val isCurrent = featuredTrack.id == activeTrack?.id
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF272734), Color(0xFF121218))
                    )
                )
                .border(1.dp, FeedCardBorder, RoundedCornerShape(22.dp))
                .clickable { onPlayTrack(featuredTrack, allPool) }
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TrackArtwork(
                    coverUrl = featuredTrack.coverUrl,
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            rotationY = -12f
                            rotationX = 5f
                            cameraDistance = 12f * density
                            shadowElevation = 24f
                        }
                        .border(1.2.dp, Color(0x55FFFFFF), RoundedCornerShape(16.dp)),
                    cornerRadius = 16,
                    decodeSizePx = 420
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isCurrent) "SEDANG DIPUTAR" else "PILIHAN UTAMA",
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = featuredTrack.title,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = featuredTrack.artist,
                        color = FeedTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onPlayTrack(featuredTrack, allPool) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Putar",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    // 3. LAGU YANG KAMU SUKA (carousel kotak)
    if (likedTracks.isNotEmpty()) {
        item(key = "sp_liked_carousel") {
            FeedSectionBlock(
                eyebrow = "KOLEKSI FAVORIT",
                title = "Lagu yang Kamu Suka"
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(likedTracks.take(12), key = { "sp_like_${it.id}" }) { track ->
                        FeedSquareCard(
                            track = track,
                            label = "DISUKAI",
                            isCurrent = track.id == activeTrack?.id,
                            isPlaying = isPlaying,
                            onClick = { onPlayTrack(track, likedTracks) }
                        )
                    }
                }
            }
        }
    }

    // 4. LAINNYA SEPERTI [ARTIS]
    item(key = "sp_more_like_artist") {
        val artistAvatar = primaryArtistTracks.firstOrNull()?.coverUrl
        val similarPool = remember(allPool, primaryArtist) {
            (primaryArtistTracks + allPool.filter { it.artist != primaryArtist }).distinctBy { it.id }.take(12)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onArtistClick(primaryArtist) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrackArtwork(
                    coverUrl = artistAvatar,
                    modifier = Modifier.size(42.dp),
                    cornerRadius = 8,
                    decodeSizePx = 180
                )
                Column {
                    Text(
                        text = "LAINNYA SEPERTI",
                        color = FeedTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = primaryArtist,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(similarPool, key = { "sp_sim_${it.id}" }) { track ->
                    FeedSquareCard(
                        track = track,
                        label = null,
                        isCurrent = track.id == activeTrack?.id,
                        isPlaying = isPlaying,
                        onClick = { onPlayTrack(track, similarPool) }
                    )
                }
            }
        }
    }

    // 5. ARTIS FAVORITMU (foto bulat)
    if (topArtists.isNotEmpty()) {
        item(key = "sp_favorite_artists") {
            FeedSectionBlock(
                eyebrow = "SERING DIPUTAR",
                title = "Artis Favoritmu"
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(topArtists, key = { "sp_art_${it.key}" }) { (artistName, songs) ->
                        Column(
                            modifier = Modifier
                                .width(104.dp)
                                .clickable { onArtistClick(artistName) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrackArtwork(
                                coverUrl = songs.firstOrNull()?.coverUrl,
                                modifier = Modifier
                                    .size(96.dp)
                                    .border(1.dp, FeedCardBorder, CircleShape),
                                cornerRadius = 48,
                                decodeSizePx = 320
                            )
                            Text(
                                text = artistName,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // 6. TANGGA LAGU / SEDANG TREN (carousel kotak besar)
    if (trendingTracks.isNotEmpty()) {
        item(key = "sp_trending_charts") {
            FeedSectionBlock(
                eyebrow = "TANGGA LAGU",
                title = "Sedang Tren"
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(trendingDisplay.take(15), key = { "sp_tr_${it.id}" }) { track ->
                        FeedSquareCard(
                            track = track,
                            label = "TREN",
                            isCurrent = track.id == activeTrack?.id,
                            isPlaying = isPlaying,
                            cardWidthDp = 160,
                            onClick = { onPlayTrack(track, trendingDisplay) }
                        )
                    }
                }
            }
        }
    }

    // 7. UNTUK PENGGEMAR [ARTIS] / TERBAIK DARI ARTIS
    if (topArtists.size >= 2) {
        item(key = "sp_for_fans") {
            val fanArtist = topArtists[1].key
            val fanSongs = topArtists[1].value
            val fanPool = remember(fanSongs, allPool) {
                (fanSongs + allPool.filter { it.artist != fanArtist }).distinctBy { it.id }.take(10)
            }
            FeedSectionBlock(
                eyebrow = "TERBAIK DARI ARTIS",
                title = "Untuk Penggemar $fanArtist"
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(fanPool, key = { "sp_fan_${it.id}" }) { track ->
                        FeedSquareCard(
                            track = track,
                            label = "RADIO",
                            isCurrent = track.id == activeTrack?.id,
                            isPlaying = isPlaying,
                            onClick = { onPlayTrack(track, fanPool) }
                        )
                    }
                }
            }
        }
    }

    // 8. DIBUAT UNTUKMU (Featured Card Besar)
    item(key = "sp_made_for_you") {
        val isLiked = madeForYouTrack.id in likedIds
        val isCurrent = madeForYouTrack.id == activeTrack?.id
        val previewQueue = remember(mixTracks, trendingTracks) {
            (mixTracks + trendingDisplay).filter { it.isCleanRecommendation() }.distinctBy { it.id }.ifEmpty { allPool }.take(10)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF232536), Color(0xFF101016))
                    )
                )
                .border(1.dp, FeedCardBorder, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TrackArtwork(
                    coverUrl = madeForYouTrack.coverUrl,
                    modifier = Modifier
                        .size(70.dp)
                        .graphicsLayer {
                            rotationY = 10f
                            rotationX = 4f
                            cameraDistance = 12f * density
                            shadowElevation = 20f
                        }
                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp)),
                    cornerRadius = 12,
                    decodeSizePx = 300
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DIBUAT UNTUKMU",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp
                    )
                    Text(
                        text = "Mix ${madeForYouTrack.artist}",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = previewQueue.take(3).joinToString(", ") { it.title },
                        color = FeedTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                            .border(0.8.dp, Color(0x38FFFFFF), CircleShape)
                            .clickable { onPlayTrack(madeForYouTrack, previewQueue) }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Pratinjau",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x1FFFFFFF))
                            .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                            .clickable { onAddToPlaylist(madeForYouTrack) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Tambah ke playlist",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x1FFFFFFF))
                            .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                            .clickable { onToggleLike(madeForYouTrack) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Suka",
                            tint = if (isLiked) Color(0xFFF43F5E) else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onPlayTrack(madeForYouTrack, previewQueue) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Putar",
                        tint = Color.Black,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedSectionBlock(
    eyebrow: String,
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(
                text = eyebrow,
                color = FeedTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.3.sp
            )
            Text(
                text = title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        content()
    }
}

@Composable
private fun FeedSquareCard(
    track: TrackDto,
    label: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    cardWidthDp: Int = 148,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(cardWidthDp.dp)
            .graphicsLayer {
                rotationY = if (isCurrent) -6f else -2.5f
                rotationX = if (isCurrent) 3f else 1.2f
                cameraDistance = 14f * density
                shadowElevation = if (isCurrent) 20f else 10f
            }
            .clip(RoundedCornerShape(18.dp))
            .background(if (isCurrent) Color(0x1EFFFFFF) else Color.Transparent)
            .border(
                1.dp,
                if (isCurrent) Color(0x66FFFFFF) else FeedCardBorder,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((cardWidthDp - 16).dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x26FFFFFF))
        ) {
            TrackArtwork(
                coverUrl = track.coverUrl,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 12,
                decodeSizePx = 520
            )
            if (!label.isNullOrBlank() || isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isCurrent) "DIPUTAR" else label.orEmpty(),
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xB8000000))
                    .border(1.dp, Color(0x38FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = FeedTextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
