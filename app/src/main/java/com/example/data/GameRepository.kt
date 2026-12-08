package com.example.data

import android.content.Context
import com.example.R
import com.example.game.BoosterType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureProfileExists(userId: String, displayName: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Fluffy Player" }.take(50)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "highestUnlockedLevel" to 1L,
                    "totalStars" to 0L,
                    "totalScore" to 0L,
                    "lives" to 5L,
                    "coins" to 100L,
                    "hammerCount" to 3L,
                    "bombCount" to 3L,
                    "lollipopCount" to 3L,
                    "extraMovesCount" to 1L,
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<PlayerProfile> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: PlayerProfile(id = uid, userId = uid)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLevelProgress(userId: String): Flow<Map<Int, LevelProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/levels"
        emitAll(
            db.collection("users").document(uid).collection("levels")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LevelProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.levelNumber.toInt() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordLevelVictory(
        userId: String,
        levelNumber: Int,
        starsEarned: Int,
        scoreEarned: Int,
        existingLevel: LevelProgress?,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        require(levelNumber in 1..999) { "Level must be in 1..999" }
        val clampedStars = starsEarned.coerceIn(1, 3).toLong()
        val safeScore = scoreEarned.coerceAtLeast(0).toLong()
        val levelDocId = "level_$levelNumber"
        val levelPath = "users/$userId/levels/$levelDocId"

        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val levelRef = db.collection("users").document(uid).collection("levels").document(levelDocId)
            val prevStars = existingLevel?.stars ?: 0L
            val prevScore = existingLevel?.bestScore ?: 0L
            val newBestStars = maxOf(prevStars, clampedStars)
            val newBestScore = maxOf(prevScore, safeScore)

            if (existingLevel == null) {
                levelRef.set(
                    mapOf(
                        "userId" to uid,
                        "levelNumber" to levelNumber.toLong(),
                        "stars" to newBestStars,
                        "bestScore" to newBestScore,
                        "completed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                levelRef.update(
                    mapOf(
                        "stars" to newBestStars,
                        "bestScore" to newBestScore,
                        "completed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val starDelta = (newBestStars - prevStars).coerceAtLeast(0L)
            val scoreDelta = (newBestScore - prevScore).coerceAtLeast(0L)
            val nextUnlocked = minOf(999L, maxOf(currentProfile.highestUnlockedLevel, (levelNumber + 1).toLong()))
            val coinReward = 25L + clampedStars * 15L

            val userRef = db.collection("users").document(uid)
            userRef.update(
                mapOf(
                    "highestUnlockedLevel" to nextUnlocked,
                    "totalStars" to (currentProfile.totalStars + starDelta).coerceAtMost(2997L),
                    "totalScore" to (currentProfile.totalScore + scoreDelta),
                    "coins" to (currentProfile.coins + coinReward),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, levelPath)
            Result.failure(e)
        }
    }

    suspend fun consumeBooster(
        userId: String,
        boosterType: BoosterType,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val (field, nextCount) = when (boosterType) {
                BoosterType.HAMMER -> "hammerCount" to (currentProfile.hammerCount - 1L).coerceAtLeast(0L)
                BoosterType.BOMB -> "bombCount" to (currentProfile.bombCount - 1L).coerceAtLeast(0L)
                BoosterType.LOLLIPOP -> "lollipopCount" to (currentProfile.lollipopCount - 1L).coerceAtLeast(0L)
                BoosterType.EXTRA_MOVES -> "extraMovesCount" to (currentProfile.extraMovesCount - 1L).coerceAtLeast(0L)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    field to nextCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun buyBoosterWithCoins(
        userId: String,
        boosterType: BoosterType,
        costCoins: Long,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(currentProfile.coins >= costCoins) { "Not enough coins" }
            val (field, nextCount) = when (boosterType) {
                BoosterType.HAMMER -> "hammerCount" to (currentProfile.hammerCount + 1L).coerceAtMost(999L)
                BoosterType.BOMB -> "bombCount" to (currentProfile.bombCount + 1L).coerceAtMost(999L)
                BoosterType.LOLLIPOP -> "lollipopCount" to (currentProfile.lollipopCount + 1L).coerceAtMost(999L)
                BoosterType.EXTRA_MOVES -> "extraMovesCount" to (currentProfile.extraMovesCount + 1L).coerceAtMost(999L)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    field to nextCount,
                    "coins" to (currentProfile.coins - costCoins).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
