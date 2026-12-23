package com.kundianli.visitbook.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kundianli.visitbook.data.*
import com.kundianli.visitbook.notify.Notifier
import com.kundianli.visitbook.util.Fmt
import kotlinx.coroutines.launch

/**
 * Tab1 今日计划
 * 上: 日期切换条(前3天~后7天 + 日历跳转)
 * 中: 所选日期的待拜访计划
 * 下: 逾期跟进任务
 */
@Composable
fun TabToday(onOpenCustomer: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { Db.get(ctx) }

    var day by remember { mutableStateOf(Fmt.dayStart(System.currentTimeMillis())) }
    val todayStart = Fmt.dayStart(System.currentTimeMillis())

    val dayPlans by db.plan().pendingOfDay(Fmt.dayStart(day), Fmt.dayEnd(day))
        .collectAsState(initial = emptyList())
    val overdue by db.plan().overdue(todayStart).collectAsState(initial = emptyList())
    val customers by db.customer().all().collectAsState(initial = emptyList())

    var showPlanEdit by remember { mutableStateOf(false) }
    var editPlan by remember { mutableStateOf<VisitPlan?>(null) }
    var finishPlan by remember { mutableStateOf<VisitPlan?>(null) }
    var toast by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Surface(color = Card, shadowElevation = 1.dp) {
            Column(Modifier.padding(vertical = 8.dp)) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.d(day) + " " + Fmt.week(day), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { day = todayStart }) { Text("今天") }
                    TextButton(onClick = { pickDateTime(ctx, day) { day = Fmt.dayStart(it) } }) { Text("选日期") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (-3..7).forEach { off ->
                        val d = Fmt.addDays(todayStart, off)
                        val sel = Fmt.dayStart(d) == Fmt.dayStart(day)
                        FilterChip(selected = sel, onClick = { day = d }, label = {
                            Text(when (off) { 0 -> "今天"; 1 -> "明天"; -1 -> "昨天"; else -> Fmt.md(d) }, fontSize = 13.sp)
                        })
                    }
                }
            }
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("当日待拜访", dayPlans.size.toString(), Blue, Modifier.weight(1f))
                    StatCard("逾期未完成", overdue.size.toString(), if (overdue.isEmpty()) Ok else Bad, Modifier.weight(1f))
                }
            }

            item { BigButton("＋ 新建拜访计划") { editPlan = null; showPlanEdit = true } }

            item { Section(if (Fmt.isToday(day)) "今日待拜访" else "${Fmt.md(day)} 待拜访") }
            if (dayPlans.isEmpty()) item { Empty("这一天没有待拜访计划") }
            items(dayPlans, key = { "p" + it.id }) { p ->
                PlanCard(p,
                    onCall = { callCustomer(ctx, db, p.customerId) },
                    onOpen = { onOpenCustomer(p.customerId) },
                    onFinish = { finishPlan = p },
                    onEdit = { editPlan = p; showPlanEdit = true },
                    onCancel = {
                        scope.launch {
                            db.plan().update(p.copy(status = VisitPlan.ST_CANCEL))
                            Notifier.cancel(ctx, Notifier.rcPlan(p.id))
                            toast = "已取消该计划"
                        }
                    })
            }

            if (overdue.isNotEmpty()) {
                item { Section("逾期跟进任务（需尽快处理）") }
                items(overdue, key = { "o" + it.id }) { p ->
                    PlanCard(p, overdue = true,
                        onCall = { callCustomer(ctx, db, p.customerId) },
                        onOpen = { onOpenCustomer(p.customerId) },
                        onFinish = { finishPlan = p },
                        onEdit = { editPlan = p; showPlanEdit = true },
                        onCancel = {
                            scope.launch {
                                db.plan().update(p.copy(status = VisitPlan.ST_CANCEL))
                                Notifier.cancel(ctx, Notifier.rcPlan(p.id))
                            }
                        },
                        onDefer = {
                            scope.launch {
                                val nt = Fmt.addDays(System.currentTimeMillis(), 1)
                                db.plan().update(p.copy(planTime = nt))
                                Notifier.cancel(ctx, Notifier.rcPlan(p.id))
                                if (p.remind) Notifier.schedule(ctx, Notifier.rcPlan(p.id), nt,
                                    "拜访提醒：${p.customerName}", "目标：${p.goal}", p.customerId)
                                toast = "已顺延到明天"
                            }
                        })
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (toast.isNotEmpty()) {
        LaunchedEffect(toast) {
            Toast.makeText(ctx, toast, Toast.LENGTH_SHORT).show()
            toast = ""
        }
    }

    if (showPlanEdit) {
        if (customers.isEmpty()) {
            AlertDialog(onDismissRequest = { showPlanEdit = false },
                title = { Text("还没有客户") }, text = { Text("请先到「客户档案」新增客户。") },
                confirmButton = { TextButton(onClick = { showPlanEdit = false }) { Text("知道了") } })
        } else {
            PlanEdit(editPlan, null, customers, { showPlanEdit = false }) { showPlanEdit = false }
        }
    }

    finishPlan?.let { p ->
        val c = customers.firstOrNull { it.id == p.customerId }
        if (c != null) FinishVisit(p, c, { finishPlan = null }) { finishPlan = null }
    }
}

@Composable
private fun StatCard(title: String, num: String, color: Color, mod: Modifier = Modifier) {
    Card(mod, colors = CardDefaults.cardColors(containerColor = Card)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, fontSize = 13.sp, color = Txt2)
            Text(num, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun PlanCard(
    p: VisitPlan, overdue: Boolean = false,
    onCall: () -> Unit, onOpen: () -> Unit, onFinish: () -> Unit,
    onEdit: () -> Unit, onCancel: () -> Unit, onDefer: (() -> Unit)? = null
) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Card)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.customerName, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.clickable { onOpen() })
                Spacer(Modifier.width(8.dp))
                if (overdue) Text("逾期", color = Bad, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(Fmt.dt(p.planTime), fontSize = 13.sp, color = if (overdue) Bad else Txt2)
            }
            Spacer(Modifier.height(4.dp))
            InfoRow("目标", p.goal)
            InfoRow("重点", p.keyPoint)
            Spacer(Modifier.height(8.dp))
            BigButton("✓ 完成拜访并录入", color = Ok) { onFinish() }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = onCall, label = { Text("拨号", fontSize = 13.sp) })
                AssistChip(onClick = onEdit, label = { Text("改期", fontSize = 13.sp) })
                onDefer?.let { AssistChip(onClick = it, label = { Text("顺延1天", fontSize = 13.sp) }) }
                AssistChip(onClick = onCancel, label = { Text("取消", fontSize = 13.sp, color = Txt2) })
            }
        }
    }
}

/** 拨号(仅跳拨号盘, 不自动拨打) */
private fun callCustomer(ctx: Context, db: Db, cid: Long) {
    kotlinx.coroutines.MainScope().launch {
        val phone = db.customer().byId(cid)?.phone ?: ""
        if (phone.isBlank()) Toast.makeText(ctx, "该客户未填电话", Toast.LENGTH_SHORT).show()
        else try { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) } catch (_: Exception) {}
    }
}
