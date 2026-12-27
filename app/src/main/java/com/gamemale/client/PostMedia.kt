package com.gamemale.client

import android.media.MediaPlayer
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay

/** 同一帖子里同时只播一条音频，避免两首歌叠在一起。 */
private object PostAudioSession {
    var player: MediaPlayer? = null

    fun take(next: MediaPlayer) {
        val prev = player
        if (prev != null && prev !== next) {
            runCatching { if (prev.isPlaying) prev.pause() }
        }
        player = next
    }

    fun clear(target: MediaPlayer) {
        if (player === target) player = null
    }
}

@Composable
internal fun PostMedia(item: Block.Media, onExternal: (String) -> Unit) {
    when (item.kind) {
        MediaKind.Audio -> PostAudioPlayer(item, onExternal)
        MediaKind.Video -> PostVideoPlayer(item, onExternal)
        MediaKind.Embed -> PostEmbedPlayer(item, onExternal)
    }
}

@Composable
private fun PostAudioPlayer(item: Block.Media, onExternal: (String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val context = LocalContext.current
    var prepared by remember(item.url) { mutableStateOf(false) }
    var playing by remember(item.url) { mutableStateOf(false) }
    var failed by remember(item.url) { mutableStateOf(false) }
    var duration by remember(item.url) { mutableIntStateOf(0) }
    var position by remember(item.url) { mutableIntStateOf(0) }
    val player = remember(item.url) { MediaPlayer() }

    DisposableEffect(item.url) {
        val headers = mapOf(
            "User-Agent" to
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        )
        runCatching {
            player.setDataSource(context, Uri.parse(item.url), headers)
            player.setOnPreparedListener {
                prepared = true
                duration = it.duration.coerceAtLeast(0)
            }
            player.setOnCompletionListener {
                playing = false
                position = duration
            }
            player.setOnErrorListener { _, _, _ ->
                failed = true
                playing = false
                true
            }
            player.prepareAsync()
        }.onFailure {
            failed = true
        }
        onDispose {
            PostAudioSession.clear(player)
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(playing, prepared) {
        while (playing && prepared) {
            position = runCatching { player.currentPosition }.getOrDefault(position)
            delay(250)
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(postInsetCardColor())
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayPauseButton(
                playing = playing,
                enabled = prepared && !failed,
                onClick = {
                    if (!prepared || failed) return@PlayPauseButton
                    if (playing) {
                        runCatching { player.pause() }
                        playing = false
                    } else {
                        PostAudioSession.take(player)
                        if (duration > 0 && position >= duration) {
                            runCatching { player.seekTo(0) }
                            position = 0
                        }
                        runCatching { player.start() }
                        playing = true
                    }
                }
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt(
                    if (failed) "音频无法播放" else "音频",
                    size = 13.sp,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(6.dp))
                AudioSeekBar(
                    progress = if (duration > 0) position.toFloat() / duration else 0f,
                    enabled = prepared && !failed && duration > 0,
                    onSeek = { fraction ->
                        val target = (duration * fraction).toInt().coerceIn(0, duration)
                        runCatching { player.seekTo(target) }
                        position = target
                    }
                )
                Spacer(Modifier.height(4.dp))
                Txt(
                    "${formatMediaTime(position)} / ${formatMediaTime(duration)}",
                    size = 11.sp,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Txt(
            "点此打开原链接",
            modifier = Modifier.clickable { onExternal(item.url) },
            size = 12.sp,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun PostVideoPlayer(item: Block.Media, onExternal: (String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val ratio = mediaAspect(item, fallback = 16f / 9f)
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setVideoURI(Uri.parse(item.url))
                        setOnPreparedListener { start() }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { view ->
                    runCatching { view.stopPlayback() }
                }
            )
        }
        Spacer(Modifier.height(6.dp))
        Txt(
            "点此打开原链接",
            modifier = Modifier.clickable { onExternal(item.url) },
            size = 12.sp,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun PostEmbedPlayer(item: Block.Media, onExternal: (String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val ratio = mediaAspect(item, fallback = 16f / 9f)
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        loadUrl(item.url)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { view ->
                    runCatching { view.stopLoading() }
                    runCatching { view.loadUrl("about:blank") }
                    runCatching { view.destroy() }
                }
            )
        }
        Spacer(Modifier.height(6.dp))
        Txt(
            "点此打开原页面",
            modifier = Modifier.clickable { onExternal(embedOpenUrl(item.url)) },
            size = 12.sp,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun PlayPauseButton(playing: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    val bg = if (enabled) colors.accent else colors.onSurface.copy(alpha = 0.18f)
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(16.dp)) {
            if (playing) {
                val w = size.width * 0.28f
                drawRect(Color.White, topLeft = Offset(size.width * 0.12f, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
                drawRect(Color.White, topLeft = Offset(size.width * 0.60f, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
            } else {
                val path = Path().apply {
                    moveTo(size.width * 0.18f, 0f)
                    lineTo(size.width * 0.18f, size.height)
                    lineTo(size.width, size.height / 2f)
                    close()
                }
                drawPath(path, Color.White)
            }
        }
    }
}

@Composable
private fun AudioSeekBar(progress: Float, enabled: Boolean, onSeek: (Float) -> Unit) {
    val colors = CouiTheme.colorScheme
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(Modifier.fillMaxWidth().height(4.dp)) {
            drawRoundRect(
                color = colors.onSurface.copy(alpha = 0.16f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = colors.accent,
                size = androidx.compose.ui.geometry.Size(size.width * clamped, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawCircle(
                color = colors.accent,
                radius = 6.dp.toPx(),
                center = Offset(size.width * clamped, size.height / 2f)
            )
        }
    }
}

private fun mediaAspect(item: Block.Media, fallback: Float): Float {
    if (item.width > 0 && item.height > 0) {
        return (item.width.toFloat() / item.height.toFloat()).coerceIn(0.6f, 2.4f)
    }
    return fallback
}

private fun formatMediaTime(ms: Int): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}

/** B 站嵌入页在浏览器里不好看，尽量还原成视频页。 */
private fun embedOpenUrl(url: String): String {
    val bvid = Regex("""[?&]bvid=([^&]+)""", RegexOption.IGNORE_CASE).find(url)?.groupValues?.get(1)
    if (!bvid.isNullOrBlank()) return "https://www.bilibili.com/video/$bvid"
    return url
}
