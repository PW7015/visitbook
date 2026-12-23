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
 *
 *  注: 本文件用 Char 常量表示特殊字符, 不使用反斜杠转义,
 *      避免复制粘贴过程中转义丢失导致编译失败。
 * ============================================================
 */
object Csv {

    // 特殊字符常量（用字符码构造，源码中不出现反斜杠）
    private val LF = 10.toChar()          // 换行
    private val CR = 13.toChar()          // 回车
    private val QT = 34.toChar()          // 双引号 "
    private val CM = 44.toChar()          // 逗号 ,
    private val BOM = 65279.toChar()      // UTF-8 BOM

    private const val S_CUS = "[CUSTOMER]"
    private const val S_PLAN = "[PLAN]"
    private const val S_REC = "[RECORD]"

    private val H_CUS = listOf(
        "id", "name", "address", "area", "contact", "phone", "type", "level",
        "mainBiz", "debtNote", "displayNote", "tags", "photos", "createdAt"
    )
    private val H_PLAN = listOf(
        "id", "customerId", "customerName", "planTime", "goal", "keyPoint",
        "status", "remind", "recordId", "createdAt"
    )
    private val H_REC = listOf(
        "id", "planId", "customerId", "customerName", "visitTime", "problem",
        "competitor", "agreement", "result", "note", "photos", "nextTime", "nextGoal", "createdAt"
    )

    // ---------- 基础 CSV 编解码 ----------

    /** 字段转义：含逗号/引号/换行时用双引号包裹，内部引号翻倍 */
    private fun esc(v: String): String {
        val needQuote = v.indexOf(CM) >= 0 || v.indexOf(QT) >= 0 ||
                v.indexOf(LF) >= 0 || v.indexOf(CR) >= 0
        if (!needQuote) return v
        val doubled = v.replace(QT.toString(), QT.toString() + QT.toString())
        return QT.toString() + doubled + QT.toString()
    }

    private fun row(vals: List<String>): String = vals.joinToString(CM.toString()) { esc(it) }

    /** 解析一行（支持引号内逗号与成对引号转义） */
    private fun parseLine(line: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var inQuote = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuote && c == QT && i + 1 < line.length && line[i + 1] == QT -> {
                    sb.append(QT); i++
                }
                c == QT -> inQuote = !inQuote
                !inQuote && c == CM -> {
                    out.add(sb.toString()); sb.setLength(0)
                }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    /** 按行切分，但保留引号内部的换行 */
    private fun splitRows(text: String): List<String> {
        val rows = ArrayList<String>()
        val sb = StringBuilder()
        var inQuote = false
        for (c in text) {
            when {
                c == QT -> { inQuote = !inQuote; sb.append(c) }
                (c == LF || c == CR) && !inQuote -> {
                    if (sb.isNotBlank()) rows.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(c)
            }
        }
        if (sb.isNotBlank()) rows.add(sb.toString())
        return rows
    }

    // ---------- 导出 ----------

    /** 生成 CSV 全文 */
    suspend fun build(db: Db): String {
        val sb = StringBuilder()

        sb.append(S_CUS).append(LF).append(row(H_CUS)).append(LF)
        db.customer().allOnce().forEach { c ->
            sb.append(
                row(
                    listOf(
                        c.id.toString(), c.name, c.address, c.area, c.contact, c.phone,
                        c.type, c.level, c.mainBiz, c.debtNote, c.displayNote, c.tags,
                        c.photos, c.createdAt.toString()
                    )
                )
            ).append(LF)
        }

        sb.append(S_PLAN).append(LF).append(row(H_PLAN)).append(LF)
        db.plan().allOnce().forEach { p ->
            sb.append(
                row(
                    listOf(
                        p.id.toString(), p.customerId.toString(), p.customerName,
                        p.planTime.toString(), p.goal, p.keyPoint, p.status,
                        if (p.remind) "1" else "0", p.recordId.toString(), p.createdAt.toString()
                    )
                )
            ).append(LF)
        }

        sb.append(S_REC).append(LF).append(row(H_REC)).append(LF)
        db.record().allOnce().forEach { r ->
            sb.append(
                row(
                    listOf(
                        r.id.toString(), r.planId.toString(), r.customerId.toString(),
                        r.customerName, r.visitTime.toString(), r.problem, r.competitor,
                        r.agreement, r.result, r.note, r.photos, r.nextTime.toString(),
                        r.nextGoal, r.createdAt.toString()
                    )
                )
            ).append(LF)
        }
        return sb.toString()
    }

    /** 写到缓存目录，返回文件（供 FileProvider 分享） */
    suspend fun exportToCache(ctx: Context, db: Db): File {
        val dir = File(ctx.cacheDir, "export").apply { mkdirs() }
        val f = File(dir, "拜访本备份_" + Fmt.d(System.currentTimeMillis()) + ".csv")
        f.outputStream().use { os ->
            // UTF-8 BOM，让 Excel 正确识别编码
            os.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            os.write(build(db).toByteArray(Charsets.UTF_8))
        }
        return f
    }

    data class ImportResult(val cus: Int, val plan: Int, val rec: Int)

    /** 从 Uri 读取并导入（按 id 覆盖更新） */
    suspend fun import(ctx: Context, db: Db, uri: Uri): ImportResult {
        val raw = ctx.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8)
        } ?: throw IllegalStateException("无法读取文件")

        // 去掉可能存在的 BOM 头
        val text = if (raw.isNotEmpty() && raw[0] == BOM) raw.substring(1) else raw

        var sec = ""
        var nc = 0
        var np = 0
        var nr = 0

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
                        val c = Customer(
                            id = l(0), name = s(1), address = s(2), area = s(3),
                            contact = s(4), phone = s(5), type = s(6), level = s(7),
                            mainBiz = s(8), debtNote = s(9), displayNote = s(10),
                            tags = s(11), photos = s(12), createdAt = l(13)
                        )
                        val d = db.customer()
                        if (c.id > 0 && d.byId(c.id) != null) d.update(c) else d.insert(c.copy(id = 0))
                        nc++
                    }
                    "p" -> {
                        val p = VisitPlan(
                            id = l(0), customerId = l(1), customerName = s(2), planTime = l(3),
                            goal = s(4), keyPoint = s(5), status = s(6), remind = s(7) == "1",
                            recordId = l(8), createdAt = l(9)
                        )
                        val d = db.plan()
                        if (p.id > 0 && d.byId(p.id) != null) d.update(p) else d.insert(p.copy(id = 0))
                        np++
                    }
                    "r" -> {
                        val r = VisitRecord(
                            id = l(0), planId = l(1), customerId = l(2), customerName = s(3),
                            visitTime = l(4), problem = s(5), competitor = s(6), agreement = s(7),
                            result = s(8), note = s(9), photos = s(10), nextTime = l(11),
                            nextGoal = s(12), createdAt = l(13)
                        )
                        val d = db.record()
                        if (r.id > 0 && d.byId(r.id) != null) d.update(r) else d.insert(r.copy(id = 0))
                        nr++
                    }
                }
            } catch (_: Exception) {
                // 单行出错跳过，不影响整体导入
            }
        }
        return ImportResult(nc, np, nr)
    }
}
