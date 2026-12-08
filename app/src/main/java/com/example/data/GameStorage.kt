package com.example.data

import android.content.Context
import com.example.game.BoosterType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

interface GameStorage {
    suspend fun ensureInitialized()
    fun observeProfile(): Flow<PlayerProfile>
    fun observeLevels(): Flow<Map<Int, LevelProgress>>
    suspend fun recordLevelVictory(
        levelNumber: Int,
        starsEarned: Int,
        scoreEarned: Int,
        existingLevel: LevelProgress?,
        currentProfile: PlayerProfile
    ): Result<Unit>
    suspend fun consumeBooster(boosterType: BoosterType, currentProfile: PlayerProfile): Result<Unit>
    suspend fun buyBoosterWithCoins(
        boosterType: BoosterType,
        costCoins: Long,
        currentProfile: PlayerProfile
    ): Result<Unit>
    suspend fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean): Result<Unit>
}

class FirestoreGameStorage(
    private val repository: GameRepository,
    private val userId: String,
    private val displayName: String
) : GameStorage {
    override suspend fun ensureInitialized() {
        repository.ensureProfileExists(userId, displayName)
    }

    override fun observeProfile(): Flow<PlayerProfile> = repository.observeProfile(userId)

    override fun observeLevels(): Flow<Map<Int, LevelProgress>> = repository.observeLevelProgress(userId)

    override suspend fun recordLevelVictory(
        levelNumber: Int,
        starsEarned: Int,
        scoreEarned: Int,
        existingLevel: LevelProgress?,
        currentProfile: PlayerProfile
    ): Result<Unit> = repository.recordLevelVictory(
        userId = userId,
        levelNumber = levelNumber,
        starsEarned = starsEarned,
        scoreEarned = scoreEarned,
        existingLevel = existingLevel,
        currentProfile = currentProfile
    )

    override suspend fun consumeBooster(
        boosterType: BoosterType,
        currentProfile: PlayerProfile
    ): Result<Unit> = repository.consumeBooster(userId, boosterType, currentProfile)

    override suspend fun buyBoosterWithCoins(
        boosterType: BoosterType,
        costCoins: Long,
        currentProfile: PlayerProfile
    ): Result<Unit> = repository.buyBoosterWithCoins(userId, boosterType, costCoins, currentProfile)

    override suspend fun updateSettings(
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ): Result<Unit> = repository.updateSettings(userId, soundEnabled, hapticsEnabled)
}

