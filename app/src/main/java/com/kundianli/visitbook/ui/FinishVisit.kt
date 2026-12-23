package com.kundianli.visitbook.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.launch

/**
 * 完成拜访 -> 录入拜访记录
 * 实际时间 / 问题分类 / 竞品 / 约定 / 结果 / 现场照片 / 下次跟进
 * 保存后: 计划标记已完成 + 自动生成下次跟进计划与提醒
 * @param plan null 表示临时拜访(无计划)
 */
@Composable
fun FinishVisit(plan: VisitPlan?, customer: Customer, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { Db.get(ctx) }

    var time by remember { mutableStateOf(System.currentTimeMillis()) }
    var problem by remember { mutableStateOf(Dict.problem.first()) }
    var problemNote by remember { mutableStateOf("") }
    var competitor by remember { mutableStateOf("") }
    var agreement by remember { mutableStateOf("") }
    var result by remember { mutableStateOf(Dict.result[1]) }
    var note by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf(emptyList<String>()) }

    var nextDays by remember { mutableIntStateOf(7) }
    var nextTime by remember { mutableStateOf(Fmt.addDays(System.currentTimeMillis(), 7)) }
    var nextGoal by remember { mutableStateOf(plan?.goal ?: Dict.goal.first()) }
    var autoNext by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("完成拜访 · ${customer.name}", fontSize = 17.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeButton("实际拜访", time) { time = it }
                Chips("问题分类", Dict.problem, problem) { problem = it }
                if (problem == "其他") Field(problemNote, "问题补充") { problemNote = it }
                Field(competitor, "竞品情况(品牌/价格/活动)", lines = 2) { competitor = it }
                Field(agreement, "达成约定", lines = 2) { agreement = it }
                Chips("拜访结果", Dict.result, result) { result = it }
                Field(note, "补充说明", lines = 2) { note = it }

                Section("现场照片")
                PhotoPicker(photos) { photos = it }

                Section("后续跟进")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(autoNext, { autoNext = it })
                    Text("自动生成下次跟进提醒", fontSize = 15.sp)
                }
                if (autoNext) {
                    Chips("间隔天数", Dict.nextDays.filter { it > 0 }.map { "${it}天后" }, "${nextDays}天后") { s ->
                        nextDays = s.removeSuffix("天后").toInt()
                        nextTime = Fmt.addDays(time, nextDays)
                    }
                    TimeButton("跟进时间", nextTime) { nextTime = it }
                    Chips("跟进目标", Dict.goal, nextGoal) { nextGoal = it }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    val pb = if (problem == "其他" && problemNote.isNotBlank()) problemNote.trim() else problem
                    val rec = VisitRecord(
                        planId = plan?.id ?: 0, customerId = customer.id, customerName = customer.name,
                        visitTime = time, problem = pb, competitor = competitor.trim(),
                        agreement = agreement.trim(), result = result, note = note.trim(),
                        photos = Fmt.joinPaths(photos),
                        nextTime = if (autoNext) nextTime else 0,
                        nextGoal = if (autoNext) nextGoal else ""
                    )
                    val rid = db.record().insert(rec)

                    plan?.let {
                        db.plan().update(it.copy(status = VisitPlan.ST_DONE, recordId = rid))
                        Notifier.cancel(ctx, Notifier.rcPlan(it.id))
                    }
                    if (autoNext && nextTime > System.currentTimeMillis()) {
                        val np = VisitPlan(
                            customerId = customer.id, customerName = customer.name,
                            planTime = nextTime, goal = nextGoal,
                            keyPoint = "上次约定：" + agreement.trim().ifBlank { "见上次记录" },
                            remind = true
                        )
                        val nid = db.plan().insert(np)
                        Notifier.schedule(ctx, Notifier.rcPlan(nid), nextTime,
                            "跟进提醒：${customer.name}", "目标：$nextGoal", customer.id)
                    }
                    onSaved()
                }
            }) { Text("保存记录", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
