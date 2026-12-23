package com.kundianli.visitbook.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kundianli.visitbook.util.Fmt
import com.kundianli.visitbook.util.Pics
import java.util.Calendar

/* ============================================================
 *  公共 UI 组件: 全部"点选优先", 减少外勤打字
 * ============================================================ */

/** 顶部栏 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Bar(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 19.sp) },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue, titleContentColor = Color.White)
    )
}

/** 一排可横向滚动的单选筹码(替代下拉, 单手好点) */
@Composable
fun Chips(label: String, options: List<String>, value: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) Text(label, fontSize = 13.sp, color = Txt2)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o ->
                FilterChip(selected = value == o, onClick = { onPick(o) }, label = { Text(o, fontSize = 14.sp) })
            }
        }
    }
}

/** 多选标签筹码 */
@Composable
fun MultiChips(label: String, options: List<String>, selected: List<String>, onChange: (List<String>) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) Text(label, fontSize = 13.sp, color = Txt2)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o ->
                val on = selected.contains(o)
                FilterChip(selected = on, onClick = {
                    onChange(if (on) selected - o else selected + o)
                }, label = { Text(o, fontSize = 14.sp) })
            }
        }
    }
}

/** 日期时间选择按钮 */
@Composable
fun TimeButton(label: String, time: Long, modifier: Modifier = Modifier, onChange: (Long) -> Unit) {
    val ctx = LocalContext.current
    OutlinedButton(onClick = { pickDateTime(ctx, time, onChange) }, modifier = modifier.fillMaxWidth()) {
        Text("$label：${Fmt.dt(time)}", fontSize = 15.sp)
    }
}

/** 仅日期选择按钮 */
@Composable
fun DateButton(label: String, time: Long, modifier: Modifier = Modifier, onChange: (Long) -> Unit) {
    val ctx = LocalContext.current
    OutlinedButton(onClick = {
        val c = Calendar.getInstance().apply { timeInMillis = time }
        DatePickerDialog(ctx, { _, y, m, d ->
            val n = Calendar.getInstance().apply { timeInMillis = time; set(y, m, d) }
            onChange(n.timeInMillis)
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }, modifier = modifier.fillMaxWidth()) { Text("$label：${Fmt.d(time)}", fontSize = 15.sp) }
}

/** 系统日期+时间两级对话框 */
fun pickDateTime(ctx: Context, current: Long, onDone: (Long) -> Unit) {
    val c = Calendar.getInstance().apply {
        timeInMillis = if (current > 0) current else System.currentTimeMillis()
    }
    DatePickerDialog(ctx, { _, y, m, d ->
        c.set(y, m, d)
        TimePickerDialog(ctx, { _, h, mi ->
            c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, mi); c.set(Calendar.SECOND, 0)
            onDone(c.timeInMillis)
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
}

/** 表单输入框 */
@Composable
fun Field(value: String, label: String, modifier: Modifier = Modifier, lines: Int = 1, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label, fontSize = 14.sp) },
        modifier = modifier.fillMaxWidth(),
        singleLine = lines == 1, minLines = lines, maxLines = if (lines == 1) 1 else 6,
        textStyle = TextStyle(fontSize = 16.sp)
    )
}

/** 区块标题 */
@Composable
fun Section(text: String) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Blue,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
}

/** 空状态 */
@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
        Text(text, color = Txt2, fontSize = 15.sp)
    }
}

/** 客户等级徽标 */
@Composable
fun LevelTag(level: String) {
    val c = when (level) { "A" -> Ok; "C" -> Warn; else -> Blue }
    Box(Modifier.clip(RoundedCornerShape(4.dp)).background(c.copy(alpha = 0.12f))
        .padding(horizontal = 6.dp, vertical = 2.dp)) {
        Text(level, color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** 通用信息行 */
@Composable
fun InfoRow(k: String, v: String) {
    if (v.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        Text(k, fontSize = 13.sp, color = Txt2, modifier = Modifier.width(72.dp))
        Text(v, fontSize = 14.sp, color = Txt)
    }
}

/* ------------------------------------------------------------
 *  图片选择 + 预览网格
 *  选中后立即复制到私有目录, 返回 file:// 路径列表
 * ------------------------------------------------------------ */
@Composable
fun PhotoPicker(paths: List<String>, max: Int = 6, onChange: (List<String>) -> Unit) {
    val ctx = LocalContext.current
    var viewer by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val added = uris.mapNotNull { Pics.copyIn(ctx, it) }
            onChange((paths + added).take(max))
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { launcher.launch(arrayOf("image/*")) }) {
                Text("＋ 添加照片 (${paths.size}/$max)", fontSize = 14.sp)
            }
            if (paths.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { paths.forEach { Pics.delete(it) }; onChange(emptyList()) }) {
                    Text("清空", color = Bad, fontSize = 14.sp)
                }
            }
        }
        if (paths.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                paths.forEach { p ->
                    Box {
                        AsyncImage(model = p, contentDescription = null,
                            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(8.dp))
                                .clickable { viewer = p },
                            contentScale = ContentScale.Crop)
                        Box(Modifier.align(Alignment.TopEnd).size(22.dp)
                            .clip(RoundedCornerShape(11.dp)).background(Color(0x99000000))
                            .clickable { Pics.delete(p); onChange(paths - p) }, Alignment.Center) {
                            Text("×", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    viewer?.let { p ->
        AlertDialog(onDismissRequest = { viewer = null },
            confirmButton = { TextButton(onClick = { viewer = null }) { Text("关闭") } },
            text = {
                AsyncImage(model = p, contentDescription = null,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    contentScale = ContentScale.Fit)
            })
    }
}

/** 只读照片条 */
@Composable
fun PhotoStrip(raw: String) {
    val list = Fmt.splitPaths(raw)
    if (list.isEmpty()) return
    var viewer by remember { mutableStateOf<String?>(null) }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        list.forEach { p ->
            AsyncImage(model = p, contentDescription = null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(6.dp)).clickable { viewer = p },
                contentScale = ContentScale.Crop)
        }
    }
    viewer?.let { p ->
        AlertDialog(onDismissRequest = { viewer = null },
            confirmButton = { TextButton(onClick = { viewer = null }) { Text("关闭") } },
            text = { AsyncImage(model = p, contentDescription = null,
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), contentScale = ContentScale.Fit) })
    }
}

/** 底部大按钮(单手拇指区) */
@Composable
fun BigButton(text: String, enabled: Boolean = true, color: Color = Blue, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}
