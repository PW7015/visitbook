package com.kundianli.visitbook

/*
 * ============================================================
 *  昆电立拜访本 · 入口 Activity
 * ------------------------------------------------------------
 *  【云端打包 APK（推荐，本机零安装）】
 *  1. 整个项目文件夹上传到 GitHub 仓库
 *  2. 仓库 -> Actions -> 编译APK -> Run workflow
 *  3. 等 8-15 分钟, 页面底部 Artifacts 下载 APK
 *  4. 传手机安装(允许未知来源)
 *
 *  【本地打包（需 Android Studio Meerkat 2024.3+）】
 *  File -> Open -> 等 Sync -> Build -> Build APK(s)
 *
 *  【vivo / OriginOS 安装后必做】
 *  设置→电池→后台高耗电→允许 ; i管家→自启动→开启 ;
 *  最近任务下拉卡片→锁定 ; 通知管理→全部开启
 * ============================================================
 */

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kundianli.visitbook.notify.Notifier
import com.kundianli.visitbook.ui.*

class MainActivity : ComponentActivity() {

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) Toast.makeText(this, "未授予通知权限，将无法收到拜访提醒", Toast.LENGTH_LONG).show()
    }

    private var focusCustomer by mutableStateOf<Long?>(null)
    private var tab by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.initChannels(this)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        handleIntent(intent)

        setContent {
            AppTheme {
                Scaffold(
                    topBar = { Bar(titles[tab]) },
                    bottomBar = {
                        NavigationBar(containerColor = Color.White) {
                            titles.forEachIndexed { i, t ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    icon = { Text(icons[i], fontSize = 20.sp) },
                                    label = { Text(t, fontSize = 12.sp,
                                        fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedTextColor = Blue, indicatorColor = BlueSoft)
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        when (tab) {
                            0 -> TabToday(onOpenCustomer = { focusCustomer = it; tab = 1 })
                            1 -> TabCustomers(focusCustomer) { focusCustomer = null }
                            2 -> TabLedger()
                            else -> TabSettings()
                        }
                    }
                }
            }
        }
    }

    private fun handleIntent(i: Intent?) {
        val cid = i?.getLongExtra("open_customer", 0L) ?: 0L
        if (cid > 0) { focusCustomer = cid; tab = 1 }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    companion object {
        private val titles = listOf("今日计划", "客户档案", "拜访台账", "设置备份")
        private val icons = listOf("📅", "👥", "📒", "⚙️")
    }
}
