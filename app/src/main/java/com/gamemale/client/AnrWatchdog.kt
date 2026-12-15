package com.gamemale.client

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 主线程卡死看门狗。
 *
 * 发现页这类「点一下整个进程像闪退一样没反应、十几秒后被系统杀掉」的问题，
 * Java 异常处理器抓不到（没有 throw），Diag 日志也停在最后一条请求上。
 * 这里每秒往主线程 post 一次心跳；后台看门狗发现心跳超过阈值没更新，
 * 就把所有线程堆栈 + 最近日志当成 ANR 报告落盘到 Download，下次直接能取。
 *
 * 只做诊断，不杀进程、不弹框，避免误伤正常的长列表滑动。
 */
object AnrWatchdog {

    private const val THRESHOLD_MS = 6_000L
    private const val REPEAT_GAP_MS = 20_000L

    @Volatile private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val appContext = context.applicationContext
        val main = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                lastBeat = System.currentTimeMillis()
                main.postDelayed(this, 1_000L)
            }
        }
        lastBeat = System.currentTimeMillis()
        main.post(tick)

        Thread({
            var lastDump = 0L
            while (true) {
                try {
                    Thread.sleep(2_000L)
                    val blockedFor = System.currentTimeMillis() - lastBeat
                    val now = System.currentTimeMillis()
                    if (blockedFor >= THRESHOLD_MS && now - lastDump >= REPEAT_GAP_MS) {
                        lastDump = now
                        dump(appContext, blockedFor)
                    }
                } catch (_: Throwable) {
                    // 看门狗自身任何异常都不能影响宿主
                }
            }
        }, "anr-watchdog").apply { isDaemon = true }.start()
    }

    @Volatile
    private var lastBeat: Long = 0L

    private fun dump(context: Context, blockedMs: Long) {
        runCatching {
            val traces = StringWriter()
            PrintWriter(traces).use { pw ->
                pw.println("mainBlockedMs: $blockedMs")
                val all = Thread.getAllStackTraces()
                // 主线程放最前面
                all.entries
                    .sortedByDescending { it.key == Looper.getMainLooper().thread }
                    .forEach { (t, stack) ->
                        pw.println()
                        pw.println("\"${t.name}\" ${t.state} daemon=${t.isDaemon}")
                        stack.forEach { el -> pw.println("    at $el") }
                    }
            }
            val text = buildString {
                appendLine("time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
                appendLine("type: ANR / main-thread-block")
                appendLine("blockedMs: $blockedMs")
                appendLine()
                appendLine(traces.toString())
                appendLine("--- 最近日志 ---")
                append(recentLog(context))
            }
            val name = "gamemale-anr-" + CrashExport.stamp() + ".txt"
            val f = File(context.filesDir, App.ANR_FILE)
            f.parentFile?.mkdirs()
            f.writeText(text)
            val path = CrashExport.save(context, text, name)
            CrashExport.rememberPath(context, path)
            Diag.log("anr", "主线程阻塞 ${blockedMs}ms，已导出 " + (path ?: "失败"))
        }
    }

    private fun recentLog(context: Context, maxBytes: Int = 120_000): String = runCatching {
        val f = File(context.filesDir, "logs/app.log")
        if (!f.exists()) return@runCatching "(无)"
        val len = f.length()
        val start = (len - maxBytes).coerceAtLeast(0L)
        java.io.RandomAccessFile(f, "r").use { raf ->
            raf.seek(start)
            val bytes = ByteArray((len - start).toInt())
            raf.readFully(bytes)
            String(bytes, Charsets.UTF_8)
        }
    }.getOrDefault("(读取日志失败)")
}
