package com.kundianli.visitbook.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 日期时间与文本小工具 */
object Fmt {
    private val fDateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    private val fDate = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    private val fMd = SimpleDateFormat("M月d日", Locale.CHINA)
    private val fWeek = SimpleDateFormat("EEE", Locale.CHINA)

    fun dt(t: Long) = if (t <= 0) "-" else fDateTime.format(Date(t))
    fun d(t: Long) = if (t <= 0) "-" else fDate.format(Date(t))
    fun md(t: Long) = fMd.format(Date(t))
    fun week(t: Long) = fWeek.format(Date(t))

    /** 某天 00:00:00.000 */
    fun dayStart(t: Long): Long = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** 某天 23:59:59.999 */
    fun dayEnd(t: Long) = dayStart(t) + 86_400_000L - 1

    fun addDays(t: Long, n: Int) = t + n * 86_400_000L

    fun isToday(t: Long) = dayStart(t) == dayStart(System.currentTimeMillis())

    /** 拼接/拆分 分隔符字符串(图片路径用 | , 标签用 , ) */
    fun joinPaths(list: List<String>) = list.filter { it.isNotBlank() }.joinToString("|")
    fun splitPaths(s: String) = if (s.isBlank()) emptyList() else s.split("|").filter { it.isNotBlank() }
}
