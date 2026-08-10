package com.kosh.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 2,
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
    }
}

/** Schema migrations, kept out of the annotated class for Room/KSP friendliness. */
object KoshMigrations {
    /** v1 → v2: pot links on transactions, auto-add for recurring charges. */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN budgetId INTEGER")
            db.execSQL("ALTER TABLE recurring_charges ADD COLUMN autoAdd INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE recurring_charges ADD COLUMN accountId INTEGER")
        }
    }
}

/** Database factory. */
object KoshDatabaseFactory {
    fun build(context: Context): KoshDatabase =
        Room.databaseBuilder(context, KoshDatabase::class.java, KoshDatabase.NAME)
            .addMigrations(KoshMigrations.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()
}
