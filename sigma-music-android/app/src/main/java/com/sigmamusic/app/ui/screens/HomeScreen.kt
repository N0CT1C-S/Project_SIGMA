package com.sigmamusic.app.ui.screens
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn

import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically

import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.DisposableEffect
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.ui.components.LiveLyricTickerCard
import com.sigmamusic.app.ui.components.MiniPlayerBar
import com.sigmamusic.app.ui.components.PlaylistCollageArtwork
import com.sigmamusic.app.ui.components.SigmaBg
import com.sigmamusic.app.ui.components.SigmaBorder
import com.sigmamusic.app.ui.components.SigmaGlassCard
import com.sigmamusic.app.ui.components.SigmaTextSecondary
import com.sigmamusic.app.ui.components.TrackArtwork
import com.sigmamusic.app.ui.components.TrackRowItem
import com.sigmamusic.app.ui.viewmodel.MainMusicViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val MOOD_OPTIONS = listOf(
    "all" to "Semua",
    "pop" to "Pop",
    "jazz" to "Jazz",
    "rnb" to "R&B",
    "hiphop" to "Hip-Hop",
    "rock" to "Rock",
    "lofi" to "Lo-Fi",
    "indie" to "Indie",
    "kpop" to "K-Pop",
    "jpop" to "J-Pop",
    "edm" to "EDM",
    "energize" to "Mengisi energi",
    "happy" to "Senang",
    "workout" to "Olahraga",
    "relax" to "Bersantai",
    "rain" to "Hujan + Perasaan"
)

private data class NavTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabItem("home", "Beranda", Icons.Rounded.Home),
    NavTabItem("lyrics", "Lirik", Icons.Rounded.Mic),
    NavTabItem("likes", "Disukai", Icons.Rounded.Favorite),
    NavTabItem("playlists", "Playlist", Icons.Rounded.QueueMusic),
    NavTabItem("history", "Riwayat", Icons.Rounded.History),
    NavTabItem("wrapped", "Wrapped", Icons.Rounded.Leaderboard)
)

private data class StreakTierStyle(
    val tag: String,
    val caption: String,
    val accentColor: Color,
    val cardBgColors: List<Color>,
    val borderColor: Color,
    val pillBarColors: List<Color>,
    val checkTint: Color
)

private fun resolveStreakTier(days: Int, bestStreak: Int): StreakTierStyle {
    val d = days.coerceAtLeast(0)
    return when {
        d <= 0 -> StreakTierStyle(
            tag = "PADAM",
            caption = "Api padam nih. Putar 1 lagu biar nyala lagi.",
            accentColor = Color(0xFF94A3B8),
            cardBgColors = listOf(Color(0x14FFFFFF), Color(0x0AFFFFFF)),
            borderColor = Color(0x28FFFFFF),
            pillBarColors = listOf(Color(0x661E293B), Color(0x661E293B)),
            checkTint = Color(0xFF94A3B8)
        )
        d < 3 -> StreakTierStyle(
            tag = "API MENYALA • DAY 1",
            caption = "Baru nyala nih, gas terus biar jadi Api Suki!",
            accentColor = Color(0xFFFB923C),
            cardBgColors = listOf(Color(0x24FB923C), Color(0x12FFFFFF)),
            borderColor = Color(0x38FB923C),
            pillBarColors = listOf(Color(0xFFFBBF24), Color(0xFFF97316), Color(0xFFEA580C)),
            checkTint = Color(0xFFFB923C)
        )
        d < 7 -> StreakTierStyle(
            tag = "API SUKI",
            caption = "Udah masuk Api Suki! Dikit lagi naik ke Api Mewing.",
            accentColor = Color(0xFFF97316),
            cardBgColors = listOf(Color(0x24F97316), Color(0x10FFFFFF)),
            borderColor = Color(0x38F97316),
            pillBarColors = listOf(Color(0xFFFB923C), Color(0xFFEA580C)),
            checkTint = Color(0xFFFB923C)
        )
        d < 14 -> StreakTierStyle(
            tag = "API MEWING",
            caption = "Lagi fase Api Mewing nih, lanjut biar naik ke Api Sigma.",
            accentColor = Color(0xFFEF4444),
            cardBgColors = listOf(Color(0x24EF4444), Color(0x10FFFFFF)),
            borderColor = Color(0x38EF4444),
            pillBarColors = listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFEF4444)),
            checkTint = Color(0xFFF87171)
        )
        d < 30 -> StreakTierStyle(
            tag = "API SIGMA",
            caption = "Api Sigma aktif! Gass terus sampai 1 bulan.",
            accentColor = Color(0xFFFACC15),
            cardBgColors = listOf(Color(0x22FACC15), Color(0x10FFFFFF)),
            borderColor = Color(0x38FACC15),
            pillBarColors = listOf(Color(0xFFFACC15), Color(0xFFF97316), Color(0xFF991B1B)),
            checkTint = Color(0xFFFACC15)
        )
        d < 365 -> StreakTierStyle(
            tag = "API SIGMA • MAX",
            caption = "Konsisten parah! Menuju Api Aura 999999++ di 365 hari.",
            accentColor = Color(0xFFC084FC),
            cardBgColors = listOf(Color(0x24A855F7), Color(0x10FFFFFF)),
            borderColor = Color(0x3AA855F7),
            pillBarColors = listOf(Color(0xFF7E22CE), Color(0xFFA855F7), Color(0xFFD8B4FE)),
            checkTint = Color(0xFFD8B4FE)
        )
        else -> StreakTierStyle(
            tag = "API AURA 999999++",
            caption = "Gokil, 1 tahun penuh! Aura mentok (${maxOf(d, bestStreak)} hari).",
            accentColor = Color(0xFFE4E4E7),
            cardBgColors = listOf(Color(0x26FFFFFF), Color(0x12FFFFFF)),
            borderColor = Color(0x44FFFFFF),
            pillBarColors = listOf(Color(0xFF27272A), Color(0xFF71717A), Color(0xFFF4F4F6)),
            checkTint = Color(0xFFF4F4F6)
        )
    }
}


private fun createDuolingoStreakCardBitmap(
    days: Int,
    tier: StreakTierStyle,
    dayLabels: List<String>,
    activeDays: List<Boolean>,
    username: String,
    level: Int,
    xp: Int
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgTop = tier.cardBgColors.firstOrNull()?.toArgb() ?: 0xFF141418.toInt()
    val bgBottom = 0xFF09090B.toInt()
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            bgTop, bgBottom, Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val cardRect = RectF(56f, 64f, width - 56f, height - 64f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC121218.toInt()
    }
    canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = tier.borderColor.toArgb()
    }
    canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE4E4E7.toInt()
        textSize = 34f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    canvas.drawText("Σ-MUSIC • STREAK", width / 2f, 155f, brandPaint)

    // Ilustrasi api bergaya Duolingo di tengah atas
    val cx = width / 2f
    val flameTop = 215f
    val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cx, flameTop, cx, flameTop + 250f,
            tier.pillBarColors.lastOrNull()?.toArgb() ?: tier.accentColor.toArgb(),
            tier.accentColor.toArgb(),
            Shader.TileMode.CLAMP
        )
    }
    val flamePath = Path().apply {
        moveTo(cx + 24f, flameTop)
        cubicTo(cx + 32f, flameTop + 55f, cx - 18f, flameTop + 82f, cx - 44f, flameTop + 115f)
        cubicTo(cx - 56f, flameTop + 92f, cx - 58f, flameTop + 62f, cx - 48f, flameTop + 42f)
        cubicTo(cx - 115f, flameTop + 76f, cx - 150f, flameTop + 136f, cx - 146f, flameTop + 206f)
        cubicTo(cx - 142f, flameTop + 288f, cx - 84f, flameTop + 340f, cx + 6f, flameTop + 340f)
        cubicTo(cx + 96f, flameTop + 340f, cx + 150f, flameTop + 282f, cx + 150f, flameTop + 198f)
        cubicTo(cx + 150f, flameTop + 114f, cx + 92f, flameTop + 52f, cx + 24f, flameTop)
        close()
    }
    canvas.drawPath(flamePath, flamePaint)

    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFBEB.toInt()
    }
    val corePath = Path().apply {
        moveTo(cx - 4f, flameTop + 168f)
        cubicTo(cx - 46f, flameTop + 202f, cx - 58f, flameTop + 242f, cx - 48f, flameTop + 278f)
        cubicTo(cx - 38f, flameTop + 308f, cx - 10f, flameTop + 320f, cx + 20f, flameTop + 320f)
        cubicTo(cx + 54f, flameTop + 320f, cx + 76f, flameTop + 294f, cx + 76f, flameTop + 260f)
        cubicTo(cx + 76f, flameTop + 224f, cx + 52f, flameTop + 194f, cx + 24f, flameTop + 170f)
        cubicTo(cx + 14f, flameTop + 188f, cx + 6f, flameTop + 198f, cx - 4f, flameTop + 202f)
        close()
    }
    canvas.drawPath(corePath, corePaint)

    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tier.accentColor.toArgb()
        textSize = 152f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    canvas.drawText(days.coerceAtLeast(0).toString(), width / 2f, 710f, numPaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tier.accentColor.toArgb()
        textSize = 56f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    canvas.drawText("hari streak", width / 2f, 775f, labelPaint)

    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF4F4F5.toInt()
        textSize = 26f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    canvas.drawText(tier.tag, width / 2f, 835f, tagPaint)

    // Pill Bar 7 Hari
    val pillRect = RectF(120f, 880f, width - 120f, 1045f)
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        val cFirst = tier.pillBarColors.firstOrNull()?.toArgb() ?: tier.accentColor.toArgb()
        val cLast = tier.pillBarColors.lastOrNull()?.toArgb() ?: tier.accentColor.toArgb()
        shader = LinearGradient(
            pillRect.left, pillRect.top, pillRect.right, pillRect.top,
            cFirst, cLast, Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(pillRect, 42f, 42f, pillPaint)

    val dayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 26f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val slotWidth = (pillRect.width() - 40f) / 7f
    for (i in 0 until 7) {
        val slotCenterX = pillRect.left + 20f + slotWidth * (i + 0.5f)
        val dayName = dayLabels.getOrElse(i) { "-" }
        dayTextPaint.color = if (i == 6) 0xFFFFFFFF.toInt() else 0xCC09090B.toInt()
        canvas.drawText(dayName, slotCenterX, 922f, dayTextPaint)

        val isLit = activeDays.getOrElse(i) { false }
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLit) 0xFF0F172A.toInt() else 0x44FFFFFF
        }
        canvas.drawCircle(slotCenterX, 985f, 30f, circlePaint)

        if (isLit) {
            val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = tier.checkTint.toArgb()
            }
            val checkPath = Path().apply {
                moveTo(slotCenterX - 12f, 985f)
                lineTo(slotCenterX - 3f, 995f)
                lineTo(slotCenterX + 13f, 975f)
            }
            canvas.drawPath(checkPath, checkPaint)
        }
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD4D4D8.toInt()
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("$username • Lv.$level ($xp XP)", width / 2f, 1135f, footerPaint)

    val subFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF94A3B8.toInt()
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("Sigma Streak • Σ-Music", width / 2f, 1185f, subFooterPaint)

    return bitmap
}

