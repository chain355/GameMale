package com.gamemale.client

import android.app.Application
import android.webkit.CookieManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import okhttp3.OkHttpClient
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.theme.Coui
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 启动崩溃自检：把最近一次未捕获异常写到 filesDir/crash.txt。
 * 下次启动时 MainActivity 检测到该文件就以「安全模式」运行（不加载 Compose 界面），
 * 这样即使美化层出问题，App 依然能看帖，并且能把日志取出来定位。
 */
class App : Application(), ImageLoaderFactory {

    /**
     * 图片加载：站点图片域有防盗链，必须带上 Referer 和登录 Cookie，
     * 否则头像、正文配图全部 403。
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            // GIF / 动态 WebP 走系统 ImageDecoder，正文、签名、表情和大图查看器共用这一套加载器。
            add(ImageDecoderDecoder.Factory())
        }
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val original = chain.request()
                    val https = preferHttps(original.url.toString())
                    val b = original.newBuilder()
                        .url(https)
                        .header("Referer", "https://www.gamemale.com/")
                        .header("User-Agent", android.webkit.WebSettings.getDefaultUserAgent(this@App))
                    val cookie = CookieManager.getInstance().getCookie(https)
                    if (!cookie.isNullOrEmpty()) b.header("Cookie", cookie)
                    chain.proceed(b.build())
                }
                .build()
        }
        .crossfade(true)
        .build()

    override fun onCreate() {
        super.onCreate()
        // 让 COUI 组件跟随宿主 MaterialTheme 的动态色与字体角色；必须先于 Compose UI 初始化。
        Coui.initialize(defaultStyle = CouiMaterial3Style())
        // 先建启动探针：万一后面任何一步崩掉、甚至进程被直接 kill，
        // Download 里也已经有文件，能看到最后走到的阶段。
        runCatching { StartupTrace.begin(this) }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val trace = StringWriter()
                error.printStackTrace(PrintWriter(trace))
                val version = runCatching {
                    packageManager.getPackageInfo(packageName, 0).versionName
                }.getOrNull().orEmpty()
                val text = buildString {
                    appendLine("time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
                    appendLine("version: " + version)
                    appendLine("device: " + Build.BRAND + " " + Build.MODEL)
                    appendLine("android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")")
                    appendLine("abort: " + thread.name)
                    appendLine("exception: " + error.javaClass.name + ": " + (error.message ?: ""))
                    appendLine()
                    appendLine(trace.toString())
                    appendLine("--- 最近日志 ---")
                    append(recentLog())
                }
                val f = File(filesDir, CRASH_FILE)
                f.parentFile?.mkdirs()
                f.writeText(text)
                // 额外存一份到系统下载目录：进程马上要被系统杀掉，
                // 这一步成功用户下次开机就能直接从 /sdcard/Download 取日志。
                CrashExport.rememberPath(this, CrashExport.save(this, text))
            }
            previous?.uncaughtException(thread, error)
        }
        // 主线程卡死不会抛异常，Java 处理器抓不到，这里补一条看门狗把堆栈落盘。
        // 放在处理器之后并整体兜底：看门狗自身绝不允许影响启动。
        runCatching { AnrWatchdog.start(this) }
    }

    /** 崩溃瞬间把日志尾部一起带走，用户导出后不需要再翻 app.log。 */
    private fun recentLog(maxBytes: Int = 120_000): String = runCatching {
        val f = File(filesDir, "logs/app.log")
        if (!f.exists()) return@runCatching "(无)"
        val len = f.length()
        java.io.RandomAccessFile(f, "r").use { raf ->
            val start = (len - maxBytes).coerceAtLeast(0L)
            raf.seek(start)
            val bytes = ByteArray((len - start).toInt())
            raf.readFully(bytes)
            String(bytes, Charsets.UTF_8)
        }
    }.getOrDefault("(读取日志失败)")

    companion object {
        /** 放在 logs/ 下，FileProvider 的 logs 路径能直接分享出去。 */
        const val CRASH_FILE = "logs/crash.txt"
        const val ANR_FILE = "logs/anr.txt"
    }
}