class LocalGuestStorage(context: Context) : GameStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(loadProfile())
    private val _levels = MutableStateFlow(loadLevels())

    override suspend fun ensureInitialized() {
        // Local guest state is already initialized from SharedPreferences
    }

    override fun observeProfile(): Flow<PlayerProfile> = _profile.asStateFlow()

    override fun observeLevels(): Flow<Map<Int, LevelProgress>> = _levels.asStateFlow()

    override suspend fun recordLevelVictory(
        levelNumber: Int,
        starsEarned: Int,
        scoreEarned: Int,
        existingLevel: LevelProgress?,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        val clampedStars = starsEarned.coerceIn(1, 3).toLong()
        val safeScore = scoreEarned.coerceAtLeast(0).toLong()
        val prevStars = existingLevel?.stars ?: 0L
        val prevScore = existingLevel?.bestScore ?: 0L
        val newBestStars = maxOf(prevStars, clampedStars)
        val newBestScore = maxOf(prevScore, safeScore)

        val updatedLevel = LevelProgress(
            id = "level_$levelNumber",
            userId = GUEST_UID,
            levelNumber = levelNumber.toLong(),
            stars = newBestStars,
            bestScore = newBestScore,
            completed = true
        )

        val nextLevels = _levels.value.toMutableMap()
        nextLevels[levelNumber] = updatedLevel
        _levels.value = nextLevels
        saveLevels(nextLevels)

        val starDelta = (newBestStars - prevStars).coerceAtLeast(0L)
        val scoreDelta = (newBestScore - prevScore).coerceAtLeast(0L)
        val nextUnlocked = minOf(999L, maxOf(currentProfile.highestUnlockedLevel, (levelNumber + 1).toLong()))
        val coinReward = 25L + clampedStars * 15L

        val nextProfile = currentProfile.copy(
            highestUnlockedLevel = nextUnlocked,
            totalStars = (currentProfile.totalStars + starDelta).coerceAtMost(2997L),
            totalScore = currentProfile.totalScore + scoreDelta,
            coins = currentProfile.coins + coinReward
        )
        _profile.value = nextProfile
        saveProfile(nextProfile)
        return Result.success(Unit)
    }

    override suspend fun consumeBooster(
        boosterType: BoosterType,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        val nextProfile = when (boosterType) {
            BoosterType.HAMMER -> currentProfile.copy(hammerCount = (currentProfile.hammerCount - 1L).coerceAtLeast(0L))
            BoosterType.BOMB -> currentProfile.copy(bombCount = (currentProfile.bombCount - 1L).coerceAtLeast(0L))
            BoosterType.LOLLIPOP -> currentProfile.copy(lollipopCount = (currentProfile.lollipopCount - 1L).coerceAtLeast(0L))
            BoosterType.EXTRA_MOVES -> currentProfile.copy(extraMovesCount = (currentProfile.extraMovesCount - 1L).coerceAtLeast(0L))
        }
        _profile.value = nextProfile
        saveProfile(nextProfile)
        return Result.success(Unit)
    }

    override suspend fun buyBoosterWithCoins(
        boosterType: BoosterType,
        costCoins: Long,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        if (currentProfile.coins < costCoins) {
            return Result.failure(IllegalArgumentException("Not enough coins"))
        }
        val coinsAfter = (currentProfile.coins - costCoins).coerceAtLeast(0L)
        val nextProfile = when (boosterType) {
            BoosterType.HAMMER -> currentProfile.copy(hammerCount = (currentProfile.hammerCount + 1L).coerceAtMost(999L), coins = coinsAfter)
            BoosterType.BOMB -> currentProfile.copy(bombCount = (currentProfile.bombCount + 1L).coerceAtMost(999L), coins = coinsAfter)
            BoosterType.LOLLIPOP -> currentProfile.copy(lollipopCount = (currentProfile.lollipopCount + 1L).coerceAtMost(999L), coins = coinsAfter)
            BoosterType.EXTRA_MOVES -> currentProfile.copy(extraMovesCount = (currentProfile.extraMovesCount + 1L).coerceAtMost(999L), coins = coinsAfter)
        }
        _profile.value = nextProfile
        saveProfile(nextProfile)
        return Result.success(Unit)
    }

    override suspend fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean): Result<Unit> {
        val nextProfile = _profile.value.copy(soundEnabled = soundEnabled, hapticsEnabled = hapticsEnabled)
        _profile.value = nextProfile
        saveProfile(nextProfile)
        return Result.success(Unit)
    }

    private fun loadProfile(): PlayerProfile {
        return PlayerProfile(
            id = GUEST_UID,
            userId = GUEST_UID,
            displayName = "Guest Cat",
            highestUnlockedLevel = prefs.getLong("highestUnlockedLevel", 1L).coerceIn(1L, 999L),
            totalStars = prefs.getLong("totalStars", 0L).coerceIn(0L, 2997L),
            totalScore = prefs.getLong("totalScore", 0L).coerceAtLeast(0L),
            lives = prefs.getLong("lives", 5L).coerceIn(0L, 5L),
            coins = prefs.getLong("coins", 100L).coerceAtLeast(0L),
            hammerCount = prefs.getLong("hammerCount", 3L).coerceIn(0L, 999L),
            bombCount = prefs.getLong("bombCount", 3L).coerceIn(0L, 999L),
            lollipopCount = prefs.getLong("lollipopCount", 3L).coerceIn(0L, 999L),
            extraMovesCount = prefs.getLong("extraMovesCount", 1L).coerceIn(0L, 999L),
            soundEnabled = prefs.getBoolean("soundEnabled", true),
            hapticsEnabled = prefs.getBoolean("hapticsEnabled", true)
        )
    }

    private fun saveProfile(profile: PlayerProfile) {
        prefs.edit()
            .putLong("highestUnlockedLevel", profile.highestUnlockedLevel)
            .putLong("totalStars", profile.totalStars)
            .putLong("totalScore", profile.totalScore)
            .putLong("lives", profile.lives)
            .putLong("coins", profile.coins)
            .putLong("hammerCount", profile.hammerCount)
            .putLong("bombCount", profile.bombCount)
            .putLong("lollipopCount", profile.lollipopCount)
            .putLong("extraMovesCount", profile.extraMovesCount)
            .putBoolean("soundEnabled", profile.soundEnabled)
            .putBoolean("hapticsEnabled", profile.hapticsEnabled)
            .apply()
    }

    private fun loadLevels(): Map<Int, LevelProgress> {
        val raw = prefs.getString("levels_json", null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<Int, LevelProgress>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val levelNum = key.toIntOrNull() ?: continue
                val obj = json.getJSONObject(key)
                result[levelNum] = LevelProgress(
                    id = "level_$levelNum",
                    userId = GUEST_UID,
                    levelNumber = levelNum.toLong(),
                    stars = obj.optLong("stars", 0L),
                    bestScore = obj.optLong("bestScore", 0L),
                    completed = obj.optBoolean("completed", false)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveLevels(levels: Map<Int, LevelProgress>) {
        val root = JSONObject()
        levels.forEach { (levelNum, progress) ->
            val obj = JSONObject().apply {
                put("stars", progress.stars)
                put("bestScore", progress.bestScore)
                put("completed", progress.completed)
            }
            root.put(levelNum.toString(), obj)
        }
        prefs.edit().putString("levels_json", root.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "fluffy_cats_guest_prefs"
        const val GUEST_UID = "local_guest"
    }
}
