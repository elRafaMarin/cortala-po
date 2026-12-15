package cl.raphology.cortala.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cl.raphology.cortala.data.local.dao.BlockedCallLogDao
import cl.raphology.cortala.data.local.dao.BlockedRuleDao
import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity

@Database(
    entities = [BlockedRuleEntity::class, BlockedCallLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun blockedRuleDao(): BlockedRuleDao
    abstract fun blockedCallLogDao(): BlockedCallLogDao

    companion object {
        private const val DATABASE_NAME = "cortala_po.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
        }
    }
}
