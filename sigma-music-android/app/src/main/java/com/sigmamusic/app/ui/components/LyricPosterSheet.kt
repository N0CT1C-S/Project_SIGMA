package com.sigmamusic.app.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

enum class PosterTemplate(val label: String) {
    AMBIENT_GLASS("Ambient"),
    MONOCHROME("Mono"),
    GRADIENT_VIBRANT("Vibrant"),
    VINYL_CARD("Vinyl"),
    STORY_EDITORIAL("Editorial"),
    POLAROID("Polaroid"),
    NEON("Neon"),
    AURORA("Aurora"),
    PAPER("Paper"),
    SPOTLIGHT("Spotlight")
}

enum class PosterRatio(val label: String, val w: Int, val h: Int) {
    STORY("9:16", 1080, 1920),
    SQUARE("1:1", 1080, 1080)
}

enum class PosterTheme(val label: String) {
    DARK("Gelap"),
    LIGHT("Terang"),
    COVER("Aksen")
}

enum class PosterAlign(val label: String, val layoutAlign: Layout.Alignment) {
    LEFT("Kiri", Layout.Alignment.ALIGN_NORMAL),
    CENTER("Tengah", Layout.Alignment.ALIGN_CENTER),
    RIGHT("Kanan", Layout.Alignment.ALIGN_OPPOSITE)
}

enum class PosterFont(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono")
}

data class PosterConfig(
    val template: PosterTemplate = PosterTemplate.AMBIENT_GLASS,
    val ratio: PosterRatio = PosterRatio.STORY,
    val theme: PosterTheme = PosterTheme.DARK,
    val align: PosterAlign = PosterAlign.LEFT,
    val font: PosterFont = PosterFont.SANS,
    val showRomaji: Boolean = true,
    val showTranslated: Boolean = true,
    val showMeta: Boolean = true,
    val showWatermark: Boolean = true,
    val fontSizeSp: Float = 52f,
    val maxLinesCount: Int = 4
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricPosterSheet(
    title: String,
    artist: String,
    coverUrl: String?,
    lyricLines: List<LyricLine>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(PosterConfig()) }
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val selectedLines = remember(lyricLines, initialIndex, config.maxLinesCount) {
        if (lyricLines.isEmpty()) emptyList()
        else {
            val start = initialIndex.coerceIn(0, max(0, lyricLines.size - 1))
            val end = min(lyricLines.size, start + config.maxLinesCount)
            lyricLines.subList(start, end)
        }
    }

    LaunchedEffect(coverUrl) {
        if (!coverUrl.isNullOrBlank()) {
            coverBitmap = loadCoverBitmap(context, coverUrl)
        }
    }

    LaunchedEffect(config, coverBitmap, selectedLines, title, artist) {
        previewBitmap = withContext(Dispatchers.Default) {
            renderLyricPoster(
                title = title,
                artist = artist,
                lines = selectedLines,
                cover = coverBitmap,
                config = config,
                scale = 0.5f
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141418),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kustom Poster Lirik",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x1AFFFFFF))
                        .clickable { config = PosterConfig() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("Reset", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            // Preview Poster
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (config.ratio == PosterRatio.STORY) 290.dp else 250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A0A0D)),
                contentAlignment = Alignment.Center
            ) {
                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Preview Poster",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                    )
                } ?: CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
            }

            // 5 Template
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PosterTemplate.entries.forEach { tpl ->
                    FilterChipItem(tpl.label, config.template == tpl) {
                        config = config.copy(template = tpl)
                    }
                }
            }

            // Rasio & Tema
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PosterRatio.entries.forEach { r ->
                    FilterChipItem(r.label, config.ratio == r) { config = config.copy(ratio = r) }
                }
                Spacer(Modifier.width(2.dp))
                PosterTheme.entries.forEach { t ->
                    FilterChipItem(t.label, config.theme == t) { config = config.copy(theme = t) }
                }
            }

            // Align & Font
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PosterAlign.entries.forEach { a ->
                    FilterChipItem(a.label, config.align == a) { config = config.copy(align = a) }
                }
                Spacer(Modifier.width(2.dp))
                PosterFont.entries.forEach { f ->
                    FilterChipItem(f.label, config.font == f) { config = config.copy(font = f) }
                }
            }

            // Toggle Konten
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipItem("Romaji", config.showRomaji) { config = config.copy(showRomaji = !config.showRomaji) }
                FilterChipItem("Terjemahan", config.showTranslated) { config = config.copy(showTranslated = !config.showTranslated) }
                FilterChipItem("Judul & Artis", config.showMeta) { config = config.copy(showMeta = !config.showMeta) }
                FilterChipItem("Watermark", config.showWatermark) { config = config.copy(showWatermark = !config.showWatermark) }
            }

            // Slider Ukuran Font
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Ukuran Font", color = Color(0xCCFFFFFF), fontSize = 12.sp)
                    Text("${config.fontSizeSp.toInt()} px", color = Color.White, fontSize = 12.sp)
                }
                Slider(
                    value = config.fontSizeSp,
                    onValueChange = { config = config.copy(fontSizeSp = it) },
                    valueRange = 34f..78f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
                )
            }

            // Jumlah Baris
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jumlah Baris", color = Color(0xCCFFFFFF), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4, 6).forEach { count ->
                        FilterChipItem("$count", config.maxLinesCount == count) {
                            config = config.copy(maxLinesCount = count)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val hdBitmap = renderLyricPoster(
                        title = title,
                        artist = artist,
                        lines = selectedLines,
                        cover = coverBitmap,
                        config = config,
                        scale = 1f
                    )
                    shareBitmap(context, hdBitmap, title)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Bagikan Poster", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color(0x1AFFFFFF))
            .border(1.dp, if (selected) Color.White else Color(0x33FFFFFF), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private suspend fun loadCoverBitmap(context: Context, rawUrl: String): Bitmap? = withContext(Dispatchers.IO) {
    val candidates = NetworkModule.coverUrlCandidates(rawUrl)
    for (url in candidates) {
        val req = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .size(1080)
            .build()
        val result = context.imageLoader.execute(req)
        if (result is SuccessResult) {
            return@withContext (result.drawable as? BitmapDrawable)?.bitmap
        }
    }
    null
}

private fun extractAccentColor(bitmap: Bitmap?): Int {
    if (bitmap == null) return android.graphics.Color.rgb(68, 76, 110)
    val scaled = Bitmap.createScaledBitmap(bitmap, 1, 1, true)
    val pixel = scaled.getPixel(0, 0)
    if (scaled != bitmap) scaled.recycle()
    return pixel
}

private fun isColorBright(color: Int): Boolean {
    val r = android.graphics.Color.red(color) / 255.0
    val g = android.graphics.Color.green(color) / 255.0
    val b = android.graphics.Color.blue(color) / 255.0
    val luminance = 0.299 * r + 0.587 * g + 0.114 * b
    return luminance > 0.62
}

private fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
    val cacheDir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
    val file = File(cacheDir, "sigma_poster_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan Poster Lirik"))
}

