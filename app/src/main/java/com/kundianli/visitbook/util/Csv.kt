package com.kundianli.visitbook.util

import android.content.Context
import android.net.Uri
import com.kundianli.visitbook.data.*
import java.io.File

/*
 * ============================================================
 *  CSV 备份导出 / 导入
 *  - 一个文件内含三段: [CUSTOMER] [PLAN] [RECORD]
 *  - 标准 CSV 转义(字段含逗号/引号/换行时用双引号包裹)
 *  - 写入 UTF-8 BOM, Excel/WPS 打开不乱码
 *  - 导入策略: 按主键 id 覆盖(存在则更新, 不存在则插入)
 * ============================================================
 */
object Csv {

    private const val S_CUS = "[CUSTOMER]"
    private const val S_PLAN = "[PLAN]"
    private const val S_REC = "[RECORD]"

    private val H_CUS = listOf("id","name","address","area","contact","phone","type","level",
        "mainBiz","debtNote","displayNote","tags","photos","createdAt")
    private val H_PLAN = listOf("id","customerId","customerName","planTime","goal","keyPoint",
        "status","remind","recordId","createdAt")
    private val H_REC = listOf("id","planId","customerId","customerName","visitTime","problem",
        "competitor","agreement","result","note","photos","nextTime","nextGoal","createdAt")

    // ---------- 基础 CSV 编解码 ----------
    private fun esc(v: String): String =
        if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' })
            "\"" + v.replace("\"", "\"\"") + "\"" else v

    private fun row(vals: List<String>) = vals.joinToString(",") { esc(it) }

    /** 解析一行(支持引号内逗号与转义引号) */
    private fun parseLine(line: String): List<String> {
        val out = ArrayList<String>(); val sb = StringBuilder(); var q = false; var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                q && c == '"' && i + 1 < line.length && line[i+1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> q = !q
                !q && c == ',' -> { out.add(sb.toString()); sb.setLength(0) }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString()); return out
    }

    /** 按行切分, 但保留引号内的换行 */
    private fun splitRows(text: String): List<String> {
        val rows = ArrayList<String>(); val sb = StringBuilder(); var q = false
        for (c in text) {
            when {
                c == '"' -> { q = !q; sb.append(c) }
                (c == '\n' || c == '\r') && !q -> {
                    if (sb.isNotBlank()) rows.add(sb.toString()); sb.setLength(0)
                }
                else -> sb.append(c)
            }
        }
        if (sb.isNotBlank()) rows.add(sb.toString())
        return rows
    }

    // ---------- 导出 ----------
    suspend fun build(db: Db): String {
        val sb = StringBuilder()
        sb.append(S_CUS).append('\n').append(row(H_CUS)).append('\n')
        db.customer().allOnce().forEach { c ->
            sb.append(row(listOf(c.id.toString(), c.name, c.address, c.area, c.contact, c.phone,
                c.type, c.level, c.mainBiz, c.debtNote, c.displayNote, c.tags, c.photos,
                c.createdAt.toString()))).append('\n')
        }
        sb.append(S_PLAN).append('\n').append(row(H_PLAN)).append('\n')
        db.plan().allOnce().forEach { p ->
            sb.append(row(listOf(p.id.toString(), p.customerId.toString(), p.customerName,
                p.planTime.toString(), p.goal, p.keyPoint, p.status,
                if (p.remind) "1" else "0", p.recordId.toString(), p.createdAt.toString()))).append('\n')
        }
        sb.append(S_REC).append('\n').append(row(H_REC)).append('\n')
        db.record().allOnce().forEach { r ->
            sb.append(row(listOf(r.id.toString(), r.planId.toString(), r.customerId.toString(),
                r.customerName, r.visitTime.toString(), r.problem, r.competitor, r.agreement,
                r.result, r.note, r.photos, r.nextTime.toString(), r.nextGoal,
                r.createdAt.toString()))).append('\n')
        }
        return sb.toString()
    }

    /** 写到缓存目录, 返回文件(供 FileProvider 分享) */
    suspend fun exportToCache(ctx: Context, db: Db): File {
        val dir = File(ctx.cacheDir, "export").apply { mkdirs() }
        val f = File(dir, "拜访本备份_" + Fmt.d(System.currentTimeMillis()) + ".csv")
        f.outputStream().use { os ->
            os.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))  // BOM
            os.write(build(db).toByteArray(Charsets.UTF_8))
        }
        return f
    }

    data class ImportResult(val cus: Int, val plan: Int, val rec: Int)

    /** 从 Uri 读取并导入(按 id upsert) */
    suspend fun import(ctx: Context, db: Db, uri: Uri): ImportResult {
        val text = ctx.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8).removePrefix("\uFEFF")
        } ?: throw IllegalStateException("无法读取文件")

        var sec = ""; var nc = 0; var np = 0; var nr = 0
        for (line in splitRows(text)) {
            val t = line.trim()
            when {
                t == S_CUS -> { sec = "c"; continue }
                t == S_PLAN -> { sec = "p"; continue }
                t == S_REC -> { sec = "r"; continue }
                t.startsWith("id,") || t.isEmpty() -> continue
            }
            val v = parseLine(line)
            fun s(i: Int) = v.getOrElse(i) { "" }
            fun l(i: Int) = s(i).toLongOrNull() ?: 0L
            try {
                when (sec) {
                    "c" -> {
                        if (s(1).isBlank()) continue
                        db.customer().let { d ->
                            val c = Customer(l(0), s(1), s(2), s(3), s(4), s(5), s(6), s(7),
                                s(8), s(9), s(10), s(11), s(12), l(13))
                            if (c.id > 0 && d.byId(c.id) != null) d.update(c) else d.insert(c.copy(id = 0))
                        }; nc++
                    }
                    "p" -> {
                        db.plan().let { d ->
                            val p = VisitPlan(l(0), l(1), s(2), l(3), s(4), s(5), s(6),
                                s(7) == "1", l(8), l(9))
                            if (p.id > 0 && d.byId(p.id) != null) d.update(p) else d.insert(p.copy(id = 0))
                        }; np++
                    }
                    "r" -> {
                        db.record().let { d ->
                            val r = VisitRecord(l(0), l(1), l(2), s(3), l(4), s(5), s(6), s(7),
                                s(8), s(9), s(10), l(11), s(12), l(13))
                            if (r.id > 0 && d.byId(r.id) != null) d.update(r) else d.insert(r.copy(id = 0))
                        }; nr++
                    }
                }
            } catch (_: Exception) { /* 单行出错跳过, 不影响整体 */ }
        }
        return ImportResult(nc, np, nr)
    }
}
