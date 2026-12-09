package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TrioBoxRepository(private val db: TrioBoxDatabase) {
    private val gameDao = db.gameDao()
    private val shoppingDao = db.shoppingDao()
    private val messageDao = db.messageDao()

    companion object {
        const val MAX_CUSTOM_LEVELS = 20
    }

    val gameProgress: Flow<GameProgressEntity> = gameDao.observeProgress().map {
        it ?: GameProgressEntity()
    }

    val customLevels: Flow<List<CustomLevelEntity>> = gameDao.observeCustomLevels()

    suspend fun ensureInitialProgress(): GameProgressEntity {
        val existing = gameDao.getProgressOnce()
        if (existing != null) return existing
        val initial = GameProgressEntity()
        gameDao.upsertProgress(initial)
        return initial
    }

    suspend fun recordMatchResult(
        isRandomMode: Boolean,
        customLevelId: Long?,
        won: Boolean,
        scoreEarned: Int,
        coinsEarned: Int,
        xpEarned: Int,
        starsEarned: Int,
        elapsedMs: Long
    ) {
        val current = ensureInitialProgress()
        val newXp = current.xp + xpEarned
        val newLevel = 1 + (newXp / 120)
        val updated = current.copy(
            randomGamesPlayed = if (isRandomMode) current.randomGamesPlayed + 1 else current.randomGamesPlayed,
            totalGoalsScored = if (won) current.totalGoalsScored + 1 else current.totalGoalsScored,
            totalCoins = current.totalCoins + coinsEarned,
            totalScore = current.totalScore + scoreEarned,
            xp = newXp,
            playerLevel = newLevel,
            bestRandomScore = if (isRandomMode && scoreEarned > current.bestRandomScore) scoreEarned else current.bestRandomScore
        )
        gameDao.upsertProgress(updated)

        if (customLevelId != null) {
            val level = gameDao.getCustomLevelById(customLevelId)
            if (level != null) {
                val bestTime = when {
                    !won -> level.bestTimeMs
                    level.bestTimeMs == 0L -> elapsedMs
                    else -> minOf(level.bestTimeMs, elapsedMs)
                }
                gameDao.updateCustomLevel(
                    level.copy(
                        timesPlayed = level.timesPlayed + 1,
                        timesWon = if (won) level.timesWon + 1 else level.timesWon,
                        bestScore = maxOf(level.bestScore, scoreEarned),
                        bestStars = maxOf(level.bestStars, starsEarned),
                        bestTimeMs = bestTime
                    )
                )
            }
        }
    }

    suspend fun upgradeStat(statKey: String): Boolean {
        val current = ensureInitialProgress()
        val currentLevel = when (statKey) {
            "power" -> current.powerLevel
            "speed" -> current.speedLevel
            "control" -> current.controlLevel
            "curve" -> current.curveLevel
            "luck" -> current.luckLevel
            else -> return false
        }
        if (currentLevel >= 10) return false
        val cost = upgradeCost(currentLevel)
        if (current.totalCoins < cost) return false
        val updated = when (statKey) {
            "power" -> current.copy(totalCoins = current.totalCoins - cost, powerLevel = currentLevel + 1)
            "speed" -> current.copy(totalCoins = current.totalCoins - cost, speedLevel = currentLevel + 1)
            "control" -> current.copy(totalCoins = current.totalCoins - cost, controlLevel = currentLevel + 1)
            "curve" -> current.copy(totalCoins = current.totalCoins - cost, curveLevel = currentLevel + 1)
            "luck" -> current.copy(totalCoins = current.totalCoins - cost, luckLevel = currentLevel + 1)
            else -> current
        }
        gameDao.upsertProgress(updated)
        return true
    }

    fun upgradeCost(currentLevel: Int): Int = 15 + (currentLevel - 1) * 15

    suspend fun saveCustomLevel(level: CustomLevelEntity): Result<Long> {
        if (level.id == 0L) {
            val count = gameDao.getCustomLevelCount()
            if (count >= MAX_CUSTOM_LEVELS) {
                return Result.failure(IllegalStateException("Maximal $MAX_CUSTOM_LEVELS eigene Levels erlaubt."))
            }
        }
        val id = gameDao.insertCustomLevel(level)
        return Result.success(id)
    }

    suspend fun deleteCustomLevel(id: Long) = gameDao.deleteCustomLevel(id)

    val shoppingItems: Flow<List<ShoppingItemEntity>> = shoppingDao.observeShoppingItems()
    val coolProducts: Flow<List<CoolProductEntity>> = shoppingDao.observeCoolProducts()

    suspend fun saveShoppingItem(item: ShoppingItemEntity): Long = shoppingDao.insertShoppingItem(item)
    suspend fun updateShoppingItem(item: ShoppingItemEntity) = shoppingDao.updateShoppingItem(item)
    suspend fun deleteShoppingItem(id: Long) = shoppingDao.deleteShoppingItem(id)
    suspend fun deleteCheckedShoppingItems() = shoppingDao.deleteCheckedShoppingItems()

    suspend fun saveCoolProduct(product: CoolProductEntity): Long = shoppingDao.insertCoolProduct(product)
    suspend fun updateCoolProduct(product: CoolProductEntity) = shoppingDao.updateCoolProduct(product)
    suspend fun deleteCoolProduct(id: Long) = shoppingDao.deleteCoolProduct(id)

    val futureMessages: Flow<List<FutureMessageEntity>> = messageDao.observeAllMessages()

    suspend fun getMessageById(id: Long): FutureMessageEntity? = messageDao.getMessageById(id)
    suspend fun saveFutureMessage(message: FutureMessageEntity): Long = messageDao.insertMessage(message)
    suspend fun updateFutureMessage(message: FutureMessageEntity) = messageDao.updateMessage(message)
    suspend fun markMessageDelivered(id: Long) = messageDao.markDelivered(id)
    suspend fun markMessageOpened(id: Long) = messageDao.markOpened(id)
    suspend fun deleteFutureMessage(id: Long) = messageDao.deleteMessage(id)
    suspend fun getPendingMessages(nowMillis: Long): List<FutureMessageEntity> =
        messageDao.getPendingMessages(nowMillis)
}
