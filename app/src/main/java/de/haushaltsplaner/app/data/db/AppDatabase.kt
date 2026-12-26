package de.haushaltsplaner.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        RecurringRuleEntity::class,
        TransactionEntity::class,
        AppSettingsEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun recurringRuleDao(): RecurringRuleDao
    abstract fun transactionDao(): TransactionDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE recurring_rules ADD COLUMN customIntervalCount INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE recurring_rules ADD COLUMN customIntervalUnit TEXT NOT NULL DEFAULT 'MONTHS'"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN isManuallyEdited INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE categories ADD COLUMN isFuelCategory INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE categories SET isFuelCategory = 1 WHERE LOWER(name) = 'tanken' OR iconKey = 'local_gas_station'"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN fuelType TEXT DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN fuelQuantityHundredths INTEGER DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN odometerKm INTEGER DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN isFullTank INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN tripDistanceTenthsKm INTEGER DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN missedPreviousRefuel INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "haushaltsplaner.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
