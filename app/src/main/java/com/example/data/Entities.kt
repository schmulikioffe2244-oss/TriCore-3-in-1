package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_progress")
data class GameProgressEntity(
    @PrimaryKey val id: Int = 1,
    val randomGamesPlayed: Int = 0,
    val totalGoalsScored: Int = 0,
    val totalCoins: Int = 0,
    val totalScore: Long = 0L,
    val xp: Int = 0,
    val playerLevel: Int = 1,
    val bestRandomScore: Int = 0,
    val powerLevel: Int = 1,
    val speedLevel: Int = 1,
    val controlLevel: Int = 1,
    val curveLevel: Int = 1,
    val luckLevel: Int = 1
)

@Entity(tableName = "custom_levels")
data class CustomLevelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val elementsJson: String,
    val goalWidthFraction: Float = 0.34f,
    val goalOffsetX: Float = 0.5f,
    val timesPlayed: Int = 0,
    val timesWon: Int = 0,
    val bestScore: Int = 0,
    val bestStars: Int = 0,
    val bestTimeMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String = "",
    val quantity: String = "1x",
    val category: String = "Sonstiges",
    val photoPath: String? = null,
    val isChecked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cool_products")
data class CoolProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val photoPath: String? = null,
    val labelPhotoPath: String? = null,
    val ingredientsText: String = "",
    val caloriesPer100g: Float = 0f,
    val sugarPer100g: Float = 0f,
    val fatPer100g: Float = 0f,
    val saturatedFatPer100g: Float = 0f,
    val carbsPer100g: Float = 0f,
    val proteinPer100g: Float = 0f,
    val saltPer100g: Float = 0f,
    val fiberPer100g: Float = 0f,
    val servingGrams: Int = 100,
    val includeInCalorieCounter: Boolean = false,
    val mamaVerdict: String = "OFFEN",
    val mamaNote: String = "",
    val rawOcrText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "future_messages")
data class FutureMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val scheduledAtMillis: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val isDelivered: Boolean = false,
    val isOpened: Boolean = false,
    val accentTag: String = "Standard"
)
