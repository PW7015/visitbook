package com.kundianli.visitbook.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.kundianli.visitbook.data.Db
import com.kundianli.visitbook.notify.Notifier
import com.kundianli.visitbook.util.Csv
import kotlinx.coroutines.launch

/**
 * Tab4 设置备份
 * 通知权限 / 精确闹钟 / 电池优化 / vivo 专项引导 / CSV 导出导入 / 版本
 */
@Composable
fun TabSettings() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { Db.get(ctx) }

    var hasNotif by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= 33)
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasNotif = it }

    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    var batOk by remember { mutableStateOf(pm.isIgnoringBatteryOptimizations(ctx.packageName)) }
    var alarmOk by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        batOk = pm.isIgnoringBatteryOptimizations(ctx.packageName)
        if (Build.VERSION.SDK_INT >= 31) {
            alarmOk = (ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
        }
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val r = Csv.import(ctx, db, uri)
                val now = System.currentTimeMillis()
                db.plan().pendingReminders(now).forEach { p ->
                    Notifier.schedule(
                        ctx, Notifier.rcPlan(p.id), p.planTime,
                        "拜访提醒：" + p.customerName, "目标：" + p.goal, p.customerId
                    )
                }
                msg = "导入成功：客户 " + r.cus + " 条 / 计划 " + r.plan + " 条 / 记录 " + r.rec + " 条"
            } catch (ex: Exception) {
                msg = "导入失败：" + ex.message
            }
            busy = false
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        // ---------- 通知权限 ----------
        SetCard(
            "通知权限",
            if (hasNotif) "已授权" else "未授权",
            if (hasNotif) Ok else Bad,
            "不开启就收不到拜访提醒。"
        ) {
            if (!hasNotif && Build.VERSION.SDK_INT >= 33) {
                Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text("授予通知权限")
                }
            }
            OutlinedButton(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                )
            }) { Text("系统通知设置") }
        }

        // ---------- 精确闹钟（Android 12+）----------
        if (Build.VERSION.SDK_INT >= 31) {
            SetCard(
                "精确闹钟权限",
                if (alarmOk) "已授权" else "未授权",
                if (alarmOk) Ok else Bad,
                "Android 12+ 需要此权限才能准点提醒。"
            ) {
                if (!alarmOk) {
                    Button(onClick = {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        } catch (_: Exception) {}
                    }) { Text("授予精确闹钟权限") }
                }
            }
        }

        // ---------- 电池优化白名单 ----------
        SetCard(
            "电池优化白名单",
            if (batOk) "已加入" else "未加入",
            if (batOk) Ok else Warn,
            "加入后手机休眠时提醒仍能按时触发。"
        ) {
            if (!batOk) {
                Button(onClick = {
                    try {
                        ctx.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                .setData(Uri.parse("package:" + ctx.packageName))
                        )
                    } catch (_: Exception) {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        } catch (_: Exception) {}
                    }
                }) { Text("请求忽略电池优化") }
            }
            OutlinedButton(onClick = {
                batOk = pm.isIgnoringBatteryOptimizations(ctx.packageName)
                Toast.makeText(ctx, if (batOk) "已在白名单" else "仍未加入", Toast.LENGTH_SHORT).show()
            }) { Text("重新检测") }
        }

        // ---------- vivo / OriginOS 专项 ----------
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4E5))) {
            Column(Modifier.padding(14.dp)) {
                Text("vivo / OriginOS 必做设置", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Warn)
                Spacer(Modifier.height(6.dp))
                listOf(
                    "1. 设置 → 电池 → 后台高耗电 → 允许「昆电立拜访本」",
                    "2. 设置 → 通知与状态栏 → 应用通知管理 → 开启全部通知类别",
                    "3. i管家 → 应用管理 → 自启动管理 → 开启本应用",
                    "4. 最近任务界面 → 下拉本应用卡片 → 点击锁定图标",
                    "5. 设置 → 电池 → 更多设置 → 关闭「睡眠模式」(可选)",
                    "6. 设置 → 应用管理 → 本应用 → 耗电管理 → 允许后台运行"
                ).forEach {
                    Text(it, fontSize = 13.sp, color = Txt2, modifier = Modifier.padding(vertical = 2.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        try {
                            ctx.startActivity(
                                Intent().setComponent(
                                    ComponentName(
                                        "com.iqoo.secure",
                                        "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
                                    )
                                )
                            )
                        } catch (_: Exception) {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(Uri.parse("package:" + ctx.packageName))
                            )
                        }
                    }) { Text("自启动管理") }
                    OutlinedButton(onClick = {
                        try {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(Uri.parse("package:" + ctx.packageName))
                            )
                        } catch (_: Exception) {}
                    }) { Text("应用详情页") }
                }
            }
        }

        // ---------- CSV 备份 ----------
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Card)) {
            Column(Modifier.padding(14.dp)) {
                Text("数据备份 (CSV)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                // 逐行 Text，避免多行字符串转义问题
                Text("导出内容：客户档案 + 拜访计划 + 拜访记录。", fontSize = 13.sp, color = Txt2)
                Text("可用 Excel/WPS 打开（UTF-8 BOM 不乱码）。", fontSize = 13.sp, color = Txt2)
                Text("注意：照片存在应用私有目录，CSV 只存路径，不含图片本体。", fontSize = 13.sp, color = Txt2)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val f = Csv.exportToCache(ctx, db)
                                val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                ctx.startActivity(Intent.createChooser(send, "导出备份到…"))
                                msg = "已生成备份，请选择保存位置（微信文件传输助手/网盘/邮件均可）"
                            } catch (ex: Exception) {
                                msg = "导出失败：" + ex.message
                            }
                            busy = false
                        }
                    }) { Text("导出 CSV") }
                    OutlinedButton(enabled = !busy, onClick = {
                        importPicker.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel", "*/*"))
                    }) { Text("导入 CSV") }
                }
                if (busy) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (msg.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(msg, fontSize = 13.sp, color = Blue)
                }
                Spacer(Modifier.height(6.dp))
                Text("导入规则：按记录 id 覆盖更新，不会重复堆叠；建议先导出再导入。", fontSize = 12.sp, color = Txt2)
            }
        }

        // ---------- 关于 ----------
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Card)) {
            Column(Modifier.padding(14.dp)) {
                Text("关于", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("昆电立拜访本  v1.0.0", fontSize = 14.sp)
                Text("数据存储：本机 Room 数据库", fontSize = 13.sp, color = Txt2)
                Text("无网络请求 · 无广告 · 不采集定位", fontSize = 13.sp, color = Txt2)
                Text("卸载应用会清空数据，请定期导出 CSV 备份。", fontSize = 13.sp, color = Warn)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SetCard(
    title: String,
    status: String,
    color: Color,
    desc: String,
    actions: @Composable ColumnScope.() -> Unit
) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Card)) {
        Column(Modifier.padding(14.dp)) {
            Row {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Text(status, color = color, fontSize = 13.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(desc, fontSize = 13.sp, color = Txt2)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) { actions() }
        }
    }
}