private fun resolveTypeface(font: PosterFont, bold: Boolean): Typeface {
    val base = when (font) {
        PosterFont.SANS -> Typeface.SANS_SERIF
        PosterFont.SERIF -> Typeface.SERIF
        PosterFont.MONO -> Typeface.MONOSPACE
    }
    return Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
}

private fun renderLyricPoster(
    title: String,
    artist: String,
    lines: List<LyricLine>,
    cover: Bitmap?,
    config: PosterConfig,
    scale: Float
): Bitmap {
    val w = (config.ratio.w * scale).toInt()
    val h = (config.ratio.h * scale).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val accent = extractAccentColor(cover)

    val bgColor = when (config.theme) {
        PosterTheme.DARK -> android.graphics.Color.rgb(14, 14, 18)
        PosterTheme.LIGHT -> android.graphics.Color.rgb(245, 245, 248)
        PosterTheme.COVER -> accent
    }

    val useDarkText = when (config.template) {
        PosterTemplate.AMBIENT_GLASS, PosterTemplate.NEON, PosterTemplate.AURORA, PosterTemplate.SPOTLIGHT -> false
        PosterTemplate.POLAROID, PosterTemplate.PAPER -> true
        PosterTemplate.GRADIENT_VIBRANT -> isColorBright(accent)
        else -> when (config.theme) {
            PosterTheme.LIGHT -> true
            PosterTheme.DARK -> false
            PosterTheme.COVER -> isColorBright(accent)
        }
    }

    val textPrimary = if (useDarkText) android.graphics.Color.rgb(20, 20, 24) else android.graphics.Color.WHITE
    val textSecondary = if (useDarkText) android.graphics.Color.argb(170, 20, 20, 24) else android.graphics.Color.argb(190, 255, 255, 255)
    val romajiColor = if (useDarkText) android.graphics.Color.rgb(3, 105, 161) else android.graphics.Color.rgb(125, 211, 252)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val pad = (78f * scale)

    // Background per Template
    when (config.template) {
        PosterTemplate.AMBIENT_GLASS -> {
            if (cover != null) {
                val tiny = Bitmap.createScaledBitmap(cover, 18, 18, true)
                canvas.drawBitmap(tiny, null, Rect(0, 0, w, h), paint)
                tiny.recycle()
                paint.color = android.graphics.Color.argb(145, 0, 0, 0)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            } else {
                canvas.drawColor(bgColor)
            }
        }
        PosterTemplate.MONOCHROME -> {
            canvas.drawColor(if (config.theme == PosterTheme.LIGHT) android.graphics.Color.WHITE else android.graphics.Color.BLACK)
        }
        PosterTemplate.GRADIENT_VIBRANT -> {
            val endColor = android.graphics.Color.rgb(
                (android.graphics.Color.red(accent) * 0.25f).toInt(),
                (android.graphics.Color.green(accent) * 0.25f).toInt(),
                (android.graphics.Color.blue(accent) * 0.25f).toInt()
            )
            paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), accent, endColor, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null
        }
        PosterTemplate.VINYL_CARD -> {
            canvas.drawColor(bgColor)
        }
        PosterTemplate.STORY_EDITORIAL -> {
            canvas.drawColor(bgColor)
            paint.color = android.graphics.Color.argb(45, android.graphics.Color.red(textPrimary), android.graphics.Color.green(textPrimary), android.graphics.Color.blue(textPrimary))
            paint.strokeWidth = 2f * scale
            canvas.drawLine(pad, pad * 1.1f, w - pad, pad * 1.1f, paint)
            canvas.drawLine(pad, h - pad * 1.1f, w - pad, h - pad * 1.1f, paint)
        }
        PosterTemplate.POLAROID -> {
            canvas.drawColor(android.graphics.Color.rgb(248, 248, 246))
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * scale
            paint.color = android.graphics.Color.argb(30, 0, 0, 0)
            canvas.drawRect(pad * 0.5f, pad * 0.5f, w - pad * 0.5f, h - pad * 0.5f, paint)
            paint.style = Paint.Style.FILL
        }
        PosterTemplate.NEON -> {
            canvas.drawColor(android.graphics.Color.rgb(8, 10, 18))
            val glow = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), android.graphics.Color.rgb(34, 211, 238), android.graphics.Color.rgb(168, 85, 247), Shader.TileMode.CLAMP)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 10f * scale
            paint.shader = glow
            canvas.drawRoundRect(RectF(pad * 0.6f, pad * 0.6f, w - pad * 0.6f, h - pad * 0.6f), 40f * scale, 40f * scale, paint)
            paint.shader = null
            paint.style = Paint.Style.FILL
        }
        PosterTemplate.AURORA -> {
            val aurora = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(android.graphics.Color.rgb(15, 23, 42), android.graphics.Color.rgb(88, 28, 135), android.graphics.Color.rgb(14, 116, 144)),
                null, Shader.TileMode.CLAMP)
            paint.shader = aurora
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null
        }
        PosterTemplate.PAPER -> {
            canvas.drawColor(android.graphics.Color.rgb(241, 234, 218))
            paint.color = android.graphics.Color.argb(28, 92, 64, 51)
            paint.strokeWidth = 2f * scale
            canvas.drawLine(pad, pad * 1.15f, w - pad, pad * 1.15f, paint)
        }
        PosterTemplate.SPOTLIGHT -> {
            canvas.drawColor(android.graphics.Color.rgb(10, 10, 14))
            val radial = RadialGradient(w * 0.5f, h * 0.38f, w * 0.78f,
                android.graphics.Color.argb(140, android.graphics.Color.red(accent), android.graphics.Color.green(accent), android.graphics.Color.blue(accent)),
                android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP)
            paint.shader = radial
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null
        }
    }

    // Frame kaca untuk Ambient Glass
    if (config.template == PosterTemplate.AMBIENT_GLASS) {
        val cardRect = RectF(pad * 0.8f, h * 0.14f, w - pad * 0.8f, h * 0.86f)
        paint.color = android.graphics.Color.argb(72, 20, 20, 28)
        canvas.drawRoundRect(cardRect, 48f * scale, 48f * scale, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f * scale
        paint.color = android.graphics.Color.argb(95, 255, 255, 255)
        canvas.drawRoundRect(cardRect, 48f * scale, 48f * scale, paint)
        paint.style = Paint.Style.FILL
    }

    var cursorY = when (config.template) {
        PosterTemplate.VINYL_CARD, PosterTemplate.POLAROID -> {
            val artSize = min(w - pad * 2f, h * 0.44f)
            val left = (w - artSize) / 2f
            val top = pad * 1.4f
            val radius = if (config.template == PosterTemplate.POLAROID) 10f * scale else 36f * scale
            drawRoundedCover(canvas, cover, RectF(left, top, left + artSize, top + artSize), radius)
            top + artSize + 52f * scale
        }
        PosterTemplate.AMBIENT_GLASS -> h * 0.14f + 56f * scale
        else -> pad * 1.5f
    }

    val contentW = (w - pad * 2.2f).toInt()
    val startX = pad * 1.1f

    if (config.showMeta && config.template != PosterTemplate.VINYL_CARD) {
        val artThumb = 110f * scale
        if (cover != null && config.template != PosterTemplate.MONOCHROME) {
            drawRoundedCover(canvas, cover, RectF(startX, cursorY, startX + artThumb, cursorY + artThumb), 22f * scale)
        }
        val textX = if (cover != null && config.template != PosterTemplate.MONOCHROME) startX + artThumb + 26f * scale else startX
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 38f * scale
            typeface = resolveTypeface(config.font, true)
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 28f * scale
            typeface = resolveTypeface(config.font, false)
        }
        canvas.drawText(title.take(32), textX, cursorY + 46f * scale, titlePaint)
        canvas.drawText(artist.take(36), textX, cursorY + 88f * scale, artistPaint)
        cursorY += artThumb + 64f * scale
    } else if (config.showMeta && config.template == PosterTemplate.VINYL_CARD) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 40f * scale
            typeface = resolveTypeface(config.font, true)
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 28f * scale
            typeface = resolveTypeface(config.font, false)
        }
        canvas.drawText(title.take(34), startX, cursorY + 26f * scale, titlePaint)
        canvas.drawText(artist.take(38), startX, cursorY + 66f * scale, artistPaint)
        cursorY += 108f * scale
    }

    val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = (if (config.template == PosterTemplate.STORY_EDITORIAL) config.fontSizeSp * 1.12f else config.fontSizeSp) * scale
        typeface = resolveTypeface(config.font, true)
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = romajiColor
        textSize = (config.fontSizeSp * 0.46f) * scale
        typeface = resolveTypeface(config.font, false)
    }
    val trPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondary
        textSize = (config.fontSizeSp * 0.48f) * scale
        typeface = resolveTypeface(config.font, false)
    }

    val safeLines = lines.ifEmpty { listOf(LyricLine(text = title)) }
    val bottomLimit = h - (if (config.template == PosterTemplate.AMBIENT_GLASS) h * 0.17f else pad * 1.5f)

    for (line in safeLines) {
        if (cursorY >= bottomLimit) break
        val mainLayout = StaticLayout.Builder.obtain(line.text, 0, line.text.length, mainPaint, contentW)
            .setAlignment(config.align.layoutAlign)
            .setLineSpacing(6f * scale, 1.05f)
            .build()
        canvas.save()
        canvas.translate(startX, cursorY)
        mainLayout.draw(canvas)
        canvas.restore()
        cursorY += mainLayout.height + 10f * scale

        if (config.showRomaji && !line.romanized.isNullOrBlank() && cursorY < bottomLimit) {
            val romLayout = StaticLayout.Builder.obtain(line.romanized, 0, line.romanized.length, subPaint, contentW)
                .setAlignment(config.align.layoutAlign)
                .build()
            canvas.save()
            canvas.translate(startX, cursorY)
            romLayout.draw(canvas)
            canvas.restore()
            cursorY += romLayout.height + 6f * scale
        }

        if (config.showTranslated && !line.translated.isNullOrBlank() && cursorY < bottomLimit) {
            val trLayout = StaticLayout.Builder.obtain(line.translated, 0, line.translated.length, trPaint, contentW)
                .setAlignment(config.align.layoutAlign)
                .build()
            canvas.save()
            canvas.translate(startX, cursorY)
            trLayout.draw(canvas)
            canvas.restore()
            cursorY += trLayout.height + 6f * scale
        }

        cursorY += 28f * scale
    }

    if (config.showWatermark) {
        val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(145, android.graphics.Color.red(textPrimary), android.graphics.Color.green(textPrimary), android.graphics.Color.blue(textPrimary))
            textSize = 22f * scale
            typeface = resolveTypeface(config.font, true)
        }
        canvas.drawText("Σ-MUSIC", startX, h - pad * 0.62f, wmPaint)
    }

    return bmp
}

private fun drawRoundedCover(canvas: Canvas, cover: Bitmap?, rect: RectF, radius: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(path)
    if (cover != null) {
        canvas.drawBitmap(cover, null, rect, paint)
    } else {
        paint.color = android.graphics.Color.DKGRAY
        canvas.drawRect(rect, paint)
    }
    canvas.restore()
}
