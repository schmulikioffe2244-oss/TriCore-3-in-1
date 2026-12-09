package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM game_progress WHERE id = 1")
    fun observeProgress(): Flow<GameProgressEntity?>

    @Query("SELECT * FROM game_progress WHERE id = 1")
    suspend fun getProgressOnce(): GameProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: GameProgressEntity)

    @Query("SELECT * FROM custom_levels ORDER BY createdAt DESC")
    fun observeCustomLevels(): Flow<List<CustomLevelEntity>>

    @Query("SELECT COUNT(*) FROM custom_levels")
    suspend fun getCustomLevelCount(): Int

    @Query("SELECT * FROM custom_levels WHERE id = :id")
    suspend fun getCustomLevelById(id: Long): CustomLevelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomLevel(level: CustomLevelEntity): Long

    @Update
    suspend fun updateCustomLevel(level: CustomLevelEntity)

    @Query("DELETE FROM custom_levels WHERE id = :id")
    suspend fun deleteCustomLevel(id: Long)
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, createdAt DESC")
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShoppingItem(item: ShoppingItemEntity): Long

    @Update
    suspend fun updateShoppingItem(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShoppingItem(id: Long)

    @Query("DELETE FROM shopping_items WHERE isChecked = 1")
    suspend fun deleteCheckedShoppingItems()

    @Query("SELECT * FROM cool_products ORDER BY createdAt DESC")
    fun observeCoolProducts(): Flow<List<CoolProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoolProduct(product: CoolProductEntity): Long

    @Update
    suspend fun updateCoolProduct(product: CoolProductEntity)

    @Query("DELETE FROM cool_products WHERE id = :id")
    suspend fun deleteCoolProduct(id: Long)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM future_messages ORDER BY scheduledAtMillis ASC")
    fun observeAllMessages(): Flow<List<FutureMessageEntity>>

    @Query("SELECT * FROM future_messages WHERE isDelivered = 0 AND scheduledAtMillis > :nowMillis")
    suspend fun getPendingMessages(nowMillis: Long): List<FutureMessageEntity>

    @Query("SELECT * FROM future_messages WHERE id = :id")
    suspend fun getMessageById(id: Long): FutureMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: FutureMessageEntity): Long

    @Update
    suspend fun updateMessage(message: FutureMessageEntity)

    @Query("UPDATE future_messages SET isDelivered = 1 WHERE id = :id")
    suspend fun markDelivered(id: Long)

    @Query("UPDATE future_messages SET isDelivered = 1, isOpened = 1 WHERE id = :id")
    suspend fun markOpened(id: Long)

    @Query("DELETE FROM future_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)
}
