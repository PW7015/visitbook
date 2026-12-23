package com.kundianli.visitbook.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/* 数据访问对象: Flow 返回可观察列表, 数据变化界面自动刷新 */

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customer ORDER BY level ASC, name ASC")
    fun all(): Flow<List<Customer>>

    @Query("SELECT * FROM customer WHERE id = :id")
    suspend fun byId(id: Long): Customer?

    @Insert suspend fun insert(c: Customer): Long
    @Update suspend fun update(c: Customer)
    @Delete suspend fun delete(c: Customer)

    @Query("SELECT * FROM customer") suspend fun allOnce(): List<Customer>
    @Query("DELETE FROM customer") suspend fun clear()
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM plan ORDER BY planTime ASC")
    fun all(): Flow<List<VisitPlan>>

    /** 某天的待拜访计划 */
    @Query("SELECT * FROM plan WHERE status='待拜访' AND planTime BETWEEN :s AND :e ORDER BY planTime ASC")
    fun pendingOfDay(s: Long, e: Long): Flow<List<VisitPlan>>

    /** 逾期: 计划时间早于今天0点且仍待拜访 */
    @Query("SELECT * FROM plan WHERE status='待拜访' AND planTime < :todayStart ORDER BY planTime ASC")
    fun overdue(todayStart: Long): Flow<List<VisitPlan>>

    @Query("SELECT * FROM plan WHERE customerId=:cid ORDER BY planTime DESC")
    fun byCustomer(cid: Long): Flow<List<VisitPlan>>

    @Query("SELECT * FROM plan WHERE id=:id") suspend fun byId(id: Long): VisitPlan?

    @Insert suspend fun insert(p: VisitPlan): Long
    @Update suspend fun update(p: VisitPlan)
    @Delete suspend fun delete(p: VisitPlan)

    @Query("SELECT * FROM plan WHERE status='待拜访' AND remind=1 AND planTime>:now")
    suspend fun pendingReminders(now: Long): List<VisitPlan>

    @Query("SELECT * FROM plan") suspend fun allOnce(): List<VisitPlan>
    @Query("DELETE FROM plan") suspend fun clear()
}

@Dao
interface RecordDao {
    @Query("SELECT * FROM record ORDER BY visitTime DESC")
    fun all(): Flow<List<VisitRecord>>

    @Query("SELECT * FROM record WHERE visitTime BETWEEN :s AND :e ORDER BY visitTime DESC")
    fun between(s: Long, e: Long): Flow<List<VisitRecord>>

    @Query("SELECT * FROM record WHERE customerId=:cid ORDER BY visitTime DESC")
    fun byCustomer(cid: Long): Flow<List<VisitRecord>>

    @Query("SELECT * FROM record WHERE customerId=:cid AND visitTime BETWEEN :s AND :e ORDER BY visitTime DESC")
    fun byCustomerBetween(cid: Long, s: Long, e: Long): Flow<List<VisitRecord>>

    @Query("SELECT * FROM record WHERE id=:id") suspend fun byId(id: Long): VisitRecord?

    @Insert suspend fun insert(r: VisitRecord): Long
    @Update suspend fun update(r: VisitRecord)
    @Delete suspend fun delete(r: VisitRecord)

    @Query("SELECT * FROM record") suspend fun allOnce(): List<VisitRecord>
    @Query("DELETE FROM record") suspend fun clear()
}
