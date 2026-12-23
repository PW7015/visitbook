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
import kotlinx.coroutines.launch

/**
 * 新建 / 编辑拜访计划
 * @param presetCustomer 从客户卡片进入时预选的客户
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEdit(src: VisitPlan?, presetCustomer: Customer?, customers: List<Customer>,
             onDismiss: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { Db.get(ctx) }

    var cust by remember { mutableStateOf(presetCustomer ?: customers.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(src?.planTime ?: (System.currentTimeMillis() + 3600_000)) }
    var goal by remember { mutableStateOf(src?.goal ?: Dict.goal.first()) }
    var goalNote by remember { mutableStateOf("") }
    var point by remember { mutableStateOf(src?.keyPoint ?: Dict.keyPoint.first()) }
    var pointNote by remember { mutableStateOf("") }
    var remind by remember { mutableStateOf(src?.remind ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (src == null) "新建拜访计划" else "编辑计划") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded, { expanded = it }) {
                    OutlinedTextField(
                        value = cust?.name ?: "请选择客户", onValueChange = {}, readOnly = true,
                        label = { Text("客户") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded, { expanded = false }) {
                        customers.forEach { c ->
                            DropdownMenuItem(text = { Text("${c.name}  [${c.level}] ${c.area}") },
                                onClick = { cust = c; expanded = false })
                        }
                    }
                }
                TimeButton("计划上门", time) { time = it }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1小时后" to 1, "3小时后" to 3, "明天此时" to 24).forEach { (t, h) ->
                        AssistChip(onClick = { time = System.currentTimeMillis() + h * 3600_000L },
                            label = { Text(t, fontSize = 13.sp) })
                    }
                }
                Chips("拜访目标", Dict.goal, goal) { goal = it }
                if (goal == "其他") Field(goalNote, "目标补充") { goalNote = it }
                Chips("上门重点", Dict.keyPoint, point) { point = it }
                if (point == "其他") Field(pointNote, "重点补充") { pointNote = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(remind, { remind = it })
                    Text("到点推送通知提醒", fontSize = 15.sp)
                }
                Text("提示：vivo 需在设置里允许后台高耗电与自启动，否则可能延迟。",
                    fontSize = 12.sp, color = Txt2)
            }
        },
        confirmButton = {
            TextButton(enabled = cust != null, onClick = {
                val c = cust!!
                val g = if (goal == "其他" && goalNote.isNotBlank()) goalNote.trim() else goal
                val k = if (point == "其他" && pointNote.isNotBlank()) pointNote.trim() else point
                scope.launch {
                    val p = VisitPlan(
                        id = src?.id ?: 0, customerId = c.id, customerName = c.name,
                        planTime = time, goal = g, keyPoint = k,
                        status = src?.status ?: VisitPlan.ST_PENDING, remind = remind,
                        recordId = src?.recordId ?: 0,
                        createdAt = src?.createdAt ?: System.currentTimeMillis()
                    )
                    val id = if (p.id == 0L) db.plan().insert(p) else { db.plan().update(p); p.id }
                    Notifier.cancel(ctx, Notifier.rcPlan(id))
                    if (remind && p.status == VisitPlan.ST_PENDING) {
                        Notifier.schedule(ctx, Notifier.rcPlan(id), time,
                            "拜访提醒：${c.name}", "目标：$g｜重点：$k", c.id)
                    }
                    onSaved()
                }
            }) { Text("保存", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
