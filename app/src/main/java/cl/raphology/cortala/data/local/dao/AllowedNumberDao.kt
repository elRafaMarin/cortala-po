package cl.raphology.cortala.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.raphology.cortala.data.local.entity.AllowedNumberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AllowedNumberDao {

    @Query("SELECT * FROM allowed_numbers ORDER BY createdAt DESC, id DESC")
    fun observeAllAllowed(): Flow<List<AllowedNumberEntity>>

    @Query("SELECT COUNT(*) FROM allowed_numbers")
    fun observeAllowedCount(): Flow<Int>

    @Query("SELECT * FROM allowed_numbers ORDER BY id ASC")
    suspend fun getAllAllowed(): List<AllowedNumberEntity>

    @Query("SELECT phoneNumber FROM allowed_numbers")
    suspend fun getAllPhoneNumbers(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllowed(entity: AllowedNumberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<AllowedNumberEntity>)

    @Delete
    suspend fun deleteAllowed(entity: AllowedNumberEntity)
}