private fun shareStreakWithImage(
    context: Context,
    days: Int,
    tier: StreakTierStyle,
    dayLabels: List<String>,
    activeDays: List<Boolean>,
    username: String,
    level: Int,
    xp: Int,
    shareText: String
) {
    val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
    val outFile = File(dir, "sigma_streak_${System.currentTimeMillis()}.png")
    val bitmap = createDuolingoStreakCardBitmap(days, tier, dayLabels, activeDays, username, level, xp)
    FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        fos.flush()
    }
    bitmap.recycle()

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Σ-Music Streak")
        putExtra(Intent.EXTRA_TEXT, shareText)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, "Bagikan Kartu Streak ke WA / IG / FB / lainnya").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(chooser) }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeScreen(
    viewModel: MainMusicViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val playerError by viewModel.playerError.collectAsState()
    val activeTrack = uiState.currentTrack

    var isFullPlayerOpen by remember { mutableStateOf(false) }
    var showWrappedStory by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    val searchPrefs = remember(context) { context.getSharedPreferences("sigma_search_hist", Context.MODE_PRIVATE) }
    var recentSearches by remember {
        mutableStateOf(
            searchPrefs.getString("queries", "")
                ?.split("||")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        )
    }
    val saveRecentSearch: (String) -> Unit = { q ->
        val clean = q.trim()
        if (clean.isNotBlank()) {
            val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            recentSearches = updated
            searchPrefs.edit().putString("queries", updated.joinToString("||")).apply()
        }
    }
    var showSettingsDialog by remember { mutableStateOf(false) }
    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.uploadProfileMedia(uri, "avatar")
    }
    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.uploadProfileMedia(uri, "banner")
    }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showImportPlaylistDialog by remember { mutableStateOf(false) }
    var trackToAddPlaylist by remember { mutableStateOf<TrackDto?>(null) }

    var draftUrl by remember(uiState.serverUrl) { mutableStateOf(uiState.serverUrl) }
    var livePositionMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeTrack?.id, isPlaying) {
        while (true) {
            livePositionMs = runCatching { viewModel.playerManager.currentPositionMs() }.getOrDefault(0L)
            delay(400L)
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    val activeLyricIndex = remember(livePositionMs, uiState.lyricLines) {
        uiState.lyricLines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= livePositionMs }
    }
    val currentLyricLine = uiState.lyricLines.getOrNull(activeLyricIndex)
        ?: uiState.lyricLines.firstOrNull()

    val todayLabel = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(Date())
    }

    val last7DayLabels = remember {
        val names = mapOf(
            Calendar.SUNDAY to "Min",
            Calendar.MONDAY to "Sen",
            Calendar.TUESDAY to "Sel",
            Calendar.WEDNESDAY to "Rab",
            Calendar.THURSDAY to "Kam",
            Calendar.FRIDAY to "Jum",
            Calendar.SATURDAY to "Sab"
        )
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            names[cal.get(Calendar.DAY_OF_WEEK)] ?: "-"
        }
    }

    val hazeState = remember { HazeState() }
    val bottomGlassStyle = remember {
        HazeStyle(
            backgroundColor = Color(0xFF14141C),
            tint = HazeTint(Color(0x9E14141C)),
            blurRadius = 28.dp,
            noiseFactor = 0.04f
        )
    }
    val ambientSaturationFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.45f) }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SigmaBg)
    ) {
        // Ambient blurred album-art backdrop ala Apple Music
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState, zIndex = 0f)
        ) {
            val ambientCover = remember(activeTrack?.coverUrl) {
                com.sigmamusic.app.data.remote.NetworkModule.upgradeCoverUrl(activeTrack?.coverUrl)
            }
            if (!ambientCover.isNullOrBlank()) {
                AsyncImage(
                    model = coil.request.ImageRequest.Builder(context)
                        .data(ambientCover)
                        .size(128)
                        .crossfade(500)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ambientSaturationFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.2f
                            scaleY = 1.2f
                        }
                        .alpha(0.85f)
                        .blur(52.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x1A0A0A10),
                                    Color(0x330A0A10),
                                    Color(0x5209090D)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1F1F30),
                                    Color(0xFF11111A),
                                    Color(0xFF0A0A10)
                                )
                            )
                        )
                )
            }
        }

        val homeListState = rememberLazyListState()
        LaunchedEffect(uiState.activeTab) {
            homeListState.animateScrollToItem(0)
        }
        var showSearchBar by remember { mutableStateOf(false) }
        val isScrolled by remember {
            derivedStateOf {
                homeListState.firstVisibleItemIndex > 0 ||
                    homeListState.firstVisibleItemScrollOffset > 36
            }
        }
        val headerBgAlpha by animateFloatAsState(
            targetValue = if (isScrolled) 0.78f else 0.0f,
            animationSpec = tween(220),
            label = "home_header_bg"
        )
        val collapseProgress by animateFloatAsState(
            targetValue = if (isScrolled) 1f else 0f,
            animationSpec = spring(
                dampingRatio = 0.92f,
                stiffness = 320f
            ),
            label = "bottom_bar_collapse"
        )
        val headerDividerAlpha by animateFloatAsState(
            targetValue = if (isScrolled) 0.16f else 0f,
            animationSpec = tween(220),
            label = "home_header_divider"
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()

                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(
                        visible = uiState.activeTab != "search" && (showSearchBar || uiState.searchQuery.isNotBlank()),
                        enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(spring(stiffness = Spring.StiffnessMedium)),
                        exit = shrinkVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)) + fadeOut(tween(130))
                    ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (uiState.searchQuery.isNotBlank()) {
                                saveRecentSearch(uiState.searchQuery)
                                viewModel.submitSearch(uiState.searchQuery)
                                viewModel.selectTab("search")
                                focusManager.clearFocus()
                            }
                        }),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        placeholder = {
                            Text(
                                "Cari lagu, artis, atau anime...",
                                color = SigmaTextSecondary,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Search, contentDescription = null, tint = SigmaTextSecondary)
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Hapus", tint = SigmaTextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0x4D1C1C24),
                            unfocusedContainerColor = Color(0x361C1C24),
                            focusedBorderColor = Color(0x52FFFFFF),
                            unfocusedBorderColor = Color(0x30FFFFFF),
                            cursorColor = Color.White
                        )
                    )
                    }


                }
            },
            bottomBar = {
                val p = collapseProgress.coerceIn(0f, 1f)
                val sidePadding = 12.dp
                // Ukuran disesuaikan agar MiniPlayer turun presisi di antara tombol Home (kiri) & Search (kanan)
                val miniOffsetY = lerp((-62).dp, 0.dp, p)
                val miniStartPad = lerp(0.dp, 62.dp, p).coerceAtLeast(0.dp)
                val miniEndPad = lerp(0.dp, 62.dp, p).coerceAtLeast(0.dp)
                val navAlpha = (1f - p * 1.75f).coerceIn(0f, 1f)
                val homeCircleAlpha = ((p - 0.2f) / 0.8f).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = sidePadding, vertical = 8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // MiniPlayer yang turun & menyempit menyelip di antara Home & Search saat scroll turun
                    val miniTrack = activeTrack ?: uiState.historyTracks.firstOrNull()
                    if (miniTrack != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = miniStartPad, end = miniEndPad)
                                .graphicsLayer {
                                    translationY = miniOffsetY.toPx()
                                }
                                .zIndex(1f)
                        ) {
                            MiniPlayerBar(
                                track = miniTrack,
                                isPlaying = if (activeTrack != null) isPlaying else false,
                                isBuffering = if (activeTrack != null) isBuffering else false,
                                onTogglePlayPause = {
                                    if (activeTrack != null) {
                                        viewModel.togglePlayPause()
                                    } else {
                                        viewModel.selectAndPlay(miniTrack, uiState.historyTracks)
                                    }
                                },
                                onNext = {
                                    if (activeTrack != null) {
                                        viewModel.playNext()
                                    } else {
                                        val nextTrack = uiState.historyTracks.getOrNull(1) ?: miniTrack
                                        viewModel.selectAndPlay(nextTrack, uiState.historyTracks)
                                    }
                                },
                                onClick = {
                                    if (activeTrack != null) {
                                        isFullPlayerOpen = true
                                    } else {
                                        viewModel.selectAndPlay(miniTrack, uiState.historyTracks)
                                        isFullPlayerOpen = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                hazeState = hazeState
                            )
                        }
                    }

                    // Baris navigasi bawah (Beranda / Playlist / Disukai + Akun + Search)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(2f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Kapsul 3 tab (expanded) -> memudar saat scroll turun
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (navAlpha > 0.01f) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            alpha = navAlpha
                                            translationY = (p * 12f)
                                        }
                                        .clip(CircleShape)
                                        .hazeEffect(state = hazeState, style = bottomGlassStyle)
                                        .border(0.85.dp, Color(0x47FFFFFF), CircleShape)
                                        .height(54.dp)
                                        .padding(horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        Triple("home", "Beranda", Icons.Rounded.Home),
                                        Triple("playlists", "Playlist", Icons.Rounded.QueueMusic),
                                        Triple("likes", "Suka", Icons.Rounded.Favorite),
                                        Triple("you", "Kamu", Icons.Rounded.Person)
                                    ).forEach { (tabId, label, icon) ->
                                        val selected = uiState.activeTab == tabId && uiState.searchQuery.isBlank()
                                        val tabInteraction = remember { MutableInteractionSource() }
                                        val tabPressed by tabInteraction.collectIsPressedAsState()
                                        val tabScale by animateFloatAsState(
                                            targetValue = if (tabPressed) 0.90f else 1f,
                                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                                            label = "tab_scale_$tabId"
                                        )
                                        val tabBg by animateColorAsState(
                                            targetValue = if (selected) Color(0x2EFFFFFF) else Color.Transparent,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "tab_bg_$tabId"
                                        )
                                        Row(
                                            modifier = Modifier
                                                .graphicsLayer { scaleX = tabScale; scaleY = tabScale }
                                                .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium))
                                                .clip(CircleShape)
                                                .background(tabBg)
                                                .clickable(interactionSource = tabInteraction, indication = null) {
                                                    if (uiState.searchQuery.isNotBlank()) {
                                                        viewModel.onSearchQueryChange("")
                                                    }
                                                    viewModel.selectTab(tabId)
                                                }
                                                .padding(horizontal = 11.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (selected) Color.White else Color(0x99FFFFFF),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            if (selected) {
                                                Text(
                                                    text = label,
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Tombol Home bulat tunggal (collapsed) di kiri sejajar MiniPlayer
                            if (homeCircleAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .graphicsLayer {
                                            alpha = homeCircleAlpha
                                            val s = 0.8f + 0.2f * homeCircleAlpha
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .clip(CircleShape)
                                        .hazeEffect(state = hazeState, style = bottomGlassStyle)
                                        .border(0.85.dp, Color(0x47FFFFFF), CircleShape)
                                        .clickable {
                                            if (uiState.searchQuery.isNotBlank()) {
                                                viewModel.onSearchQueryChange("")
                                            }
                                            viewModel.selectTab("home")
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = "Beranda",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        // Tombol Search bulat yang selalu stay di kanan bawah (ala video)
                        val searchActive = uiState.activeTab == "search"
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .then(
                                    if (searchActive) {
                                        Modifier.background(Color.White)
                                    } else {
                                        Modifier.hazeEffect(state = hazeState, style = bottomGlassStyle)
                                    }
                                )
                                .border(0.85.dp, Color(0x47FFFFFF), CircleShape)
                                .clickable {
                                    if (searchActive) {
                                        showSearchBar = false
                                        if (uiState.searchQuery.isNotBlank()) {
                                            viewModel.onSearchQueryChange("")
                                        }
                                        viewModel.selectTab("home")
                                    } else {
                                        showSearchBar = false
                                        viewModel.selectTab("search")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Cari",
                                tint = if (searchActive) Color.Black else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            var isUserRefreshing by remember { mutableStateOf(false) }
            LaunchedEffect(isUserRefreshing, uiState.isLoading) {
                if (isUserRefreshing) {
                    delay(1200)
                    isUserRefreshing = false
                }
            }
            val pullRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = isUserRefreshing,
                onRefresh = {
                    isUserRefreshing = true
                    viewModel.loadMood(uiState.selectedMood)
                },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullRefreshState,
                        isRefreshing = isUserRefreshing,
                        containerColor = Color(0xE614141C),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState, zIndex = 1f)
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
            LazyColumn(
                state = homeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = innerPadding.calculateBottomPadding() + 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (playerError != null) {
                    item(key = "player_error") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x29F43F5E))
                                .border(1.dp, Color(0x66F43F5E), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = playerError ?: "",
                                color = Color(0xFFFECDD3),
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )

                        }
                    }
                }

                if (false) {
                } else {
                    when (uiState.activeTab) {
                        "search" -> {
                            item(key = "sp_search_header") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "Cari",
                                        color = Color.White,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.8).sp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = uiState.searchQuery,
                                            onValueChange = viewModel::onSearchQueryChange,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(onSearch = {
                                                if (uiState.searchQuery.isNotBlank()) {
                                                    saveRecentSearch(uiState.searchQuery)
                                                    viewModel.submitSearch(uiState.searchQuery)
                                                    focusManager.clearFocus()
                                                }
                                            }),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp),
                                            placeholder = {
                                                Text(
                                                    "Lagu, artis, atau lirik...",
                                                    color = SigmaTextSecondary,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = SigmaTextSecondary
                                                )
                                            },
                                            trailingIcon = {
                                                if (uiState.searchQuery.isNotEmpty()) {
                                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Hapus",
                                                            tint = SigmaTextSecondary
                                                        )
                                                    }
                                                }
                                            },
                                            singleLine = true,
                                            shape = CircleShape,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedContainerColor = Color(0xFF1D1D24),
                                                unfocusedContainerColor = Color(0xFF18181F),
                                                focusedBorderColor = Color(0x52FFFFFF),
                                                unfocusedBorderColor = Color(0x24FFFFFF),
                                                cursorColor = Color.White
                                            )
                                        )
                                        if (uiState.searchQuery.isNotBlank()) {
                                            Text(
                                                text = "Batal",
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier
                                                    .clickable { viewModel.onSearchQueryChange("") }
                                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (uiState.isLoading && uiState.searchQuery.isNotBlank()) {
                                item(key = "sp_search_loading") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = Color.White)
                                    }
                                }
                            } else if (uiState.searchResults.isNotEmpty() && uiState.searchQuery.isNotBlank()) {
                                val topTrack = uiState.searchResults.first()
                                val qNorm = uiState.searchQuery.trim().lowercase()
                                val artistCandidates = uiState.searchResults.flatMap { track ->
                                    track.artist
                                        .split(Regex("[,&]|\\b(?:feat|ft|featuring)\\.?\\b", RegexOption.IGNORE_CASE))
                                        .map { it.trim() }
                                        .filter { it.isNotBlank() }
                                        .map { name -> name to track }
                                }
                                val freqMap = artistCandidates.groupingBy { it.first.lowercase() }.eachCount()
                                val matchedArtists = artistCandidates
                                    .distinctBy { it.first.lowercase() }
                                    .sortedByDescending { (name, _) ->
                                        val n = name.lowercase()
                                        val freq = freqMap[n] ?: 1
                                        val exact = if (n == qNorm) 100 else 0
                                        val contains = if (n.contains(qNorm) || qNorm.contains(n)) 40 else 0
                                        exact + contains + (freq * 18)
                                    }
                                    .take(3)

                                item(key = "sp_search_top_match") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Paling cocok", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(SigmaGlassCard)
                                                .border(0.85.dp, SigmaBorder, RoundedCornerShape(20.dp))
                                                .clickable { viewModel.selectAndPlay(topTrack, uiState.searchResults) }
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            TrackArtwork(coverUrl = topTrack.coverUrl, modifier = Modifier.size(60.dp), cornerRadius = 12, decodeSizePx = 320)
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(topTrack.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("Lagu • ${topTrack.artist}", color = SigmaTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar", tint = Color.White, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                }

                                if (matchedArtists.isNotEmpty()) {
                                    item(key = "sp_search_artists_header") {
                                        Text("Artis", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                    itemsIndexed(matchedArtists, key = { idx, pair -> "sp_art_${idx}_${pair.first}" }) { _, (artistName, track) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(Color(0x14FFFFFF))
                                                .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp))
                                                .clickable { viewModel.openArtist(artistName) }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0x24FFFFFF)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val thumb = remember(track.coverUrl) {
                                                    com.sigmamusic.app.data.remote.NetworkModule.upgradeCoverUrl(track.coverUrl)
                                                }
                                                if (!thumb.isNullOrBlank()) {
                                                    AsyncImage(model = thumb, contentDescription = artistName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(artistName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("Artis", color = SigmaTextSecondary, fontSize = 12.sp)
                                            }
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xB8FFFFFF), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                item(key = "sp_search_songs_header") {
                                    Text("Lagu", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                                itemsIndexed(uiState.searchResults, key = { idx, t -> "sp_song_${idx}_${t.id}" }) { _, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = track.id == activeTrack?.id,
                                        isLiked = uiState.likedTracks.any { it.id == track.id },
                                        onToggleLike = { viewModel.toggleLike(track) },
                                        onAddToPlaylist = { trackToAddPlaylist = track },
                                        onArtistClick = viewModel::openArtist,
                                        onClick = { viewModel.selectAndPlay(track, uiState.searchResults) }
                                    )
                                }
                            } else {
                            item(key = "sp_search_browse") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Jelajahi",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    data class BrowseCardData(
                                        val title: String,
                                        val subtitle: String,
                                        val colors: List<Color>,
                                        val icon: ImageVector,
                                        val onClick: () -> Unit
                                    )
                                    val browseCards = listOf(
                                        BrowseCardData(
                                            title = "Suasana dan\ngaya musik",
                                            subtitle = "Mood & genre",
                                            colors = listOf(Color(0xFF0F766E), Color(0xFF042F2E)),
                                            icon = Icons.Rounded.QueueMusic,
                                            onClick = {
                                                viewModel.loadMood("relax")
                                                viewModel.selectTab("home")
                                            }
                                        ),
                                        BrowseCardData(
                                            title = "Tangga lagu",
                                            subtitle = "Top hits",
                                            colors = listOf(Color(0xFFDC2626), Color(0xFF450A0A)),
                                            icon = Icons.Rounded.Leaderboard,
                                            onClick = {
                                                viewModel.loadMood("all")
                                                viewModel.selectTab("home")
                                            }
                                        ),
                                        BrowseCardData(
                                            title = "Rilis baru",
                                            subtitle = "Terbaru",
                                            colors = listOf(Color(0xFF7C3AED), Color(0xFF2E1065)),
                                            icon = Icons.Rounded.LocalFireDepartment,
                                            onClick = {
                                                viewModel.loadMood("pop")
                                                viewModel.selectTab("home")
                                            }
                                        ),
                                        BrowseCardData(
                                            title = "Yang sudah\nkamu dengar",
                                            subtitle = "Riwayatmu",
                                            colors = listOf(Color(0xFF2563EB), Color(0xFF172554)),
                                            icon = Icons.Rounded.History,
                                            onClick = {
                                                viewModel.selectTab("history")
                                            }
                                        )
                                    )
                                    browseCards.chunked(2).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEach { card ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(108.dp)
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .background(
                                                            Brush.linearGradient(colors = card.colors)
                                                        )
                                                        .border(0.85.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp))
                                                        .clickable { card.onClick() }
                                                        .padding(14.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = card.icon,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .align(Alignment.BottomEnd)
                                                            .graphicsLayer {
                                                                rotationZ = 18f
                                                                translationX = 16f
                                                                translationY = 18f
                                                                alpha = 0.28f
                                                            }
                                                    )
                                                    Column(
                                                        modifier = Modifier.align(Alignment.TopStart),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = card.title,
                                                            color = Color.White,
                                                            fontSize = 15.sp,
                                                            lineHeight = 19.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = card.subtitle,
                                                            color = Color(0xB3FFFFFF),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (recentSearches.isNotEmpty()) {
                                item(key = "sp_search_recent_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Pencarian kamu",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Hapus semua",
                                            color = SigmaTextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clickable {
                                                    recentSearches = emptyList()
                                                    searchPrefs.edit().remove("queries").apply()
                                                }
                                                .padding(vertical = 4.dp)
                                        )
                                    }
                                }
                                items(recentSearches, key = { "rec_$it" }) { query ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                saveRecentSearch(query)
                                                viewModel.submitSearch(query)
                                                focusManager.clearFocus()
                                            }
                                            .padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = query,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = Color(0x66FFFFFF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                            }

                        "you" -> {
                            item(key = "you_header") {
                                val streakCount = maxOf(uiState.wrappedSummary.streakDays, uiState.user.streak)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kamu",
                                        color = Color.White,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.8).sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x1FFFFFFF))
                                            .border(0.85.dp, Color(0x38FFFFFF), CircleShape)
                                            .clickable { showSettingsDialog = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = "Pengaturan",
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                            item(key = "you_profile_card") {
                                val streakCount = maxOf(uiState.wrappedSummary.streakDays, uiState.user.streak)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(SigmaGlassCard)
                                        .border(0.85.dp, SigmaBorder, RoundedCornerShape(22.dp))
                                        .clickable { showAuthDialog = true }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x28FFFFFF))
                                            .border(1.2.dp, Color(0x55FFFFFF), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.user.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = uiState.user.avatarUrl,
                                                contentDescription = "Profil",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = uiState.user.username.ifBlank { "Sigma" },
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Lv.${uiState.user.level} • ${uiState.user.xp} XP • 🔥 ${streakCount} hari",
                                            color = SigmaTextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xB8FFFFFF))
                                }
                            }
                            item(key = "you_daily_weekly") {
                                val weeklyMins = uiState.wrappedSummary.totalMinutes
                                val dailyAvgMins = if (weeklyMins > 0) (weeklyMins / 7).coerceAtLeast(1) else 0
                                val streakCount = maxOf(uiState.wrappedSummary.streakDays, uiState.user.streak)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(SigmaGlassCard)
                                        .border(0.85.dp, SigmaBorder, RoundedCornerShape(22.dp))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Pekan ini", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x14FFFFFF)).padding(12.dp)
                                        ) {
                                            Text("Harian (rata-rata)", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("$dailyAvgMins mnt", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x14FFFFFF)).padding(12.dp)
                                        ) {
                                            Text("Total Pekan ini", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("$weeklyMins mnt", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x14FFFFFF)).padding(12.dp)
                                        ) {
                                            Text("Diputar", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("${uiState.wrappedSummary.totalPlays}x", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x14FFFFFF)).padding(12.dp)
                                        ) {
                                            Text("Artis", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("${uiState.wrappedSummary.uniqueArtists}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x14FFFFFF)).padding(12.dp)
                                        ) {
                                            Text("Streak", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("${streakCount}d", color = Color(0xFFFB923C), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            item(key = "you_shortcuts") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        Triple(Icons.Rounded.Settings, "Pengaturan") { showSettingsDialog = true },
                                        Triple(Icons.Rounded.Leaderboard, "Wrapped & Leaderboard") { viewModel.selectTab("wrapped") },
                                        Triple(Icons.Rounded.History, "Riwayat Pemutaran") { viewModel.selectTab("history") },
                                        Triple(Icons.Rounded.Mic, "Lirik") { viewModel.selectTab("lyrics") }
                                    ).forEach { (icon, title, onClick) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0x14FFFFFF))
                                                .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                                                .clickable { onClick() }
                                                .padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SigmaTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        "lyrics" -> {
                            item(key = "lyrics_tab") {
                                val lyricsContext = androidx.compose.ui.platform.LocalContext.current
                                val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

                                fun isSameLyric(a: String?, b: String?): Boolean {
                                    if (a.isNullOrBlank() || b.isNullOrBlank()) return true
                                    val norm = { s: String ->
                                        s.lowercase()
                                            .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
                                            .replace(Regex("\\s+"), " ")
                                            .trim()
                                    }
                                    return norm(a) == norm(b)
                                }

                                fun buildFullLyricsText(): String {
                                    val title = activeTrack?.title ?: "Lirik"
                                    val artist = activeTrack?.artist ?: ""
                                    val header = if (artist.isNotBlank()) "$title — $artist" else title
                                    val body = uiState.lyricLines.joinToString("\n\n") { line ->
                                        buildList {
                                            add(line.text)
                                            if (!line.romanized.isNullOrBlank() && !isSameLyric(line.romanized, line.text)) {
                                                add(line.romanized)
                                            }
                                            if (uiState.showTranslatedLyrics &&
                                                !line.translated.isNullOrBlank() &&
                                                !isSameLyric(line.translated, line.text) &&
                                                !isSameLyric(line.translated, line.romanized)
                                            ) {
                                                add(line.translated)
                                            }
                                        }.joinToString("\n")
                                    }
                                    return "$header\n\n$body"
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(SigmaGlassCard)
                                        .border(1.dp, SigmaBorder, RoundedCornerShape(24.dp))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeTrack?.title ?: "Lirik",
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = activeTrack?.artist ?: "Putar lagu terlebih dahulu",
                                                color = SigmaTextSecondary,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (activeTrack != null && uiState.lyricLines.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0x14FFFFFF))
                                                        .border(1.dp, SigmaBorder, CircleShape)
                                                        .clickable {
                                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(buildFullLyricsText()))
                                                            android.widget.Toast.makeText(
                                                                lyricsContext,
                                                                "Lirik lengkap disalin!",
                                                                android.widget.Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ContentCopy,
                                                        contentDescription = "Salin Lirik",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0x14FFFFFF))
                                                        .border(1.dp, SigmaBorder, CircleShape)
                                                        .clickable {
                                                            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(android.content.Intent.EXTRA_SUBJECT, activeTrack.title)
                                                                putExtra(android.content.Intent.EXTRA_TEXT, buildFullLyricsText())
                                                            }
                                                            lyricsContext.startActivity(
                                                                android.content.Intent.createChooser(shareIntent, "Bagikan Lirik")
                                                            )
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Share,
                                                        contentDescription = "Bagikan Lirik",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (uiState.showTranslatedLyrics) Color.White else Color(0x14FFFFFF))
                                                    .border(1.dp, SigmaBorder, CircleShape)
                                                    .clickable { viewModel.toggleTranslateLyrics() }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Translate,
                                                    contentDescription = null,
                                                    tint = if (uiState.showTranslatedLyrics) Color.Black else Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (uiState.isTranslatingLyrics) "..." else "ID",
                                                    color = if (uiState.showTranslatedLyrics) Color.Black else Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    if (activeTrack == null) {
                                        Text(
                                            text = "Belum ada lagu yang diputar. Pilih lagu dari Beranda atau Pencarian.",
                                            color = SigmaTextSecondary,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(vertical = 24.dp)
                                        )
                                    } else if (uiState.isLoadingLyrics) {
                                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = Color.White)
                                        }
                                    } else {
                                        uiState.lyricLines.forEachIndexed { idx, line ->
                                            val isCurrentLine = idx == activeLyricIndex
                                            val showRomaji = !line.romanized.isNullOrBlank() && !isSameLyric(line.romanized, line.text)
                                            val showTrans = uiState.showTranslatedLyrics &&
                                                !line.translated.isNullOrBlank() &&
                                                !isSameLyric(line.translated, line.text) &&
                                                !isSameLyric(line.translated, line.romanized)
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (isCurrentLine) Color(0x1CFFFFFF) else Color.Transparent)
                                                    .clickable(enabled = line.timeMs != null) {
                                                        line.timeMs?.let { viewModel.seekTo(it) }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = line.text,
                                                    color = if (isCurrentLine) Color.White else Color(0x8CFFFFFF),
                                                    fontSize = if (isCurrentLine) 18.sp else 15.sp,
                                                    fontWeight = if (isCurrentLine) FontWeight.Bold else FontWeight.Medium
                                                )
                                                if (showRomaji) {
                                                    Text(text = line.romanized!!, color = Color(0xFF7DD3FC), fontSize = 12.sp)
                                                }
                                                if (showTrans) {
                                                    Text(text = line.translated!!, color = SigmaTextSecondary, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "likes" -> {
                            item(key = "likes_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Lagu Disukai (${uiState.likedTracks.size})",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (uiState.likedTracks.isNotEmpty()) {
                                        TextButton(onClick = { viewModel.selectAndPlay(uiState.likedTracks.first(), uiState.likedTracks) }) {
                                            Text("Putar Semua", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            if (uiState.likedTracks.isEmpty()) {
                                item(key = "likes_empty") {
                                    Text("Belum ada lagu yang disukai.", color = SigmaTextSecondary, fontSize = 13.sp)
                                }
                            } else {
                                itemsIndexed(uiState.likedTracks, key = { idx, t -> "like_${idx}_${t.id}" }) { _, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = track.id == activeTrack?.id,
                                        isLiked = true,
                                        onToggleLike = { viewModel.toggleLike(track) },
                                        onAddToPlaylist = { trackToAddPlaylist = track },
                                        onArtistClick = viewModel::openArtist,
                                        onClick = { viewModel.selectAndPlay(track, uiState.likedTracks) }
                                    )
                                }
                            }
                        }

                        "playlists" -> {
                            val opened = uiState.openedPlaylist
                            if (opened != null) {
                                item(key = "pl_detail_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = viewModel::closeOpenedPlaylist) {
                                                Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                                            }
                                            Text(
                                                text = opened.title,
                                                color = Color.White,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (uiState.openedPlaylistTracks.isNotEmpty()) {
                                            TextButton(onClick = {
                                                viewModel.selectAndPlay(uiState.openedPlaylistTracks.first(), uiState.openedPlaylistTracks)
                                            }) {
                                                Text("Putar", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                itemsIndexed(uiState.openedPlaylistTracks, key = { idx, t -> "plt_${idx}_${t.id}" }) { _, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = track.id == activeTrack?.id,
                                        isLiked = uiState.likedTracks.any { it.id == track.id },
                                        onToggleLike = { viewModel.toggleLike(track) },
                                        onAddToPlaylist = { trackToAddPlaylist = track },
                                        onArtistClick = viewModel::openArtist,
                                        onClick = { viewModel.selectAndPlay(track, uiState.openedPlaylistTracks) },
                                        onRemoveFromPlaylist = { viewModel.removeTrackFromPlaylist(opened.id, track) }
                                    )
                                }
                            } else {
                                item(key = "pl_actions") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { showCreatePlaylistDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Buat Playlist", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = { showImportPlaylistDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x1FFFFFFF), contentColor = Color.White),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Import URL", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    }
                                }
                                if (uiState.playlists.isEmpty()) {
                                    item(key = "pl_empty") {
                                        Text("Belum ada playlist. Buat baru atau impor link YouTube/Spotify.", color = SigmaTextSecondary, fontSize = 13.sp)
                                    }
                                } else {
                                    itemsIndexed(uiState.playlists, key = { idx, pl -> "pl_${idx}_${pl.id}" }) { _, pl ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(SigmaGlassCard)
                                                .border(1.dp, SigmaBorder, RoundedCornerShape(18.dp))
                                                .clickable { viewModel.openPlaylist(pl) }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PlaylistCollageArtwork(coverUrls = pl.coverUrls, fallbackCoverUrl = pl.coverUrl, modifier = Modifier.size(54.dp), cornerRadius = 12)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                Text("${pl.trackCount} lagu", color = SigmaTextSecondary, fontSize = 12.sp)
                                            }
                                            IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = SigmaTextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "history" -> {
                            item(key = "hist_header") {
                                Text("Riwayat Pemutaran", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            if (uiState.historyTracks.isEmpty()) {
                                item(key = "hist_empty") {
                                    Text("Belum ada riwayat pemutaran.", color = SigmaTextSecondary, fontSize = 13.sp)
                                }
                            } else {
                                itemsIndexed(uiState.historyTracks, key = { idx, t -> "hist_${idx}_${t.id}" }) { _, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = track.id == activeTrack?.id,
                                        isLiked = uiState.likedTracks.any { it.id == track.id },
                                        onToggleLike = { viewModel.toggleLike(track) },
                                        onAddToPlaylist = { trackToAddPlaylist = track },
                                        onArtistClick = viewModel::openArtist,
                                        onClick = { viewModel.selectAndPlay(track, uiState.historyTracks) }
                                    )
                                }
                            }
                        }

                        "wrapped" -> {
                            // KARTU Σ-STREAK (Tier Warna Dinamis Sesuai HTML)
                            item(key = "streak_card") {
                                val streakCount = maxOf(uiState.wrappedSummary.streakDays, uiState.user.streak)
                                val tier = resolveStreakTier(streakCount, uiState.wrappedSummary.bestStreak)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Brush.linearGradient(tier.cardBgColors))
                                        .border(1.dp, tier.borderColor, RoundedCornerShape(24.dp))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(tier.accentColor.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                                    contentDescription = "Streak",
                                                    tint = tier.accentColor,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "$streakCount hari streak",
                                                    color = tier.accentColor,
                                                    fontSize = 22.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 4.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0x1FFFFFFF))
                                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = tier.tag,
                                                        color = Color(0xFFE4E4E7),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.8.sp
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 7-Day Streak Pill Bar dengan gradien sesuai tier hari
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Brush.horizontalGradient(tier.pillBarColors))
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceAround
                                        ) {
                                            last7DayLabels.forEachIndexed { idx, dayName ->
                                                val isToday = idx == 6
                                                Text(
                                                    text = dayName,
                                                    color = if (isToday) Color.White else Color(0xCC09090B),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceAround
                                        ) {
                                            last7DayLabels.forEachIndexed { idx, _ ->
                                                val activeDay = uiState.wrappedSummary.last7Days.getOrElse(idx) { false }
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (activeDay) Color(0xFF0F172A) else Color(0x33FFFFFF)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (activeDay) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = tier.checkTint,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${tier.caption} ${if (streakCount >= 7) "Perfect Streak" else "Sigma Streak"}.",
                                            color = Color(0xFFD4D4D8),
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(tier.accentColor)
                                                .clickable {
                                                    val shareText = buildString {
                                                        append("🔥 $streakCount hari streak di Σ-Music (${tier.tag})\n")
                                                        append("Minggu ini udah ${uiState.wrappedSummary.totalPlays}x muter lagu (${uiState.wrappedSummary.totalMinutes} mnt) 🎧\n")
                                                        append("${tier.caption}")
                                                    }
                                                    shareStreakWithImage(
                                                        context = context,
                                                        days = streakCount,
                                                        tier = tier,
                                                        dayLabels = last7DayLabels,
                                                        activeDays = uiState.wrappedSummary.last7Days,
                                                        username = uiState.user.username,
                                                        level = uiState.user.level,
                                                        xp = uiState.user.xp,
                                                        shareText = shareText
                                                    )
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = "Bagikan Streak",
                                                tint = Color(0xFF09090B),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Bagikan",
                                                color = Color(0xFF09090B),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }

                            // KARTU Σ-MUSIC WRAPPED
                            item(key = "wrapped_card") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(SigmaGlassCard)
                                        .border(1.dp, SigmaBorder, RoundedCornerShape(24.dp))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Σ-MUSIC WRAPPED",
                                                color = Color.Black,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        if (uiState.wrappedSummary.topTracks.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(Color(0x28FFFFFF))
                                                        .border(1.dp, Color(0x44FFFFFF), CircleShape)
                                                        .clickable {
                                                            viewModel.selectAndPlay(
                                                                uiState.wrappedSummary.topTracks.first(),
                                                                uiState.wrappedSummary.topTracks
                                                            )
                                                            showWrappedStory = true
                                                        }
                                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                    Text("Story", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                        .clickable {
                                                            viewModel.selectAndPlay(
                                                                uiState.wrappedSummary.topTracks.first(),
                                                                uiState.wrappedSummary.topTracks
                                                            )
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                                                    Text("Putar Top Mix", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Wrapped Minggu Ini",
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0x0FFFFFFF))
                                                .padding(12.dp)
                                        ) {
                                            Text("Total Diputar", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("${uiState.wrappedSummary.totalPlays}x", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0x0FFFFFFF))
                                                .padding(12.dp)
                                        ) {
                                            Text("Waktu Dengar", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("${uiState.wrappedSummary.totalMinutes} mnt", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0x0FFFFFFF))
                                                .padding(12.dp)
                                        ) {
                                            Text("Artis Berbeda", color = SigmaTextSecondary, fontSize = 10.sp)
                                            Text("${uiState.wrappedSummary.uniqueArtists}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (uiState.wrappedSummary.topTracks.isNotEmpty()) {
                                        Text("Top Lagu Teratas", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        uiState.wrappedSummary.topTracks.take(5).forEach { song ->
                                            TrackRowItem(
                                                track = song,
                                                isCurrent = song.id == activeTrack?.id,
                                                isLiked = uiState.likedTracks.any { it.id == song.id },
                                                onToggleLike = { viewModel.toggleLike(song) },
                                                onAddToPlaylist = { trackToAddPlaylist = song },
                                                onArtistClick = viewModel::openArtist,
                                                onClick = { viewModel.selectAndPlay(song, uiState.wrappedSummary.topTracks) }
                                            )
                                        }
                                    }
                                }
                            }

                            // TOP LISTENERS LEADERBOARD
                            item(key = "leaderboard_card") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(SigmaGlassCard)
                                        .border(1.dp, SigmaBorder, RoundedCornerShape(24.dp))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Top Listeners", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    if (uiState.leaderboard.isEmpty()) {
                                        Text("Belum ada data peringkat.", color = SigmaTextSecondary, fontSize = 12.sp)
                                    } else {
                                        uiState.leaderboard.forEach { entry ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0x0DFFFFFF))
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "#${entry.rank}  ${entry.username}",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "${entry.xp} XP • 🔥${entry.streak}d",
                                                    color = Color(0xFFFCD34D),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            item(key = "greeting") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp, bottom = 4.dp, end = 4.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = todayLabel.uppercase(),
                                            color = Color(0x88FFFFFF),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 1.0.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Dengarkan",
                                            color = Color.White,
                                            fontSize = 30.sp,
                                            lineHeight = 34.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.8).sp
                                        )
                                        Text(
                                            text = "Untuk ${uiState.user.username.ifBlank { "Sigma" }}",
                                            color = Color(0x99FFFFFF),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x1FFFFFFF))
                                            .border(1.dp, Color(0x2EFFFFFF), CircleShape)
                                            .clickable { viewModel.shuffleAndPlayAll() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = "Acak Semua",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            item(key = "moods") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Genre",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(MOOD_OPTIONS, key = { it.first }) { (key, label) ->
                                            val selected = uiState.selectedMood == key
                                            val palette = when (key.lowercase()) {
                                                "all", "semua" -> listOf(Color(0xFF4B5563), Color(0xFF1F2937))
                                                "pop" -> listOf(Color(0xFFF43F5E), Color(0xFF9F1239))
                                                "jazz" -> listOf(Color(0xFF14B8A6), Color(0xFF115E59))
                                                "rnb", "r&b" -> listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95))
                                                "hiphop", "hip-hop", "rap" -> listOf(Color(0xFFF59E0B), Color(0xFF92400E))
                                                "rock" -> listOf(Color(0xFFEA580C), Color(0xFF7C2D12))
                                                "lofi", "lo-fi" -> listOf(Color(0xFF6366F1), Color(0xFF312E81))
                                                "indie" -> listOf(Color(0xFF10B981), Color(0xFF065F46))
                                                "kpop", "k-pop" -> listOf(Color(0xFFEC4899), Color(0xFF831843))
                                                "jpop", "j-pop" -> listOf(Color(0xFF06B6D4), Color(0xFF155E75))
                                                "edm" -> listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A))
                                                "energize" -> listOf(Color(0xFFEAB308), Color(0xFF854D0E))
                                                "happy" -> listOf(Color(0xFFFB7185), Color(0xFFBE123C))
                                                "workout" -> listOf(Color(0xFFEF4444), Color(0xFF7F1D1D))
                                                "relax", "chill" -> listOf(Color(0xFF2DD4BF), Color(0xFF0F766E))
                                                "rain" -> listOf(Color(0xFF64748B), Color(0xFF1E293B))
                                                else -> listOf(Color(0xFFA855F7), Color(0xFF581C87))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(118.dp)
                                                    .height(92.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        androidx.compose.ui.graphics.Brush.linearGradient(palette)
                                                    )
                                                    .border(
                                                        width = if (selected) 1.8.dp else 1.dp,
                                                        color = if (selected) Color.White else Color(0x22FFFFFF),
                                                        shape = RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { viewModel.loadMood(key) }
                                                    .padding(12.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = Color(0x2EFFFFFF),
                                                    fontSize = 34.sp,
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = (-1.5).sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.align(Alignment.BottomStart)
                                                )
                                                Column(modifier = Modifier.align(Alignment.TopStart)) {
                                                    Text(
                                                        text = label,
                                                        color = Color.White,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )

                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "home_wrapped_banner") {
                                val streakCount = maxOf(uiState.wrappedSummary.streakDays, uiState.user.streak)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(SigmaGlassCard)
                                        .border(0.85.dp, Color(0x28FFFFFF), RoundedCornerShape(20.dp))
                                        .clickable {
                                            if (uiState.wrappedSummary.topTracks.isNotEmpty()) {
                                                viewModel.selectAndPlay(
                                                    uiState.wrappedSummary.topTracks.first(),
                                                    uiState.wrappedSummary.topTracks
                                                )
                                                showWrappedStory = true
                                            } else {
                                                viewModel.selectTab("wrapped")
                                            }
                                        }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .background(Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Σ",
                                            color = Color.White,
                                            fontSize = 34.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Σ-MUSIC WRAPPED",
                                            color = Color(0xFF93C5FD),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.1.sp
                                        )
                                        Text(
                                            text = "Rekap Minggu Ini",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${uiState.wrappedSummary.totalPlays}x diputar • Streak ${streakCount}d",
                                            color = SigmaTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x24FFFFFF))
                                            .border(0.8.dp, Color(0x44FFFFFF), CircleShape)
                                            .clickable { viewModel.selectTab("wrapped") }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Lihat",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (activeTrack != null) {
                                item(key = "lyric_ticker") {
                                    LiveLyricTickerCard(
                                        track = activeTrack,
                                        isPlaying = isPlaying,
                                        lyricPreview = currentLyricLine?.text ?: "",
                                        translatedPreview = if (uiState.showTranslatedLyrics) currentLyricLine?.translated else null,
                                        onOpenLyricsTab = { viewModel.selectTab("lyrics") },
                                        onOpenNowPlaying = { isFullPlayerOpen = true }
                                    )
                                }
                            }

                            if (uiState.isLoading && uiState.mixTracks.isNotEmpty()) {
                                item(key = "home_loading_bar") {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        androidx.compose.material3.LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .clip(CircleShape),
                                            color = Color.White,
                                            trackColor = Color(0x26FFFFFF)
                                        )
                                        Text(
                                            text = "Memuat lagu ${uiState.selectedMood}...",
                                            color = SigmaTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            if (uiState.isLoading && uiState.mixTracks.isEmpty()) {
                                item(key = "home_loading") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = Color.White)
                                    }
                                }
                            } else if (uiState.errorMessage != null && uiState.mixTracks.isEmpty()) {
                                item(key = "home_error") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(SigmaGlassCard)
                                            .border(1.dp, SigmaBorder, RoundedCornerShape(24.dp))
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(uiState.errorMessage ?: "Gagal terhubung", color = Color(0xFFD4D4D8), fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { viewModel.loadMood(uiState.selectedMood) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                                            ) {
                                                Text("Coba Lagi", fontWeight = FontWeight.Bold)
                                            }

                                        }
                                    }
                                }
                            } else {
                                val quickPool = (uiState.trendingTracks + uiState.mixTracks).distinctBy { it.id }
                                if (quickPool.size >= 2) {
                                    item(key = "spotify_quick_grid") {
                                        val quickTracks = remember(quickPool) { quickPool.shuffled().take(4) }
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            quickTracks.chunked(2).forEach { rowTracks ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    rowTracks.forEach { qTrack ->
                                                        val isCurrentQ = qTrack.id == activeTrack?.id
                                                        Row(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(54.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(if (isCurrentQ) Color(0x1CFFFFFF) else Color(0x0AFFFFFF))
                                                                .border(
                                                                    1.dp,
                                                                    if (isCurrentQ) Color(0x38FFFFFF) else Color(0x0FFFFFFF),
                                                                    RoundedCornerShape(12.dp)
                                                                )
                                                                .clickable { viewModel.selectAndPlay(qTrack) },
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            TrackArtwork(
                                                                coverUrl = qTrack.coverUrl,
                                                                modifier = Modifier.size(54.dp),
                                                                cornerRadius = 10,
                                                                decodeSizePx = 320
                                                            )
                                                            Text(
                                                                text = qTrack.title,
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 2,
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .padding(horizontal = 8.dp)
                                                            )
                                                        }
                                                    }
                                                    if (rowTracks.size == 1) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (uiState.mixTracks.isNotEmpty()) {
                                    item(key = "mix_section") {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "REKOMENDASI",
                                                        color = SigmaTextSecondary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        letterSpacing = 1.4.sp
                                                    )
                                                    Text(
                                                        text = "Mix Untukmu",
                                                        color = Color.White,
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = (-0.5).sp
                                                    )
                                                }
                                                Text(
                                                    text = "${uiState.mixTracks.size} lagu",
                                                    color = SigmaTextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            val shuffledMix = remember(uiState.mixTracks) { uiState.mixTracks.shuffled() }
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                items(shuffledMix, key = { "mix_card_${it.id}" }) { track ->
                                                    val isCurrent = track.id == activeTrack?.id
                                                    Column(
                                                        modifier = Modifier
                                                            .width(148.dp)
                                                            .clip(RoundedCornerShape(20.dp))
                                                            .background(if (isCurrent) Color(0x18FFFFFF) else Color.Transparent)
                                                            .border(
                                                                1.dp,
                                                                if (isCurrent) Color(0x66FFFFFF) else Color(0x1AFFFFFF),
                                                                RoundedCornerShape(20.dp)
                                                            )
                                                            .clickable { viewModel.selectAndPlay(track) }
                                                            .padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(128.dp)
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .background(Color(0x26FFFFFF))
                                                        ) {
                                                            TrackArtwork(
                                                                coverUrl = track.coverUrl,
                                                                modifier = Modifier.fillMaxSize(),
                                                                cornerRadius = 14,
                                                                decodeSizePx = 560
                                                            )
                                                            if (isCurrent) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomStart)
                                                                        .padding(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color(0xCC000000))
                                                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "DIPUTAR",
                                                                        color = Color.White,
                                                                        fontSize = 8.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        letterSpacing = 0.8.sp
                                                                    )
                                                                }
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(8.dp)
                                                                    .size(30.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(0xB3000000))
                                                                    .border(1.dp, Color(0x38FFFFFF), CircleShape),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(17.dp)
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
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = track.artist,
                                                                color = SigmaTextSecondary,
                                                                fontSize = 11.sp,
                                                                maxLines = 1,
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                spotifyHomeFeed(
                                    mixTracks = uiState.mixTracks,
                                    trendingTracks = uiState.trendingTracks,
                                    likedTracks = uiState.likedTracks,
                                    historyTracks = uiState.historyTracks,
                                    activeTrack = activeTrack,
                                    isPlaying = isPlaying,
                                    onPlayTrack = { track, queue -> viewModel.selectAndPlay(track, queue) },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onAddToPlaylist = { trackToAddPlaylist = it },
                                    onArtistClick = viewModel::openArtist
                                )

                                if (uiState.trendingTracks.isNotEmpty()) {
                                    item(key = "trending_section") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(SigmaGlassCard)
                                                .border(0.85.dp, SigmaBorder, RoundedCornerShape(24.dp))
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "TRENDING SEKARANG",
                                                        color = SigmaTextSecondary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        letterSpacing = 1.4.sp
                                                    )
                                                    Text(
                                                        text = "Sedang Tren",
                                                        color = Color.White,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = (-0.3).sp
                                                    )
                                                }
                                                Text(
                                                    text = "${uiState.trendingTracks.size} lagu",
                                                    color = SigmaTextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            uiState.trendingTracks.forEach { track ->
                                                TrackRowItem(
                                                    track = track,
                                                    isCurrent = track.id == activeTrack?.id,
                                                    isLiked = uiState.likedTracks.any { it.id == track.id },
                                                    onToggleLike = { viewModel.toggleLike(track) },
                                                    onAddToPlaylist = { trackToAddPlaylist = track },
                                                    onArtistClick = viewModel::openArtist,
                                                    onClick = { viewModel.selectAndPlay(track) }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (uiState.historyTracks.isNotEmpty() || uiState.trendingTracks.isNotEmpty() || uiState.mixTracks.isNotEmpty()) {
                                    item(key = "bottom_discover_section") {
                                        val discoverPool = remember(uiState.mixTracks, uiState.trendingTracks, uiState.historyTracks) {
                                            (uiState.historyTracks + uiState.trendingTracks + uiState.mixTracks)
                                                .distinctBy { it.id }
                                                .shuffled()
                                        }
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "JELAJAHI LAINNYA",
                                                        color = SigmaTextSecondary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        letterSpacing = 1.4.sp
                                                    )
                                                    Text(
                                                        text = "Mungkin Kamu Suka",
                                                        color = Color.White,
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = (-0.5).sp
                                                    )
                                                }
                                                Text(
                                                    text = "${discoverPool.size} lagu",
                                                    color = SigmaTextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                items(discoverPool, key = { "discover_card_${it.id}" }) { track ->
                                                    val isCurrent = track.id == activeTrack?.id
                                                    Column(
                                                        modifier = Modifier
                                                            .width(148.dp)
                                                            .clip(RoundedCornerShape(20.dp))
                                                            .background(if (isCurrent) Color(0x18FFFFFF) else Color.Transparent)
                                                            .border(
                                                                1.dp,
                                                                if (isCurrent) Color(0x66FFFFFF) else Color(0x1AFFFFFF),
                                                                RoundedCornerShape(20.dp)
                                                            )
                                                            .clickable { viewModel.selectAndPlay(track, discoverPool) }
                                                            .padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(128.dp)
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .background(Color(0x26FFFFFF))
                                                        ) {
                                                            TrackArtwork(
                                                                coverUrl = track.coverUrl,
                                                                modifier = Modifier.fillMaxSize(),
                                                                cornerRadius = 14,
                                                                decodeSizePx = 560
                                                            )
                                                            if (isCurrent) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomStart)
                                                                        .padding(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color(0xCC000000))
                                                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "DIPUTAR",
                                                                        color = Color.White,
                                                                        fontSize = 8.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        letterSpacing = 0.8.sp
                                                                    )
                                                                }
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(8.dp)
                                                                    .size(30.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(0xB3000000))
                                                                    .border(1.dp, Color(0x38FFFFFF), CircleShape),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(17.dp)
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
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = track.artist,
                                                                color = SigmaTextSecondary,
                                                                fontSize = 11.sp,
                                                                maxLines = 1,
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
                    }
        }

        // Story Wrapped ala Spotify (dengan lagu)
        AnimatedVisibility(
            visible = showWrappedStory,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(200))
        ) {
            WrappedStoryOverlay(
                username = uiState.user.username,
                summary = uiState.wrappedSummary,
                isPlaying = isPlaying,
                onTogglePlayPause = viewModel::togglePlayPause,
                onPlayTrack = { song ->
                    viewModel.selectAndPlay(song, uiState.wrappedSummary.topTracks)
                },
                onClose = { showWrappedStory = false }
            )
        }

        // Now Playing Full Drawer
        AnimatedVisibility(
            visible = isFullPlayerOpen && activeTrack != null,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            )
        ) {
            if (activeTrack != null) {
                FullPlayerScreen(
                    track = activeTrack,
                    mvVideoId = uiState.currentMvVideoId,
                    queue = uiState.queue,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isLiked = uiState.likedTracks.any { it.id == activeTrack.id },
                    shuffleOn = uiState.shuffleOn,
                    repeatMode = uiState.repeatMode,
                    sleepMinutes = uiState.sleepMinutes,
                    lyricLines = uiState.lyricLines,
                    isLoadingLyrics = uiState.isLoadingLyrics,
                    isTranslatingLyrics = uiState.isTranslatingLyrics,
                    showTranslatedLyrics = uiState.showTranslatedLyrics,
                    playerManager = viewModel.playerManager,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onToggleTranslateLyrics = viewModel::toggleTranslateLyrics,
                    onToggleLike = { viewModel.toggleLike(activeTrack) },
                    onAddToPlaylist = { trackToAddPlaylist = activeTrack },
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onCycleSleepTimer = viewModel::cycleSleepTimer,
                    onSelectQueueTrack = { viewModel.selectAndPlay(it, uiState.queue) },
                    onArtistClick = {
                        isFullPlayerOpen = false
                        viewModel.openArtist(it)
                    },
                    onNext = viewModel::playNext,
                    onPrevious = viewModel::playPrevious,
                    onSeek = viewModel::seekTo,
                    onClose = { isFullPlayerOpen = false }
                )
            }
        }

        // Splash / Loading Overlay Σ-Music (Draw-On Stroke + Spark + Ripple + Glow)
        AnimatedVisibility(
            visible = uiState.isInitialSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 450))
        ) {
            val drawProgress = remember { androidx.compose.animation.core.Animatable(0f) }
            val glowAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
            val ringProgress = remember { androidx.compose.animation.core.Animatable(0f) }
            val titleAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
            val titleOffsetY = remember { androidx.compose.animation.core.Animatable(24f) }

            LaunchedEffect(Unit) {
                // Tunggu splash bawaan Android selesai supaya tarikan garis awal kelihatan penuh
                delay(350L)
                drawProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
                )
                glowAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
                ringProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
                titleAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
                titleOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
                glowAlpha.animateTo(
                    targetValue = 0.28f,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
                )
                delay(280L)
                viewModel.finishSplash()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF09090B)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier.size(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Cincin ripple mengembang setelah garis Σ tersambung
                        if (ringProgress.value > 0.01f) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val maxR = size.minDimension * 0.48f
                                val r = (size.minDimension * 0.22f) + (maxR * ringProgress.value)
                                val ringAlpha = (1f - ringProgress.value).coerceIn(0f, 1f) * 0.55f
                                drawCircle(
                                    color = Color.White.copy(alpha = ringAlpha),
                                    radius = r,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                                )
                            }
                        }

                        // Glow lembut radial
                        if (glowAlpha.value > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .size(124.dp)
                                    .graphicsLayer {
                                        alpha = glowAlpha.value * 0.55f
                                        val s = 0.85f + glowAlpha.value * 0.35f
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xCCFFFFFF),
                                                Color(0x33FFFFFF),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        androidx.compose.foundation.Canvas(
                            modifier = Modifier.size(86.dp)
                        ) {
                            val w = size.width
                            val h = size.height

                            val sigmaPath = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.82f, h * 0.20f)
                                lineTo(w * 0.82f, h * 0.14f)
                                lineTo(w * 0.18f, h * 0.14f)
                                lineTo(w * 0.56f, h * 0.50f)
                                lineTo(w * 0.18f, h * 0.86f)
                                lineTo(w * 0.82f, h * 0.86f)
                                lineTo(w * 0.82f, h * 0.80f)
                            }

                            val pathMeasure = androidx.compose.ui.graphics.PathMeasure()
                            pathMeasure.setPath(sigmaPath, false)
                            val stopDist = pathMeasure.length * drawProgress.value
                            val segment = androidx.compose.ui.graphics.Path()
                            pathMeasure.getSegment(0f, stopDist, segment, true)

                            // Glow di belakang garis
                            if (glowAlpha.value > 0.01f) {
                                drawPath(
                                    path = segment,
                                    color = Color.White.copy(alpha = glowAlpha.value * 0.45f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 16.dp.toPx(),
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            }

                            // Garis utama Σ
                            if (drawProgress.value > 0.005f) {
                                drawPath(
                                    path = segment,
                                    color = Color.White,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 6.dp.toPx(),
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            }

                            // Titik cahaya (spark) di ujung pena selama garis digambar
                            if (drawProgress.value in 0.01f..0.99f) {
                                val tip = pathMeasure.getPosition(stopDist)
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.35f),
                                    radius = 12.dp.toPx(),
                                    center = tip
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 5.dp.toPx(),
                                    center = tip
                                )
                            }
                        }
                    }

                    Text(
                        text = "Σ-Music",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.graphicsLayer {
                            alpha = titleAlpha.value
                            translationY = titleOffsetY.value
                        }
                    )
                }
            }
        }

        // Dialog Pengaturan (Akun, Streak, Lirik, Riwayat, Wrapped, Server)
        if (showSettingsDialog) {
            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                containerColor = Color(0x700A1926),
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.border(
                    width = 0.9.dp,
                    color = Color(0x2EFFFFFF),
                    shape = RoundedCornerShape(28.dp)
                ),
                title = {
                    Text(
                        text = "Pengaturan",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(Icons.Rounded.Person, "Akun & Streak (${uiState.user.streak}d)") {
                                showSettingsDialog = false
                                showAuthDialog = true
                            },
                            Triple(Icons.Rounded.Mic, "Lirik") {
                                showSettingsDialog = false
                                viewModel.selectTab("lyrics")
                            },
                            Triple(Icons.Rounded.History, "Riwayat Pemutaran") {
                                showSettingsDialog = false
                                viewModel.selectTab("history")
                            },
                            Triple(Icons.Rounded.Leaderboard, "Wrapped & Leaderboard") {
                                showSettingsDialog = false
                                viewModel.selectTab("wrapped")
                            }
                        ).forEach { (icon, title, onClick) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x14FFFFFF))
                                    .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                                    .clickable { onClick() }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SigmaTextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettingsDialog = false }) {
                        Text("Tutup", color = SigmaTextSecondary)
                    }
                }
            )
        }

        // Dialog Akun & Streak
        if (showAuthDialog) {
            var usernameDraft by remember { mutableStateOf(uiState.user.username) }
            var emailDraft by remember { mutableStateOf("") }
            var passwordDraft by remember { mutableStateOf("") }
            var isRegisterMode by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { showAuthDialog = false },
                containerColor = Color(0xE6161B22),
                title = {
                    Text(
                        text = "Akun Σ-Music (Lv.${uiState.user.level} • ${uiState.user.xp} XP)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                text = {
                    var otpStep by remember { mutableStateOf(false) }
                    var otpDraft by remember { mutableStateOf("") }
                    var showAuthForm by remember { mutableStateOf(false) }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.user.username.isNotBlank() && !otpStep && !showAuthForm) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0x33FFFFFF))
                                    .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(16.dp))
                            ) {
                                if (uiState.user.bannerUrl.isNotBlank()) {
                                    val bannerLower = uiState.user.bannerUrl.substringBefore("?").lowercase()
                                    val isVideoBanner = bannerLower.endsWith(".mp4") || bannerLower.endsWith(".webm") || bannerLower.endsWith(".mov")
                                    if (isVideoBanner) {
                                        val ctx = LocalContext.current
                                        val bannerPlayer = remember(uiState.user.bannerUrl) {
                                            ExoPlayer.Builder(ctx).build().apply {
                                                setMediaItem(MediaItem.fromUri(uiState.user.bannerUrl))
                                                repeatMode = Player.REPEAT_MODE_ONE
                                                volume = 0f
                                                playWhenReady = true
                                                prepare()
                                            }
                                        }
                                        DisposableEffect(bannerPlayer) {
                                            onDispose { bannerPlayer.release() }
                                        }
                                        AndroidView(
                                            factory = { context ->
                                                PlayerView(context).apply {
                                                    useController = false
                                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                    player = bannerPlayer
                                                    alpha = 0.88f
                                                }
                                            },
                                            update = { view -> view.player = bannerPlayer },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AsyncImage(
                                            model = uiState.user.bannerUrl,
                                            contentDescription = "Banner Profil",
                                            contentScale = ContentScale.Crop,
                                            alpha = 0.88f,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color(0x18000000), Color(0xAA0B0B10))
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x6616161B))
                                            .border(2.dp, Color(0x88FFFFFF), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.user.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = uiState.user.avatarUrl,
                                                contentDescription = "Foto Profil",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = uiState.user.username,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "Lv.${uiState.user.level} • ${uiState.user.xp} XP • 🔥 ${uiState.user.streak}d",
                                            color = Color(0xCCFFFFFF),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        avatarPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Foto Profil", color = Color.White, fontSize = 11.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        bannerPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Banner", color = Color.White, fontSize = 11.sp, maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = { showAuthForm = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Ganti Akun / Login", color = Color(0xDDFFFFFF), fontSize = 12.sp)
                            }
                        }
                        if (otpStep) {
                            Text(
                                "Masukkan 6 digit kode OTP yang dikirim ke $emailDraft:",
                                color = SigmaTextSecondary,
                                fontSize = 12.sp
                            )
                            OutlinedTextField(
                                value = otpDraft,
                                onValueChange = { otpDraft = it.filter(Char::isDigit).take(6) },
                                label = { Text("Kode OTP (6 digit)") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    viewModel.verifyOtp(emailDraft, otpDraft) {
                                        otpStep = false
                                        otpDraft = ""
                                        showAuthDialog = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Verifikasi OTP", fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { otpStep = false },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Kembali", color = SigmaTextSecondary, fontSize = 12.sp)
                            }
                        } else if (showAuthForm) {
                            TextButton(
                                onClick = { showAuthForm = false },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("← Kembali ke Profil", color = Color(0xCCFFFFFF), fontSize = 12.sp)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { isRegisterMode = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!isRegisterMode) Color.White else Color(0x1FFFFFFF),
                                        contentColor = if (!isRegisterMode) Color.Black else Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Masuk", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { isRegisterMode = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRegisterMode) Color.White else Color(0x1FFFFFFF),
                                        contentColor = if (isRegisterMode) Color.Black else Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Daftar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            if (isRegisterMode) {
                                OutlinedTextField(
                                    value = usernameDraft,
                                    onValueChange = { usernameDraft = it },
                                    label = { Text("Username") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedTextField(
                                value = emailDraft,
                                onValueChange = { emailDraft = it },
                                label = { Text("Email") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = passwordDraft,
                                onValueChange = { passwordDraft = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (isRegisterMode) {
                                        viewModel.authWithEmail(true, usernameDraft, emailDraft, passwordDraft)
                                        otpStep = true
                                    } else {
                                        viewModel.authWithEmail(false, usernameDraft, emailDraft, passwordDraft)
                                        showAuthDialog = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (isRegisterMode) "Daftar & Kirim OTP" else "Masuk dengan Email",
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAuthDialog = false }) {
                        Text("Tutup", color = SigmaTextSecondary)
                    }
                }
            )
        }

        // Dialog Buat Playlist
        if (showCreatePlaylistDialog) {
            var plName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showCreatePlaylistDialog = false },
                containerColor = Color(0xCC18181F),
                title = { Text("Playlist Baru", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = plName,
                        onValueChange = { plName = it },
                        placeholder = { Text("Nama playlist...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.createPlaylist(plName)
                        showCreatePlaylistDialog = false
                    }) {
                        Text("Buat", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreatePlaylistDialog = false }) {
                        Text("Batal", color = SigmaTextSecondary)
                    }
                }
            )
        }

        // Dialog Import Playlist URL
        if (showImportPlaylistDialog) {
            var importUrl by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showImportPlaylistDialog = false },
                containerColor = Color(0xCC18181F),
                title = { Text("Impor Playlist URL", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = importUrl,
                        onValueChange = { importUrl = it },
                        placeholder = { Text("Tempel link playlist YouTube / Spotify...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.importPlaylistUrl(importUrl)
                        showImportPlaylistDialog = false
                    }) {
                        Text("Impor", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showImportPlaylistDialog = false }) {
                        Text("Batal", color = SigmaTextSecondary)
                    }
                }
            )
        }

        // Dialog Pilih Playlist untuk Tambah Lagu
        trackToAddPlaylist?.let { targetTrack ->
            var quickNewPlaylist by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { trackToAddPlaylist = null },
                containerColor = Color(0xCC18181F),
                title = {
                    Text(
                        text = "Tambah ke Playlist",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(targetTrack.title, color = SigmaTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        uiState.playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x14FFFFFF))
                                    .clickable {
                                        viewModel.addTrackToPlaylist(pl.id, targetTrack)
                                        trackToAddPlaylist = null
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(pl.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("+ Tambah", color = Color(0xFF7DD3FC), fontSize = 12.sp)
                            }
                        }
                        OutlinedTextField(
                            value = quickNewPlaylist,
                            onValueChange = { quickNewPlaylist = it },
                            placeholder = { Text("Atau buat playlist baru...") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (quickNewPlaylist.isNotBlank()) {
                            viewModel.createPlaylist(quickNewPlaylist, targetTrack)
                        }
                        trackToAddPlaylist = null
                    }) {
                        Text("Simpan Baru", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { trackToAddPlaylist = null }) {
                        Text("Tutup", color = SigmaTextSecondary)
                    }
                }
            )
        }

        // Halaman Profil Artis ala Spotify (full-screen glassmorphism overlay)
        AnimatedVisibility(
            visible = uiState.selectedArtist != null,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(180))
        ) {
            uiState.selectedArtist?.let { artist ->
                Box(modifier = Modifier.fillMaxSize()) {
                    ArtistProfileScreen(
                        artist = artist,
                        isLoading = uiState.isLoadingArtist,
                        activeTrackId = activeTrack?.id,
                        likedTrackIds = uiState.likedTracks.map { it.id }.toSet(),
                        onBack = viewModel::closeArtist,
                        onPlayTrack = { song, queue ->
                            viewModel.selectAndPlay(song, queue)
                        },
                        onShufflePlay = { songs ->
                            if (songs.isNotEmpty()) {
                                val shuffled = songs.shuffled()
                                viewModel.selectAndPlay(shuffled.first(), shuffled)
                            }
                        },
                        onToggleLike = { viewModel.toggleLike(it) },
                        onAddToPlaylist = { trackToAddPlaylist = it }
                    )

                    val artistMiniTrack = activeTrack ?: uiState.historyTracks.firstOrNull()
                    if (artistMiniTrack != null && !isFullPlayerOpen) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            MiniPlayerBar(
                                track = artistMiniTrack,
                                isPlaying = if (activeTrack != null) isPlaying else false,
                                isBuffering = if (activeTrack != null) isBuffering else false,
                                onTogglePlayPause = {
                                    if (activeTrack != null) {
                                        viewModel.togglePlayPause()
                                    } else {
                                        viewModel.selectAndPlay(artistMiniTrack, uiState.historyTracks)
                                    }
                                },
                                onNext = {
                                    if (activeTrack != null) {
                                        viewModel.playNext()
                                    } else {
                                        val nextTrack = uiState.historyTracks.getOrNull(1) ?: artistMiniTrack
                                        viewModel.selectAndPlay(nextTrack, uiState.historyTracks)
                                    }
                                },
                                onClick = {
                                    if (activeTrack != null) {
                                        isFullPlayerOpen = true
                                    } else {
                                        viewModel.selectAndPlay(artistMiniTrack, uiState.historyTracks)
                                        isFullPlayerOpen = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Dialog Ganti Server URL
        if (false && showServerDialog) {
            AlertDialog(
                onDismissRequest = { showServerDialog = false },
                containerColor = Color(0xCC18181F),
                title = { Text("Alamat Backend Flask", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Masukkan IP Wi-Fi lokal port 5000 atau link Cloudflare Tunnel aktif.",
                            color = SigmaTextSecondary,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = draftUrl,
                            onValueChange = { draftUrl = it },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.updateServerUrl(draftUrl)
                        showServerDialog = false
                    }) {
                        Text("Simpan", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showServerDialog = false }) {
                        Text("Batal", color = SigmaTextSecondary)
                    }
                }
            )
        }
    }
}
