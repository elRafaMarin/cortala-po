package cl.raphology.cortala.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.raphology.cortala.data.local.dao.AllowedNumberDao
import cl.raphology.cortala.data.local.dao.BlockedCallLogDao
import cl.raphology.cortala.data.local.dao.BlockedRuleDao
import cl.raphology.cortala.data.local.entity.AllowedNumberEntity
import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity

@Database(
    entities = [
        BlockedRuleEntity::class,
        BlockedCallLogEntity::class,
        AllowedNumberEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun blockedRuleDao(): BlockedRuleDao
    abstract fun blockedCallLogDao(): BlockedCallLogDao
    abstract fun allowedNumberDao(): AllowedNumberDao

    companion object {
        private const val DATABASE_NAME = "cortala_po.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `allowed_numbers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `phoneNumber` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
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
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
