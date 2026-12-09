package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameProgressEntity::class,
        CustomLevelEntity::class,
        ShoppingItemEntity::class,
        CoolProductEntity::class,
        FutureMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TrioBoxDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var INSTANCE: TrioBoxDatabase? = null

        fun getInstance(context: Context): TrioBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrioBoxDatabase::class.java,
                    "triobox_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
