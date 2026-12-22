package com.sigmamusic.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.data.remote.dto.WrappedSummary
import com.sigmamusic.app.ui.components.TrackArtwork
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

private fun resolveWrappedAuraTag(days: Int): String = when {
    days <= 0 -> "PADAM"
    days < 3 -> "API MENYALA"
    days < 7 -> "API SUKI"
    days < 14 -> "API MEWING"
    days < 30 -> "API SIGMA"
    days < 365 -> "API SIGMA • MAX"
    else -> "API AURA 999999++"
}

private fun shareWrappedCard(
    context: Context,
    username: String,
    summary: WrappedSummary
) {
    val width = 1080
    val height = 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(0xFF1E1B4B.toInt(), 0xFF4C1D95.toInt(), 0xFF09090B.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val cardRect = RectF(70f, 120f, width - 70f, height - 120f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA12121A.toInt()
    }
    canvas.drawRoundRect(cardRect, 64f, 64f, cardPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = 0x55FFFFFF.toInt()
    }
    canvas.drawRoundRect(cardRect, 64f, 64f, borderPaint)

    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = 0xFFFFFFFF.toInt()
    }

    centerPaint.textSize = 40f
    centerPaint.isFakeBoldText = true
    centerPaint.color = 0xCCFFFFFF.toInt()
    canvas.drawText("Σ-MUSIC WRAPPED", width / 2f, 250f, centerPaint)

    centerPaint.textSize = 58f
    centerPaint.color = 0xFFFFFFFF.toInt()
    canvas.drawText(username.ifBlank { "Sigma" }, width / 2f, 345f, centerPaint)

    centerPaint.textSize = 34f
    centerPaint.isFakeBoldText = false
    centerPaint.color = 0xFFCBD5E1.toInt()
    canvas.drawText("Total Waktu Dengar", width / 2f, 490f, centerPaint)

    centerPaint.textSize = 156f
    centerPaint.isFakeBoldText = true
    centerPaint.color = 0xFFFFFFFF.toInt()
    canvas.drawText("${summary.totalMinutes}", width / 2f, 650f, centerPaint)

    centerPaint.textSize = 44f
    centerPaint.color = 0xFFE2E8F0.toInt()
    canvas.drawText("menit • ${summary.totalPlays}x putar • ${summary.uniqueArtists} artis", width / 2f, 730f, centerPaint)

    // Top Artist & Track
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF.toInt() }
    val artistRect = RectF(130f, 820f, width - 130f, 990f)
    canvas.drawRoundRect(artistRect, 36f, 36f, boxPaint)

    centerPaint.textSize = 28f
    centerPaint.color = 0xFF94A3B8.toInt()
    canvas.drawText("ARTIS TERATAS", width / 2f, 880f, centerPaint)

    centerPaint.textSize = 52f
    centerPaint.isFakeBoldText = true
    centerPaint.color = 0xFFFFFFFF.toInt()
    canvas.drawText(summary.topArtist.take(28), width / 2f, 950f, centerPaint)

    val trackRect = RectF(130f, 1020f, width - 130f, 1190f)
    canvas.drawRoundRect(trackRect, 36f, 36f, boxPaint)

    centerPaint.textSize = 28f
    centerPaint.color = 0xFF94A3B8.toInt()
    canvas.drawText("LAGU ANDALAN", width / 2f, 1080f, centerPaint)

    centerPaint.textSize = 48f
    centerPaint.isFakeBoldText = true
    centerPaint.color = 0xFFFFFFFF.toInt()
    canvas.drawText(summary.topTrack.take(30), width / 2f, 1150f, centerPaint)

    // Top 5 list
    val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 36f
        isFakeBoldText = true
    }
    var y = 1300f
    leftPaint.color = 0xFF94A3B8.toInt()
    leftPaint.textSize = 30f
    canvas.drawText("TOP 5 LAGU MINGGU INI", 140f, y, leftPaint)
    y += 58f
    leftPaint.color = 0xFFFFFFFF.toInt()
    leftPaint.textSize = 36f
    summary.topTracks.take(5).forEachIndexed { idx, song ->
        val label = "${idx + 1}. ${song.title.take(26)} — ${song.artist.take(18)}"
        canvas.drawText(label, 140f, y, leftPaint)
        y += 62f
    }

    centerPaint.textSize = 36f
    centerPaint.isFakeBoldText = true
    centerPaint.color = 0xFFFB923C.toInt()
    canvas.drawText(
        "🔥 ${summary.streakDays} hari streak (${resolveWrappedAuraTag(summary.streakDays)})",
        width / 2f,
        1710f,
        centerPaint
    )

    val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
    val outFile = File(dir, "sigma_wrapped_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        fos.flush()
    }
    bitmap.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareText = buildString {
        append("🎧 Rekap Σ-Music Wrapped aku minggu ini!\n")
        append("Total ${summary.totalMinutes} menit (${summary.totalPlays}x putar) bareng ${summary.uniqueArtists} artis.\n")
        append("Artis favorit: ${summary.topArtist}\n")
        append("Lagu andalan: ${summary.topTrack}\n")
        append("🔥 Streak: ${summary.streakDays} hari (${resolveWrappedAuraTag(summary.streakDays)})")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Σ-Music Wrapped")
        putExtra(Intent.EXTRA_TEXT, shareText)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, "Bagikan Wrapped ke WA / IG / lainnya").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(chooser) }
}

