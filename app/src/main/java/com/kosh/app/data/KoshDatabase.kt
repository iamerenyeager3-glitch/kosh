package com.kosh.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Account::class,
        Transaction::class,
        RecurringCharge::class,
        Budget::class,
        CategoryRule::class,
        NetWorthSnapshot::class,
        Setting::class,
        MonthlyPlan::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KoshDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun recurringDao(): RecurringDao
    abstract fun budgetDao(): BudgetDao
    abstract fun ruleDao(): CategoryRuleDao
    abstract fun snapshotDao(): SnapshotDao
    abstract fun settingDao(): SettingDao
    abstract fun planDao(): PlanDao

    companion object {
        const val NAME = "kosh.db"

        fun build(context: Context): KoshDatabase =
            Room.databaseBuilder(context, KoshDatabase::class.java, NAME)
                .fallbackToDestructiveMigration()
                .build()
    }
}
