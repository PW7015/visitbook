package com.kundianli.visitbook.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kundianli.visitbook.data.Customer
import com.kundianli.visitbook.data.Dict
import com.kundianli.visitbook.util.Fmt

/**
 * 客户新增 / 编辑对话框
 * @param src null = 新增
 */
@Composable
fun CustomerEdit(src: Customer?, onDismiss: () -> Unit, onSave: (Customer) -> Unit) {
    var name by remember { mutableStateOf(src?.name ?: "") }
    var addr by remember { mutableStateOf(src?.address ?: "") }
    var area by remember { mutableStateOf(src?.area ?: Dict.area.first()) }
    var contact by remember { mutableStateOf(src?.contact ?: "") }
    var phone by remember { mutableStateOf(src?.phone ?: "") }
    var type by remember { mutableStateOf(src?.type ?: Dict.customType.first()) }
    var level by remember { mutableStateOf(src?.level ?: "B") }
    var biz by remember { mutableStateOf(src?.mainBiz ?: "") }
    var debt by remember { mutableStateOf(src?.debtNote ?: "") }
    var display by remember { mutableStateOf(src?.displayNote ?: "") }
    // 标签在库里用逗号存, 界面用列表
    var tags by remember {
        mutableStateOf((src?.tags ?: "").split(",").filter { it.isNotBlank() })
    }
    var tagInput by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf(Fmt.splitPaths(src?.photos ?: "")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (src == null) "新增客户" else "编辑客户") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(name, "客户名称 *", onChange = { name = it })
                Chips("客户类型", Dict.customType, type) { type = it }
                Chips("客户等级", Dict.level, level) { level = it }
                Chips("片区", Dict.area, area) { area = it }
                Field(addr, "地址", onChange = { addr = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(contact, "对接人", Modifier.weight(1f)) { contact = it }
                    Field(phone, "电话", Modifier.weight(1f)) { phone = it }
                }
                Field(biz, "主营情况", lines = 2) { biz = it }
                Field(debt, "欠款备注", lines = 2) { debt = it }
                Field(display, "门店陈列备注", lines = 2) { display = it }

                Section("自定义标签")
                MultiChips("", Dict.tagPool, tags) { tags = it }
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Field(tagInput, "自定义标签", Modifier.weight(1f)) { tagInput = it }
                    TextButton(onClick = {
                        if (tagInput.isNotBlank()) { tags = tags + tagInput.trim(); tagInput = "" }
                    }) { Text("添加") }
                }

                Section("门店图片")
                PhotoPicker(photos) { photos = it }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave(Customer(
                    id = src?.id ?: 0, name = name.trim(), address = addr.trim(), area = area,
                    contact = contact.trim(), phone = phone.trim(), type = type, level = level,
                    mainBiz = biz.trim(), debtNote = debt.trim(), displayNote = display.trim(),
                    tags = tags.joinToString(","), photos = Fmt.joinPaths(photos),
                    createdAt = src?.createdAt ?: System.currentTimeMillis()
                ))
            }) { Text("保存", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
