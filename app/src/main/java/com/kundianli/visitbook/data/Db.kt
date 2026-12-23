package com.kundianli.visitbook.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Room 数据库单例 */
@Database(
    entities = [Customer::class, VisitPlan::class, VisitRecord::class],
    version = 1,
    exportSchema = false
)
abstract class Db : RoomDatabase() {
    abstract fun customer(): CustomerDao
    abstract fun plan(): PlanDao
    abstract fun record(): RecordDao

    companion object {
        @Volatile private var ins: Db? = null
        fun get(ctx: Context): Db = ins ?: synchronized(this) {
            Room.databaseBuilder(ctx.applicationContext, Db::class.java, "visitbook.db")
                .build().also { ins = it }
        }
    }
}
