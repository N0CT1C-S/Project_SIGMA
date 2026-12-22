package com.sigmamusic.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionTag: String,
    val changelog: String,
    val downloadUrl: String
)

private fun isNewerVersion(remote: String, local: String): Boolean {
    val r = remote.trimStart('v', 'V').split(".").map { it.toIntOrNull() ?: 0 }
    val l = local.trimStart('v', 'V').split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(r.size, l.size)
    for (i in 0 until maxLen) {
        val rv = r.getOrElse(i) { 0 }
        val lv = l.getOrElse(i) { 0 }
        if (rv != lv) return rv > lv
    }
    return false
}

suspend fun checkGithubUpdate(
    owner: String = "N0CT1C-S",
    repo: String = "sigma-music-android",
    currentVersion: String
): AppUpdateInfo? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SigmaMusic-App")
        }
        if (conn.responseCode != 200) return@withContext null
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val json = JSONObject(body)
        val tag = json.optString("tag_name", "").trim()
        if (tag.isBlank() || !isNewerVersion(tag, currentVersion)) return@withContext null

        val notes = json.optString("body", "Ada pembaruan fitur & perbaikan bug.")
            .ifBlank { "Ada pembaruan fitur & perbaikan bug." }
            .take(400)
        val htmlUrl = json.optString("html_url", "https://github.com/$owner/$repo/releases/latest")
        val assets = json.optJSONArray("assets")
        var apkUrl = htmlUrl
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i)
                val dl = asset?.optString("browser_download_url", "") ?: ""
                if (dl.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = dl
                    break
                }
            }
        }
        AppUpdateInfo(versionTag = tag, changelog = notes, downloadUrl = apkUrl)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun AutoUpdateDialog(currentVersion: String) {
    val context = LocalContext.current
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        updateInfo = checkGithubUpdate(currentVersion = currentVersion)
    }

    updateInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { updateInfo = null },
            containerColor = Color(0xFF18181D),
            titleContentColor = Color.White,
            textContentColor = Color(0xD9FFFFFF),
            shape = RoundedCornerShape(22.dp),
            title = {
                Text("Update Baru ${info.versionTag}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Text(info.changelog, fontSize = 13.sp, lineHeight = 19.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                        updateInfo = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                ) {
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { updateInfo = null }) {
                    Text("Nanti", color = Color(0xAAFFFFFF))
                }
            }
        )
    }
}
