package com.example.data

import android.content.Context
import com.example.R
import com.example.engine.SimulationEngine
import com.example.model.*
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

class CloudSaveRepository(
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

    fun observeSaveSlots(userId: String): Flow<List<SaveSlotMetadata>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/saveSlots"
        emitAll(
            db.collection("users").document(userId).collection("saveSlots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SaveSlotMetadata::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferencesDoc?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/preferences/settings"
        emitAll(
            db.collection("users").document(userId).collection("preferences").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferencesDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveWorldToSlot(
        userId: String,
        slotId: String,
        slotName: String,
        autoSave: Boolean,
        world: WorldState
    ): Result<Unit> {
        val cleanId = sanitizeId(slotId)
        val docPath = "users/$userId/saveSlots/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val safeName = slotName.trim().take(80).ifBlank { "Campaign Save" }
            val player = world.playerCountry
            val rankings = SimulationEngine.computeRankings(world, LeaderboardCategory.OVERALL_GLOBAL_POWER)
            val rank = rankings.firstOrNull { it.id == world.playerCountryId }?.rank ?: 1
            val worldMap = FirestoreMappers.worldToMap(world)

            val docRef = db.collection("users").document(uid).collection("saveSlots").document(cleanId)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "slotName" to safeName,
                        "autoSave" to autoSave,
                        "playerCountryId" to world.playerCountryId,
                        "playerCountryName" to (player?.name ?: world.playerCountryId).take(80),
                        "worldName" to world.worldName.take(80),
                        "gameDay" to world.tickDay.coerceAtLeast(1),
                        "globalRank" to rank.coerceIn(1, 500),
                        "treasury" to (player?.treasury ?: 0.0),
                        "worldData" to worldMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "slotName" to safeName,
                        "autoSave" to autoSave,
                        "playerCountryId" to world.playerCountryId,
                        "playerCountryName" to (player?.name ?: world.playerCountryId).take(80),
                        "worldName" to world.worldName.take(80),
                        "gameDay" to world.tickDay.coerceAtLeast(1),
                        "globalRank" to rank.coerceIn(1, 500),
                        "treasury" to (player?.treasury ?: 0.0),
                        "worldData" to worldMap,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun loadWorldFromSlot(userId: String, slotId: String): Result<WorldState> {
        val cleanId = sanitizeId(slotId)
        val docPath = "users/$userId/saveSlots/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
            val snap = db.collection("users").document(uid).collection("saveSlots").document(cleanId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Save slot not found."))
            }
            val worldData = snap.get("worldData") as? Map<String, Any?>
                ?: return Result.failure(IllegalStateException("Corrupted save data."))
            Result.success(FirestoreMappers.mapToWorld(worldData))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSaveSlot(userId: String, slotId: String): Result<Unit> {
        val cleanId = sanitizeId(slotId)
        val docPath = "users/$userId/saveSlots/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            db.collection("users").document(uid).collection("saveSlots").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(
        userId: String,
        themeMode: ThemeMode,
        languageCode: LanguageCode,
        autoSaveIntervalDays: Int,
        preferredSpeed: Int
    ): Result<Unit> {
        val docPath = "users/$userId/preferences/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val clampedInterval = autoSaveIntervalDays.coerceIn(7, 360)
            val validSpeed = if (preferredSpeed in listOf(1, 2, 4, 8)) preferredSpeed else 1
            val docRef = db.collection("users").document(uid).collection("preferences").document("settings")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "themeMode" to themeMode.name,
                        "languageCode" to languageCode.name,
                        "autoSaveIntervalDays" to clampedInterval,
                        "preferredSpeed" to validSpeed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "themeMode" to themeMode.name,
                        "languageCode" to languageCode.name,
                        "autoSaveIntervalDays" to clampedInterval,
                        "preferredSpeed" to validSpeed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "slot_${System.currentTimeMillis()}" }
    }
}
