package com.sigmamusic.app.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.animation.core.LinearEasing
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.TrackDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class CollagePreset(val label: String, val bgTop: Long, val bgMid: Long, val bgBot: Long, val tilt: Float) {
    AMBIENT("Ambient", 0xFF141B1C, 0xFF2B3A3A, 0xFF0B0D0D, 0f),
    MOSS("Moss", 0xFF18201D, 0xFF334239, 0xFF0A0D0C, 0f),
    OCEAN("Ocean", 0xFF172227, 0xFF30454A, 0xFF0A0E10, 0f),
    PLUM("Plum", 0xFF241C25, 0xFF493545, 0xFF100C11, 0f),
    SAND("Sand", 0xFF2A2520, 0xFF5A4A3A, 0xFF110E0B, 0f)
}

enum class CollageLayout(val label: String) {
    KISI("Kisi"),
    RAK("Rak"),
    MENARA("Menara"),
    UTAMA("Utama"),
    LINGKAR("Lingkar"),
    KORSEL("Korsel")
}

private enum class CollageTool(val label: String, val icon: ImageVector) {
    LATAR("Latar", Icons.Rounded.Image),
    SUSUN("Susun", Icons.Rounded.GridView),
    KACA("Kaca", Icons.Rounded.Layers),
    CAHAYA("Cahaya", Icons.Rounded.WbSunny),
    FILM("Film", Icons.Rounded.MovieFilter),
    TEKS("Teks", Icons.Rounded.TextFields),
    STIKER("Stiker", Icons.Rounded.StickyNote2),
    LAGU("Lagu", Icons.Rounded.LibraryMusic)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongPosterCollageSheet(
    tracks: List<TrackDto>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val cleanPool = remember(tracks) {
        tracks.distinctBy { it.id }.ifEmpty { emptyList() }
    }
    var selectedTracks by remember(cleanPool) {
        mutableStateOf(cleanPool.take(6))
    }
    var preset by remember { mutableStateOf(CollagePreset.AMBIENT) }
    var layout by remember { mutableStateOf(CollageLayout.LINGKAR) }
    var activeTool by remember { mutableStateOf(CollageTool.SUSUN) }
    var glassStrength by remember { mutableStateOf(true) }
    var sparkleGlow by remember { mutableStateOf(true) }
    var filmGrain by remember { mutableStateOf(true) }
    var showTitleText by remember { mutableStateOf(true) }
    var seed by remember { mutableIntStateOf(1) }
    var isPreviewPlaying by remember { mutableStateOf(true) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTracks, preset, layout, glassStrength, sparkleGlow, filmGrain, showTitleText, seed) {
        if (selectedTracks.isEmpty()) return@LaunchedEffect
        isRendering = true
        bitmap = withContext(Dispatchers.IO) {
            renderPosterCollageBitmap(
                context = context,
                tracks = selectedTracks,
                preset = preset,
                layout = layout,
                glass = glassStrength,
                glow = sparkleGlow,
                film = filmGrain,
                showTitle = showTitleText,
                seed = seed
            )
        }
        isRendering = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0C0C0F),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color(0x44FFFFFF))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar ala referensi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp).clickable(onClick = onDismiss)
                    )
                    Text("Poster lagu", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x1AFFFFFF))
                            .clickable {
                                seed += 1
                                if (cleanPool.size > 6) {
                                    selectedTracks = cleanPool.shuffled(Random(seed)).take(6)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Acak ulang", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x1AFFFFFF))
                            .clickable {
                                bitmap?.let { shareCollageBitmap(context, it, shareOnly = true) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Bagikan", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                val bmp = bitmap
                                if (bmp != null) {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { saveCollageToGallery(context, bmp) }
                                        Toast.makeText(
                                            context,
                                            if (ok) "Poster lagu disimpan ke Galeri" else "Gagal menyimpan poster",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Simpan", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Bar kontrol Story + Acak + Play
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1AFFFFFF))
                        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text("9:16 Story", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x1AFFFFFF))
                            .clickable {
                                seed += 1
                                layout = CollageLayout.entries[seed % CollageLayout.entries.size]
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Acak", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x1AFFFFFF))
                            .clickable { isPreviewPlaying = !isPreviewPlaying },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Canvas Preview 9:16: 3D tilt halus + ambient light yang lembut
            val infiniteTransition = rememberInfiniteTransition(label = "collage_live_shimmer")
            val posterTiltX by infiniteTransition.animateFloat(
                initialValue = -1.8f,
                targetValue = 1.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "poster_tilt_x"
            )
            val posterTiltY by infiniteTransition.animateFloat(
                initialValue = 2.2f,
                targetValue = -2.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "poster_tilt_y"
            )
            val posterDepth by infiniteTransition.animateFloat(
                initialValue = 0.985f,
                targetValue = 1.015f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "poster_depth"
            )
            val sweepProgress by infiniteTransition.animateFloat(
                initialValue = -0.6f,
                targetValue = 1.6f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "sweep_progress"
            )
            val albumMotion by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "album_motion"
            )
            val ambientAlpha1 by infiniteTransition.animateFloat(
                initialValue = 0.16f,
                targetValue = 0.52f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "ambient_alpha_1"
            )
            val ambientAlpha2 by infiniteTransition.animateFloat(
                initialValue = 0.12f,
                targetValue = 0.38f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "ambient_alpha_2"
            )
            val density = LocalDensity.current.density

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(316.dp),
                contentAlignment = Alignment.Center
            ) {
                val currentBmp = bitmap
                if (currentBmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(18.dp))
                    ) {
                        Image(
                            bitmap = currentBmp.asImageBitmap(),
                            contentDescription = "Preview Poster Lagu",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // Memberi perspektif 3D tanpa membuat poster terasa goyang.
                                    cameraDistance = 34f * density
                                    rotationX = if (isPreviewPlaying) posterTiltX else 0f
                                    rotationY = if (isPreviewPlaying) posterTiltY else 0f
                                    rotationZ = if (isPreviewPlaying) posterTiltY * 0.12f else 0f
                                    scaleX = if (isPreviewPlaying) posterDepth else 1f
                                    scaleY = if (isPreviewPlaying) posterDepth else 1f
                                    shadowElevation = if (isPreviewPlaying) 22f else 0f
                                }
                        )

                        if (isPreviewPlaying && sparkleGlow) {
                            // Ambient light sweep: tipis, hangat, dan tidak neon.
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = size.width * (sweepProgress - 0.5f) * 0.85f
                                    }
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xFFD8C7A1).copy(alpha = 0.075f),
                                                Color(0xFFB9C7C5).copy(alpha = 0.045f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            // Dua bokeh ambient kecil untuk memberi depth pada bidang poster.
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 28.dp, end = 18.dp)
                                    .size(24.dp)
                                    .graphicsLayer { alpha = ambientAlpha1 }
                            ) {
                                drawCircle(
                                    color = Color(0xFFD9C6A0),
                                    radius = size.minDimension * 0.30f,
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 20.dp, bottom = 58.dp)
                                    .size(18.dp)
                                    .graphicsLayer { alpha = ambientAlpha2 }
                            ) {
                                drawCircle(
                                    color = Color(0xFF9FB8B3),
                                    radius = size.minDimension * 0.28f,
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                            }
                        }
                    }
                } else {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                }
                if (isRendering) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0x99000000))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Merender...", color = Color.White, fontSize = 10.sp)
                    }
                }
            }

            // Gaya siap
            Text("Gaya", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CollagePreset.entries.forEach { p ->
                    val active = preset == p
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { preset = p }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(p.bgMid.toInt()))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) Color.White else Color(0x28FFFFFF),
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val presetIcon = when (p) {
                                CollagePreset.AMBIENT -> Icons.Rounded.BlurOn
                                CollagePreset.MOSS -> Icons.Rounded.GraphicEq
                                CollagePreset.OCEAN -> Icons.Rounded.WaterDrop
                                CollagePreset.PLUM -> Icons.Rounded.NightlightRound
                                CollagePreset.SAND -> Icons.Rounded.WbTwilight
                            }
                            Icon(
                                imageVector = presetIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = p.label,
                            color = if (active) Color.White else Color(0x99FFFFFF),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Susunan
            Text("Susunan", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CollageLayout.entries.forEach { l ->
                    val active = layout == l
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { layout = l }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) Color(0x28FFFFFF) else Color(0x14FFFFFF))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) Color.White else Color(0x24FFFFFF),
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(30.dp)) {
                                val c = if (active) Color.White else Color(0x99FFFFFF)
                                val r = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
                                when (l) {
                                    CollageLayout.KISI -> {
                                        drawRoundRect(c, Offset(0f, 0f), androidx.compose.ui.geometry.Size(13.dp.toPx(), 13.dp.toPx()), r)
                                        drawRoundRect(c, Offset(17.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(13.dp.toPx(), 13.dp.toPx()), r)
                                        drawRoundRect(c, Offset(0f, 17.dp.toPx()), androidx.compose.ui.geometry.Size(13.dp.toPx(), 13.dp.toPx()), r)
                                        drawRoundRect(c, Offset(17.dp.toPx(), 17.dp.toPx()), androidx.compose.ui.geometry.Size(13.dp.toPx(), 13.dp.toPx()), r)
                                    }
                                    CollageLayout.RAK -> {
                                        repeat(3) { i ->
                                            drawRoundRect(c, Offset(0f, i * 11.dp.toPx()), androidx.compose.ui.geometry.Size(30.dp.toPx(), 7.dp.toPx()), r)
                                        }
                                    }
                                    CollageLayout.MENARA -> {
                                        drawRoundRect(c, Offset(3.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(24.dp.toPx(), 7.dp.toPx()), r)
                                        drawRoundRect(c, Offset(7.dp.toPx(), 11.dp.toPx()), androidx.compose.ui.geometry.Size(16.dp.toPx(), 7.dp.toPx()), r)
                                        drawRoundRect(c, Offset(2.dp.toPx(), 22.dp.toPx()), androidx.compose.ui.geometry.Size(26.dp.toPx(), 7.dp.toPx()), r)
                                    }
                                    CollageLayout.UTAMA -> {
                                        drawRoundRect(c, Offset(2.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(26.dp.toPx(), 18.dp.toPx()), r)
                                        drawRoundRect(c, Offset(2.dp.toPx(), 21.dp.toPx()), androidx.compose.ui.geometry.Size(11.dp.toPx(), 9.dp.toPx()), r)
                                        drawRoundRect(c, Offset(17.dp.toPx(), 21.dp.toPx()), androidx.compose.ui.geometry.Size(11.dp.toPx(), 9.dp.toPx()), r)
                                    }
                                    CollageLayout.LINGKAR -> {
                                        drawRoundRect(c, Offset(1.dp.toPx(), 2.dp.toPx()), androidx.compose.ui.geometry.Size(12.dp.toPx(), 12.dp.toPx()), r)
                                        drawRoundRect(c, Offset(17.dp.toPx(), 2.dp.toPx()), androidx.compose.ui.geometry.Size(12.dp.toPx(), 12.dp.toPx()), r)
                                        drawRoundRect(c, Offset(9.dp.toPx(), 10.dp.toPx()), androidx.compose.ui.geometry.Size(12.dp.toPx(), 12.dp.toPx()), r)
                                        drawRoundRect(c, Offset(8.dp.toPx(), 20.dp.toPx()), androidx.compose.ui.geometry.Size(14.dp.toPx(), 9.dp.toPx()), r)
                                    }
                                    CollageLayout.KORSEL -> {
                                        drawRoundRect(c.copy(alpha = 0.55f), Offset(0f, 3.dp.toPx()), androidx.compose.ui.geometry.Size(18.dp.toPx(), 12.dp.toPx()), r)
                                        drawRoundRect(c, Offset(6.dp.toPx(), 9.dp.toPx()), androidx.compose.ui.geometry.Size(18.dp.toPx(), 12.dp.toPx()), r)
                                        drawRoundRect(c.copy(alpha = 0.8f), Offset(12.dp.toPx(), 15.dp.toPx()), androidx.compose.ui.geometry.Size(18.dp.toPx(), 12.dp.toPx()), r)
                                    }
                                }
                            }
                        }
                        Text(
                            text = l.label,
                            color = if (active) Color.White else Color(0x99FFFFFF),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Toolbar bawah ala referensi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollageTool.entries.forEach { tool ->
                    val selected = activeTool == tool
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable {
                            activeTool = tool
                            when (tool) {
                                CollageTool.LATAR -> preset = CollagePreset.entries[(CollagePreset.entries.indexOf(preset) + 1) % CollagePreset.entries.size]
                                CollageTool.SUSUN -> layout = CollageLayout.entries[(layout.ordinal + 1) % CollageLayout.entries.size]
                                CollageTool.KACA -> glassStrength = !glassStrength
                                CollageTool.CAHAYA -> sparkleGlow = !sparkleGlow
                                CollageTool.FILM -> filmGrain = !filmGrain
                                CollageTool.TEKS -> showTitleText = !showTitleText
                                CollageTool.STIKER -> seed += 1
                                CollageTool.LAGU -> if (cleanPool.size > 6) {
                                    seed += 1
                                    selectedTracks = cleanPool.shuffled(Random(seed)).take(6)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.label,
                            tint = if (selected) Color.White else Color(0x88FFFFFF),
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = tool.label,
                            color = if (selected) Color.White else Color(0x88FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

private suspend fun renderPosterCollageBitmap(
    context: Context,
    tracks: List<TrackDto>,
    preset: CollagePreset,
    layout: CollageLayout,
    glass: Boolean,
    glow: Boolean,
    film: Boolean,
    showTitle: Boolean,
    seed: Int
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    // Background gradien
    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, w * 0.7f, h.toFloat(),
            intArrayOf(preset.bgTop.toInt(), preset.bgMid.toInt(), preset.bgBot.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    // Muat cover bitmap secara paralel/berurutan ringan
    val loader = context.imageLoader
    val covers = tracks.take(6).map { track ->
        val candidates = NetworkModule.coverUrlCandidates(track.coverUrl)
        var loaded: Bitmap? = null
        for (url in candidates) {
            val res = runCatching {
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(512)
                    .allowHardware(false)
                    .build()
                (loader.execute(req).drawable as? BitmapDrawable)?.bitmap
            }.getOrNull()
            if (res != null) {
                loaded = res
                break
            }
        }
        loaded
    }

    val cards = tracks.take(6)
    val rects = when (layout) {
        CollageLayout.KISI -> listOf(
            RectF(72f, 220f, 520f, 890f),
            RectF(560f, 220f, 1008f, 890f),
            RectF(72f, 930f, 520f, 1600f),
            RectF(560f, 930f, 1008f, 1600f)
        )
        CollageLayout.RAK -> (0 until minOf(cards.size, 4)).map { i ->
            val top = 210f + i * 365f
            RectF(80f, top, 1000f, top + 320f)
        }
        CollageLayout.MENARA -> (0 until minOf(cards.size, 4)).map { i ->
            val shift = if (i % 2 == 0) 70f else 170f
            val top = 200f + i * 375f
            RectF(shift, top, w - shift, top + 335f)
        }
        CollageLayout.UTAMA -> listOf(
            RectF(140f, 320f, 940f, 1360f),
            RectF(70f, 1390f, 520f, 1730f),
            RectF(560f, 1390f, 1010f, 1730f)
        )
        CollageLayout.LINGKAR -> listOf(
            RectF(78f, 190f, 520f, 640f),
            RectF(560f, 190f, 1002f, 640f),
            RectF(315f, 560f, 765f, 1140f),
            RectF(56f, 980f, 370f, 1430f),
            RectF(710f, 980f, 1024f, 1430f),
            RectF(310f, 1210f, 770f, 1710f)
        )
        CollageLayout.KORSEL -> (0 until minOf(cards.size, 3)).map { i ->
            val left = 80f + i * 110f
            val top = 360f + i * 280f
            RectF(left, top, left + 790f, top + 560f)
        }
    }

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (glass) 0xCC12141E.toInt() else 0xF012141E.toInt()
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x38FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB8FFFFFF.toInt()
        textSize = 24f
    }

    rects.forEachIndexed { idx, rect ->
        val track = cards.getOrNull(idx) ?: return@forEachIndexed
        val cover = covers.getOrNull(idx)

        canvas.save()
        canvas.drawRoundRect(rect, 38f, 38f, cardPaint)
        canvas.drawRoundRect(rect, 38f, 38f, strokePaint)

        val pad = 24f
        val artSize = minOf(rect.width() - pad * 2, rect.height() * 0.62f)
        val artRect = RectF(
            rect.centerX() - artSize / 2f,
            rect.top + pad,
            rect.centerX() + artSize / 2f,
            rect.top + pad + artSize
        )
        if (cover != null && cover.width > 0 && cover.height > 0) {
            val clip = Path().apply { addRoundRect(artRect, 24f, 24f, Path.Direction.CW) }
            val cropW = minOf(cover.width, cover.height)
            val src = Rect(
                (cover.width - cropW) / 2,
                (cover.height - cropW) / 2,
                (cover.width + cropW) / 2,
                (cover.height + cropW) / 2
            )
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawBitmap(cover, src, artRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
        }

        if (showTitle) {
            val textX = rect.left + pad
            val textY = artRect.bottom + 42f
            canvas.drawText(track.title.take(20), textX, textY, titlePaint)
            canvas.drawText(track.artist.take(24), textX, textY + 34f, artistPaint)
        }

        // Mini kontrol |< || >|
        val ctrlY = rect.bottom - 38f
        val ctrlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt() }
        canvas.drawCircle(rect.centerX(), ctrlY, 16f, ctrlPaint)
        canvas.drawCircle(rect.centerX() - 56f, ctrlY, 9f, ctrlPaint)
        canvas.drawCircle(rect.centerX() + 56f, ctrlY, 9f, ctrlPaint)
        canvas.restore()
    }

    if (glow) {
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF }
        val rng = Random(seed + 99)
        repeat(10) {
            canvas.drawCircle(
                rng.nextFloat() * w,
                rng.nextFloat() * h,
                rng.nextFloat() * 6f + 2f,
                sparkPaint
            )
        }
    }

    if (film) {
        val vignette = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0x55000000, 0x00000000, 0x77000000),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignette)
    }

    // Watermark bawah ala referensi
    canvas.drawText(
        "Σ-Music",
        w / 2f - 62f,
        h - 68f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xD9FFFFFF.toInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    )

    return bmp
}

private fun saveCollageToGallery(context: Context, bitmap: Bitmap): Boolean {
    return runCatching {
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "SigmaPoster_${System.currentTimeMillis()}.png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/SigmaMusic")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        } ?: return false
        true
    }.getOrDefault(false)
}

private fun shareCollageBitmap(context: Context, bitmap: Bitmap, shareOnly: Boolean) {
    val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
    val outFile = File(dir, "sigma_collage_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        fos.flush()
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, if (shareOnly) "Bagikan Poster" else "Simpan Poster"))
}
