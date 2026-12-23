package com.kundianli.visitbook.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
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
import com.kundianli.visitbook.util.Fmt
import com.kundianli.visitbook.util.Pics
import kotlinx.coroutines.launch

/**
 * Tab2 客户档案库
 * 搜索(名称/对接人/电话/地址/标签/主营) + 类型/等级/片区筛选
 */
@Composable
fun TabCustomers(focusCustomerId: Long?, onFocusHandled: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { Db.get(ctx) }
    val all by db.customer().all().collectAsState(initial = emptyList())

    var kw by remember { mutableStateOf("") }
    var fType by remember { mutableStateOf("全部") }
    var fLevel by remember { mutableStateOf("全部") }
    var fArea by remember { mutableStateOf("全部") }

    var showEdit by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Customer?>(null) }
    var delTarget by remember { mutableStateOf<Customer?>(null) }
    var detail by remember { mutableStateOf<Customer?>(null) }
    var planFor by remember { mutableStateOf<Customer?>(null) }
    var visitFor by remember { mutableStateOf<Customer?>(null) }

    // 通知点击进入 -> 定位到该客户
    LaunchedEffect(focusCustomerId, all.size) {
        if (focusCustomerId != null && focusCustomerId > 0) {
            all.firstOrNull { it.id == focusCustomerId }?.let { detail = it }
            onFocusHandled()
        }
    }

    val areas = remember(all) { listOf("全部") + all.map { it.area }.filter { it.isNotBlank() }.distinct() }

    val filtered = remember(all, kw, fType, fLevel, fArea) {
        all.filter { c ->
            val hit = kw.isBlank() || listOf(c.name, c.contact, c.phone, c.address, c.tags, c.mainBiz)
                .any { it.contains(kw.trim(), ignoreCase = true) }
            hit && (fType == "全部" || c.type == fType) &&
                   (fLevel == "全部" || c.level == fLevel) &&
                   (fArea == "全部" || c.area == fArea)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Surface(color = Card, shadowElevation = 1.dp) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = kw, onValueChange = { kw = it },
                    placeholder = { Text("搜索 名称/对接人/电话/地址/标签", fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    trailingIcon = { if (kw.isNotEmpty()) TextButton(onClick = { kw = "" }) { Text("清") } })
                Chips("类型", listOf("全部") + Dict.customType, fType) { fType = it }
                Chips("等级", listOf("全部") + Dict.level, fLevel) { fLevel = it }
                Chips("片区", areas, fArea) { fArea = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("共 ${filtered.size} 家 / 总 ${all.size} 家", fontSize = 13.sp, color = Txt2)
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { editing = null; showEdit = true }) { Text("＋ 新增客户") }
                }
            }
        }

        if (filtered.isEmpty()) Empty("没有匹配的客户") else LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().clickable { detail = c },
                    colors = CardDefaults.cardColors(containerColor = Card)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Spacer(Modifier.width(6.dp)); LevelTag(c.level)
                            Spacer(Modifier.width(6.dp))
                            Text(c.type, fontSize = 12.sp, color = Txt2)
                            Spacer(Modifier.weight(1f))
                            if (c.area.isNotBlank()) Text(c.area, fontSize = 12.sp, color = Blue)
                        }
                        Spacer(Modifier.height(4.dp))
                        InfoRow("对接人", c.contact + if (c.phone.isNotBlank()) "  ${c.phone}" else "")
                        InfoRow("地址", c.address)
                        InfoRow("主营", c.mainBiz)
                        if (c.debtNote.isNotBlank()) Text("欠款：${c.debtNote}", fontSize = 13.sp, color = Bad)
                        if (c.tags.isNotBlank()) Text("标签：${c.tags}", fontSize = 12.sp, color = Txt2)
                        PhotoStrip(c.photos)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(onClick = { planFor = c }, label = { Text("建计划", fontSize = 13.sp) })
                            AssistChip(onClick = { visitFor = c }, label = { Text("记拜访", fontSize = 13.sp) })
                            if (c.phone.isNotBlank()) AssistChip(onClick = {
                                try { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}"))) } catch (_: Exception) {}
                            }, label = { Text("拨号", fontSize = 13.sp) })
                            AssistChip(onClick = { editing = c; showEdit = true }, label = { Text("编辑", fontSize = 13.sp) })
                            AssistChip(onClick = { delTarget = c }, label = { Text("删除", fontSize = 13.sp, color = Bad) })
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    detail?.let { c ->
        val plans by db.plan().byCustomer(c.id).collectAsState(initial = emptyList())
        val records by db.record().byCustomer(c.id).collectAsState(initial = emptyList())
        AlertDialog(onDismissRequest = { detail = null },
            title = { Text(c.name) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    InfoRow("类型", c.type); InfoRow("等级", c.level); InfoRow("片区", c.area)
                    InfoRow("地址", c.address); InfoRow("对接人", c.contact); InfoRow("电话", c.phone)
                    InfoRow("主营", c.mainBiz); InfoRow("欠款", c.debtNote)
                    InfoRow("陈列", c.displayNote); InfoRow("标签", c.tags)
                    PhotoStrip(c.photos)
                    Section("拜访计划 (${plans.size})")
                    plans.take(8).forEach {
                        Text("${Fmt.dt(it.planTime)}  ${it.status}  ${it.goal}", fontSize = 13.sp, color = Txt2)
                    }
                    Section("拜访记录 (${records.size})")
                    records.take(8).forEach {
                        Text("${Fmt.dt(it.visitTime)}  ${it.result}  ${it.problem}", fontSize = 13.sp, color = Txt2)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detail = null }) { Text("关闭") } })
    }

    if (showEdit) CustomerEdit(editing, { showEdit = false }) { c ->
        scope.launch { if (c.id == 0L) db.customer().insert(c) else db.customer().update(c) }
        showEdit = false
    }

    delTarget?.let { c ->
        AlertDialog(onDismissRequest = { delTarget = null }, title = { Text("删除客户") },
            text = { Text("确定删除「${c.name}」？该客户的计划与历史记录仍保留在台账中。") },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    Fmt.splitPaths(c.photos).forEach { Pics.delete(it) }
                    db.customer().delete(c)
                }; delTarget = null
            }) { Text("删除", color = Bad) } },
            dismissButton = { TextButton(onClick = { delTarget = null }) { Text("取消") } })
    }

    planFor?.let { c -> PlanEdit(null, c, listOf(c), { planFor = null }) { planFor = null } }
    visitFor?.let { c -> FinishVisit(null, c, { visitFor = null }) { visitFor = null } }
}
