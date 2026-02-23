package com.example.billspiliter.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Trip::class, Member::class, Expense::class, ExpenseParticipant::class],
    version = 9,              // ✅ Updated to version 9
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun tripDao(): TripDao
    abstract fun memberDao(): MemberDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseParticipantDao(): ExpenseParticipantDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration 2 -> 3
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN shareCode TEXT")
            }
        }

        // Migration 3 -> 4
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS expenses_new (
                        expenseId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        amount REAL NOT NULL,
                        description TEXT NOT NULL,
                        tripId INTEGER NOT NULL,
                        paidById INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(tripId) REFERENCES trips(tripId) ON DELETE CASCADE,
                        FOREIGN KEY(paidById) REFERENCES members(memberId) ON DELETE CASCADE
                    )
                """.trimIndent())

                try {
                    db.execSQL("""
                        INSERT INTO expenses_new (expenseId, amount, description, tripId, paidById, createdAt)
                        SELECT expenseId, amount, description, tripId, paidById, 0 FROM expenses
                    """.trimIndent())
                    db.execSQL("DROP TABLE expenses")
                } catch (_: Exception) { }

                db.execSQL("ALTER TABLE expenses_new RENAME TO expenses")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_tripId ON expenses(tripId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_paidById ON expenses(paidById)")
            }
        }

        // Migration 4 -> 5
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) { /* no-op */ }
        }

        // Migration 5 -> 6
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expenses ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Migration 6 -> 7
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Migration 7 -> 8
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN membersCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Migration 8 -> 9
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add any future changes here if needed
                // For now, nothing extra
            }
        }

        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "trip-database"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    // Optional: uncomment for dev to reset DB if migrations still fail
                    //.fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
