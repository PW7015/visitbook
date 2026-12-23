package com.kundianli.visitbook.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 闹钟到点 -> 发通知 */
class RemindReceiver : BroadcastReceiver() {
    companion object { const val ACTION = "com.kundianli.visitbook.REMIND" }

    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action != ACTION) return
        Notifier.post(
            ctx,
            i.getStringExtra("channel") ?: Notifier.CH_PLAN,
            i.getIntExtra("rc", 0),
            i.getStringExtra("title") ?: "拜访提醒",
            i.getStringExtra("body") ?: "",
            i.getLongExtra("customerId", 0L)
        )
    }
}
