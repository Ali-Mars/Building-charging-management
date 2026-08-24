package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.BuildingDao
import com.example.data.models.ActivityLogEntity
import com.example.data.models.BankSmsEntity
import com.example.data.models.BuildingSettingsEntity
import com.example.data.models.DefaultBuildingData
import com.example.data.models.DefaultExpensesData
import com.example.data.models.ExpenseEntity
import com.example.data.models.PeriodArchiveEntity
import com.example.data.models.PaymentTransactionEntity
import com.example.data.models.UnitEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UnitEntity::class,
        ExpenseEntity::class,
        BuildingSettingsEntity::class,
        PaymentTransactionEntity::class,
        PeriodArchiveEntity::class,
        BankSmsEntity::class,
        ActivityLogEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class BuildingDatabase : RoomDatabase() {

    abstract fun buildingDao(): BuildingDao

    companion object {
        @Volatile
        private var INSTANCE: BuildingDatabase? = null

        fun getInstance(context: Context): BuildingDatabase {
            return INSTANCE ?: synchronized(this) {
                val MIGRATION_2_3 = object : Migration(2, 3) {
                    override fun migrate(database: SupportSQLiteDatabase) {
                        database.execSQL("ALTER TABLE building_settings ADD COLUMN themeMode INTEGER NOT NULL DEFAULT 0")
                    }
                }

                val MIGRATION_3_4 = object : Migration(3, 4) {
                    override fun migrate(database: SupportSQLiteDatabase) {
                        database.execSQL("ALTER TABLE expenses ADD COLUMN isCoveredByBaseCharge INTEGER NOT NULL DEFAULT 0")
                    }
                }

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BuildingDatabase::class.java,
                    "building_charge_database.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Prepopulate database on creation
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).buildingDao()
                                dao.insertUnits(DefaultBuildingData.getDefaultUnits())
                                dao.insertExpenses(DefaultExpensesData.getDefaultExpenses())
                                dao.insertOrUpdateSettings(BuildingSettingsEntity())
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
