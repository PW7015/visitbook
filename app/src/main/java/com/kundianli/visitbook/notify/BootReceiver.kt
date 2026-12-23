package com.kundianli.visitbook.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kundianli.visitbook.data.Db
import kotlinx.coroutines.*

/*
 * 开机 / 应用更新后系统会清空所有闹钟, 这里重新登记
 * vivo 必须在 i管家里允许本应用"自启动", 否则收不到该广播
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED &&
            i.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val db = Db.get(ctx)
        val now = System.currentTimeMillis()
        CoroutineScope(Dispatchers.IO).launch {
            db.plan().pendingReminders(now).forEach { p ->
                Notifier.schedule(ctx, Notifier.rcPlan(p.id), p.planTime,
                    "拜访提醒：" + p.customerName,
                    "目标：" + p.goal.ifBlank { "上门拜访" } + "｜重点：" + p.keyPoint.ifBlank { "-" },
                    p.customerId)
            }
            db.record().allOnce().filter { it.nextTime > now }.forEach { r ->
                Notifier.schedule(ctx, Notifier.rcFollow(r.id), r.nextTime,
                    "跟进提醒：" + r.customerName,
                    r.nextGoal.ifBlank { "上次拜访约定的后续跟进" }, r.customerId)
            }
        }
    }
}
