package com.kundianli.visitbook.notify

import android.app.*
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.kundianli.visitbook.MainActivity

/*
 * ============================================================
 *  通知与精确闹钟
 *  - 渠道重要性 HIGH, vivo 才会横幅弹出
 *  - setExactAndAllowWhileIdle: Doze 休眠下仍可触发
 *  - vivo/OriginOS 还需用户手动: 后台高耗电 + 自启动 + 任务锁定
 * ============================================================
 */
object Notifier {
    const val CH_PLAN = "ch_plan"       // 拜访计划提醒
    const val CH_FOLLOW = "ch_follow"   // 后续跟进提醒

    fun initChannels(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH_PLAN, "拜访计划提醒",
            NotificationManager.IMPORTANCE_HIGH).apply { description = "到点提醒上门拜访" })
        nm.createNotificationChannel(NotificationChannel(CH_FOLLOW, "后续跟进提醒",
            NotificationManager.IMPORTANCE_HIGH).apply { description = "拜访后自动生成的跟进提醒" })
    }

    fun rcPlan(id: Long) = (100000 + id).toInt()
    fun rcFollow(recordId: Long) = (900000 + recordId).toInt()

    /** 登记一个精确闹钟 */
    fun schedule(ctx: Context, rc: Int, time: Long, title: String, body: String, customerId: Long) {
        if (time <= System.currentTimeMillis()) return
        val i = Intent(ctx, RemindReceiver::class.java).apply {
            action = RemindReceiver.ACTION
            putExtra("rc", rc); putExtra("title", title); putExtra("body", body)
            putExtra("channel", if (rc >= 900000) CH_FOLLOW else CH_PLAN)
            putExtra("customerId", customerId)
        }
        val pi = PendingIntent.getBroadcast(ctx, rc, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
        } catch (e: SecurityException) {
            // 未授予精确闹钟权限时降级(可能延迟几分钟)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
        }
    }

    fun cancel(ctx: Context, rc: Int) {
        val i = Intent(ctx, RemindReceiver::class.java).apply { action = RemindReceiver.ACTION }
        val pi = PendingIntent.getBroadcast(ctx, rc, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi)
    }

    /** 立即发一条通知 */
    fun post(ctx: Context, channel: String, id: Int, title: String, body: String, customerId: Long) {
        val open = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_customer", customerId)
        }
        val pi = PendingIntent.getActivity(ctx, id, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, n)
        } catch (_: SecurityException) { /* 用户拒绝了通知权限 */ }
    }
}