@Composable
fun WrappedStoryOverlay(
    username: String,
    summary: WrappedSummary,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onPlayTrack: (TrackDto) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val totalSlides = 10
    var slideIndex by remember { mutableIntStateOf(0) }
    var slideProgress by remember { mutableFloatStateOf(0f) }

    val topTrackDto = summary.topTracks.firstOrNull()
    val secondTrack = summary.topTracks.getOrNull(1)
    val thirdTrack = summary.topTracks.getOrNull(2)
    val slideTrack = remember(slideIndex, summary.topTracks) {
        when (slideIndex) {
            6 -> secondTrack ?: topTrackDto
            7 -> thirdTrack ?: topTrackDto
            else -> topTrackDto
        }
    }
    var lastAutoPlayedId by remember { mutableStateOf(topTrackDto?.id) }

    LaunchedEffect(slideTrack?.id) {
        val target = slideTrack ?: return@LaunchedEffect
        if (target.id != lastAutoPlayedId) {
            lastAutoPlayedId = target.id
            onPlayTrack(target)
        }
    }

    val palettes = remember {
        listOf(
            listOf(Color(0xFF1E1B4B), Color(0xFF09090B)),
            listOf(Color(0xFF064E3B), Color(0xFF09090B)),
            listOf(Color(0xFF1E3A8A), Color(0xFF09090B)),
            listOf(Color(0xFF581C87), Color(0xFF09090B)),
            listOf(Color(0xFF831843), Color(0xFF09090B)),
            listOf(Color(0xFF7C2D12), Color(0xFF09090B)),
            listOf(Color(0xFF115E59), Color(0xFF09090B)),
            listOf(Color(0xFF3F3F46), Color(0xFF09090B)),
            listOf(Color(0xFF9A3412), Color(0xFF09090B)),
            listOf(Color(0xFF18181B), Color(0xFF09090B))
        )
    }

    val avgPlaysPerDay = remember(summary.totalPlays) {
        (summary.totalPlays / 7).coerceAtLeast(if (summary.totalPlays > 0) 1 else 0)
    }
    val avgMinutesPerDay = remember(summary.totalMinutes) {
        (summary.totalMinutes / 7).coerceAtLeast(if (summary.totalMinutes > 0) 1 else 0)
    }

    LaunchedEffect(slideIndex) {
        slideProgress = 0f
        val durationMs = 5500L
        val tick = 50L
        val steps = (durationMs / tick).toInt()
        for (i in 1..steps) {
            delay(tick)
            slideProgress = i.toFloat() / steps.toFloat()
        }
        if (slideIndex < totalSlides - 1) {
            slideIndex++
        }
    }

    val activeCover = remember(slideTrack?.coverUrl, topTrackDto?.coverUrl) {
        NetworkModule.upgradeCoverUrl(slideTrack?.coverUrl ?: topTrackDto?.coverUrl)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(palettes[slideIndex % palettes.size]))
    ) {
        if (!activeCover.isNullOrBlank()) {
            AsyncImage(
                model = activeCover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(42.dp)
            )
        }

        // Area tap kiri (prev) & kanan (next)
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (slideIndex > 0) slideIndex--
                    }
            )
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (slideIndex < totalSlides - 1) slideIndex++ else onClose()
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: 10 progress bar + tombol share, play/pause, close
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until totalSlides) {
                        val fill = when {
                            i < slideIndex -> 1f
                            i == slideIndex -> slideProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color(0x40FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fill)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Σ-WRAPPED • ${slideIndex + 1}/$totalSlides",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { shareWrappedCard(context, username, summary) }) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Bagikan",
                                tint = Color.White
                            )
                        }
                        if (topTrackDto != null) {
                            IconButton(onClick = onTogglePlayPause) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Konten 10 Slide
            AnimatedContent(
                targetState = slideIndex,
                transitionSpec = { fadeIn(tween(240, easing = LinearEasing)) togetherWith fadeOut(tween(180)) },
                label = "wrapped_slide_10",
                modifier = Modifier.weight(1f)
            ) { idx ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when (idx) {
                        0 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Hai, ${username.ifBlank { "Sigma" }}", color = Color(0xCCFFFFFF), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Ini Rekap\nMusik Kamu",
                                color = Color.White,
                                fontSize = 38.sp,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Text("10 momen musik terbaikmu minggu ini", color = Color(0x99FFFFFF), fontSize = 13.sp)
                        }

                        1 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("TOTAL WAKTU DENGAR", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                            Text("${summary.totalMinutes}", color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Black)
                            Text("menit di Σ-Music", color = Color(0xDDFFFFFF), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Rata-rata ~$avgMinutesPerDay menit tiap hari", color = Color(0x99FFFFFF), fontSize = 13.sp)
                        }

                        2 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("TOTAL PEMUTARAN", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                            Text("${summary.totalPlays}x", color = Color.White, fontSize = 74.sp, fontWeight = FontWeight.Black)
                            Text("lagu diputar minggu ini", color = Color(0xDDFFFFFF), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Sekitar $avgPlaysPerDay kali putar per hari", color = Color(0xAAFFFFFF), fontSize = 13.sp)
                        }

                        3 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("EKSPLORASI MUSIK", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                            Text("${summary.uniqueArtists}", color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Black)
                            Text("artis berbeda masuk telingamu", color = Color(0xDDFFFFFF), fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("Selera musikmu nggak monoton nih", color = Color(0xAAFFFFFF), fontSize = 13.sp)
                        }

                        4 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("ARTIS PALING SERING DIPUTAR", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                            Text(
                                summary.topArtist,
                                color = Color.White,
                                fontSize = 34.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Text("Dominan banget di playlistmu minggu ini", color = Color(0xAAFFFFFF), fontSize = 13.sp)
                        }

                        5 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("LAGU #1 ANDALANMU", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            if (topTrackDto != null) {
                                TrackArtwork(
                                    coverUrl = topTrackDto.coverUrl,
                                    modifier = Modifier
                                        .size(210.dp)
                                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(24.dp)),
                                    cornerRadius = 24,
                                    decodeSizePx = 720
                                )
                            }
                            Text(summary.topTrack, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(topTrackDto?.artist ?: summary.topArtist, color = Color(0xBBFFFFFF), fontSize = 15.sp)
                        }

                        6 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("RUNNER UP • #2", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            if (secondTrack != null) {
                                TrackArtwork(
                                    coverUrl = secondTrack.coverUrl,
                                    modifier = Modifier
                                        .size(190.dp)
                                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(22.dp)),
                                    cornerRadius = 22,
                                    decodeSizePx = 640
                                )
                                Text(secondTrack.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(secondTrack.artist, color = Color(0xBBFFFFFF), fontSize = 14.sp)
                            } else {
                                Text("Belum ada lagu #2", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        7 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("POSISI #3 • FAVORIT LAINNYA", color = Color(0xBBFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            if (thirdTrack != null) {
                                TrackArtwork(
                                    coverUrl = thirdTrack.coverUrl,
                                    modifier = Modifier
                                        .size(190.dp)
                                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(22.dp)),
                                    cornerRadius = 22,
                                    decodeSizePx = 640
                                )
                                Text(thirdTrack.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(thirdTrack.artist, color = Color(0xBBFFFFFF), fontSize = 14.sp)
                            } else {
                                Text("Putar lebih banyak lagu buat ngisi posisi #3", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }

                        8 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFB923C),
                                modifier = Modifier.size(64.dp)
                            )
                            Text("${summary.streakDays} hari", color = Color(0xFFFB923C), fontSize = 56.sp, fontWeight = FontWeight.Black)
                            Text(resolveWrappedAuraTag(summary.streakDays), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                            Text("Rekor terbaikmu: ${maxOf(summary.streakDays, summary.bestStreak)} hari", color = Color(0xBBFFFFFF), fontSize = 14.sp)
                        }

                        else -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Top 5 Lagu Minggu Ini", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                            summary.topTracks.take(5).forEachIndexed { rank, song ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0x1FFFFFFF))
                                        .clickable { lastAutoPlayedId = song.id; onPlayTrack(song) }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("${rank + 1}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.width(18.dp))
                                    TrackArtwork(coverUrl = song.coverUrl, modifier = Modifier.size(38.dp), cornerRadius = 8, decodeSizePx = 180)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(song.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(song.artist, color = Color(0xAAFFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable { shareWrappedCard(context, username, summary) }
                                    .padding(horizontal = 22.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Text("Bagikan ke WA / IG", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Footer lagu pengiring sesuai section aktif
            val footerTrack = slideTrack ?: topTrackDto
            if (footerTrack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color(0x2BFFFFFF))
                        .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrackArtwork(coverUrl = footerTrack.coverUrl, modifier = Modifier.size(30.dp), cornerRadius = 15, decodeSizePx = 150)
                    Text(
                        text = "Memutar: ${footerTrack.title} • ${footerTrack.artist}",
                        color = Color.White,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
