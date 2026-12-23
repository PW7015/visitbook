package com.kundianli.visitbook.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kundianli.visitbook.data.*
import com.kundianli.visitbook.notify.Notifier
import com.kundianli.visitbook.util.Fmt
import com.kundianli.visitbook.util.Pics
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Tab3 拜访台账
 * 全部历史流水, 支持按客户 + 时间范围筛选
 */
@Composable
fun TabLedger() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { Db.get(ctx) }
    val customers by db.customer().all().collectAsState(initial = emptyList())

    var fCid by remember { mutableStateOf<Long?>(null) }
    var range by remember { mutableStateOf("全部") }
    var from by remember { mutableStateOf(Fmt.addDays(Fmt.dayStart(System.currentTimeMillis()), -30)) }
    var to by remember { mutableStateOf(Fmt.dayEnd(System.currentTimeMillis())) }
    var detail by remember { mutableStateOf<VisitRecord?>(null) }
    var delTarget by remember { mutableStateOf<VisitRecord?>(null) }

    val today = Fmt.dayStart(System.currentTimeMillis())
    val s: Long; val e: Long
    when (range) {
        "今天" -> { s = today; e = Fmt.dayEnd(today) }
        "近7天" -> { s = Fmt.addDays(today, -6); e = Fmt.dayEnd(today) }
        "近30天" -> { s = Fmt.addDays(today, -29); e = Fmt.dayEnd(today) }
        "本月" -> {
            val c = Calendar.getInstance().apply { timeInMillis = today; set(Calendar.DAY_OF_MONTH, 1) }
            s = c.timeInMillis; e = Fmt.dayEnd(today)
        }
        "自定义" -> { s = Fmt.dayStart(from); e = Fmt.dayEnd(to) }
        else -> { s = 0; e = Long.MAX_VALUE / 2 }
    }

    val records by (if (fCid == null) db.record().between(s, e) else db.record().byCustomerBetween(fCid!!, s, e))
        .collectAsState(initial = emptyList())

    Column(Modifier.fillMaxSize()) {
        Surface(color = Card, shadowElevation = 1.dp) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Chips("时间", listOf("全部", "今天", "近7天", "近30天", "本月", "自定义"), range) { range = it }
                if (range == "自定义") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateButton("起", from, Modifier.weight(1f)) { from = it }
                        DateButton("止", to, Modifier.weight(1f)) { to = it }
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(fCid == null, { fCid = null }, label = { Text("全部客户", fontSize = 13.sp) })
                    customers.forEach { c ->
                        FilterChip(fCid == c.id, { fCid = c.id }, label = { Text(c.name, fontSize = 13.sp) })
                    }
                }
                Text("共 ${records.size} 条拜访记录", fontSize = 13.sp, color = Txt2)
            }
        }

        if (records.isEmpty()) Empty("暂无拜访记录") else LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(records, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Card)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.customerName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            val rc = when (r.result) { "成交" -> Ok; "未成交" -> Bad; "暂缓" -> Txt2; else -> Blue }
                            Text(r.result, color = rc, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text(Fmt.dt(r.visitTime), fontSize = 12.sp, color = Txt2)
                        }
                        Spacer(Modifier.height(4.dp))
                        InfoRow("问题", r.problem)
                        InfoRow("竞品", r.competitor)
                        InfoRow("约定", r.agreement)
                        if (r.nextTime > 0) InfoRow("下次", Fmt.dt(r.nextTime) + "  " + r.nextGoal)
                        PhotoStrip(r.photos)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(onClick = { detail = r }, label = { Text("详情", fontSize = 13.sp) })
                            AssistChip(onClick = { delTarget = r }, label = { Text("删除", fontSize = 13.sp, color = Bad) })
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    detail?.let { r ->
        AlertDialog(onDismissRequest = { detail = null }, title = { Text(r.customerName) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    InfoRow("实际时间", Fmt.dt(r.visitTime))
                    InfoRow("问题分类", r.problem)
                    InfoRow("竞品情况", r.competitor)
                    InfoRow("达成约定", r.agreement)
                    InfoRow("拜访结果", r.result)
                    InfoRow("补充说明", r.note)
                    InfoRow("跟进时间", if (r.nextTime > 0) Fmt.dt(r.nextTime) else "无")
                    InfoRow("跟进目标", r.nextGoal)
                    InfoRow("来源", if (r.planId > 0) "计划任务" else "临时拜访")
                    PhotoStrip(r.photos)
                }
            }, confirmButton = { TextButton(onClick = { detail = null }) { Text("关闭") } })
    }

    delTarget?.let { r ->
        AlertDialog(onDismissRequest = { delTarget = null }, title = { Text("删除记录") },
            text = { Text("确定删除 ${r.customerName} 于 ${Fmt.dt(r.visitTime)} 的拜访记录？") },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    Fmt.splitPaths(r.photos).forEach { Pics.delete(it) }
                    Notifier.cancel(ctx, Notifier.rcFollow(r.id))
                    db.record().delete(r)
                }; delTarget = null
            }) { Text("删除", color = Bad) } },
            dismissButton = { TextButton(onClick = { delTarget = null }) { Text("取消") } })
    }
}
