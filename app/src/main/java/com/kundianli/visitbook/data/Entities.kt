package com.kundianli.visitbook.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * ============================================================
 *  三张表: 客户档案 / 拜访计划 / 拜访记录
 *  全部存本地 Room, 卸载应用即清除, 请用"设置备份"定期导出 CSV
 * ============================================================
 */

/** 客户档案 */
@Entity(tableName = "customer")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                 // 客户名称(必填)
    val address: String = "",         // 地址
    val area: String = "",            // 片区(下拉预设, 可自定义)
    val contact: String = "",         // 对接人
    val phone: String = "",           // 电话
    val type: String = "五金店",       // 五金店 / 装饰公司 / 意向
    val level: String = "B",          // A / B / C
    val mainBiz: String = "",         // 主营情况
    val debtNote: String = "",        // 欠款备注
    val displayNote: String = "",     // 门店陈列备注
    val tags: String = "",            // 自定义标签, 逗号分隔
    val photos: String = "",          // 门店图片, 多个用 | 分隔(本地副本路径)
    val createdAt: Long = System.currentTimeMillis()
)

/** 拜访计划(未完成的任务) */
@Entity(tableName = "plan")
data class VisitPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerName: String = "",    // 冗余名称, 列表直接显示免联表
    val planTime: Long,               // 计划上门时间
    val goal: String = "",            // 拜访目标(下拉+补充)
    val keyPoint: String = "",        // 预设上门重点
    val status: String = ST_PENDING,  // 待拜访 / 已完成 / 已取消
    val remind: Boolean = true,       // 是否推送通知
    val recordId: Long = 0,           // 完成后关联的记录ID
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val ST_PENDING = "待拜访"
        const val ST_DONE = "已完成"
        const val ST_CANCEL = "已取消"
    }
}

/** 拜访记录(台账流水) */
@Entity(tableName = "record")
data class VisitRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long = 0,             // 来源计划, 0=临时拜访
    val customerId: Long,
    val customerName: String = "",
    val visitTime: Long,              // 实际拜访时间
    val problem: String = "",         // 客户问题分类
    val competitor: String = "",      // 竞品情况
    val agreement: String = "",       // 达成约定
    val result: String = "推进中",     // 拜访结果
    val note: String = "",            // 补充说明
    val photos: String = "",          // 现场照片, | 分隔
    val nextTime: Long = 0,           // 后续跟进时间, 0=无
    val nextGoal: String = "",        // 下次跟进目标
    val createdAt: Long = System.currentTimeMillis()
)
