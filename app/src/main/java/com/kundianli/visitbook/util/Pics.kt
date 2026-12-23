package com.kundianli.visitbook.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

/*
 * 图片处理: 用户选中的图片立刻复制到 App 私有目录
 * 好处: 不依赖相册 URI 的临时授权, 重启后依然能显示,
 *       也不需要长期持有读取权限
 */
object Pics {
    private fun dir(ctx: Context) = File(ctx.filesDir, "pics").apply { mkdirs() }

    /** 复制一张图片到私有目录, 返回 file:// 字符串, 失败返回 null */
    fun copyIn(ctx: Context, src: Uri): String? = try {
        val dst = File(dir(ctx), UUID.randomUUID().toString() + ".jpg")
        ctx.contentResolver.openInputStream(src)?.use { input ->
            dst.outputStream().use { out -> input.copyTo(out) }
        }
        Uri.fromFile(dst).toString()
    } catch (e: Exception) { null }

    /** 删除本地副本 */
    fun delete(path: String) {
        try {
            val f = File(Uri.parse(path).path ?: return)
            if (f.exists()) f.delete()
        } catch (_: Exception) {}
    }
}
