package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.core.util.OperationType
import com.example.core.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    /**
     * Clamps client-recorded offline timestamps so they never exceed current device time
     * and preserve the original offline recording timestamp when writing to Firestore.
     */
    private fun safeOriginalTimestamp(recordedAtMillis: Long): Timestamp {
        val now = System.currentTimeMillis()
        val safeMillis = if (recordedAtMillis in 1L..now) recordedAtMillis else now
        return Timestamp(Date(safeMillis))
    }

    private fun usersCollection() = db.collection("users")

    fun observeUserProfile(uid: String): Flow<UserProfileDto?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            usersCollection().document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfileDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayNameFallback: String,
        preferredLanguage: AppLanguage,
        themeMode: ThemeMode,
        unitSystem: UnitSystem
    ): Result<UserProfileDto> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = usersCollection().document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfileDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    return Result.success(existing)
                }
            }
            val safeName = displayNameFallback.trim().ifBlank { "LifeSync User" }.take(50)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "preferredLanguage" to preferredLanguage.tag,
                "themeMode" to themeMode.name,
                "unitSystem" to unitSystem.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                UserProfileDto(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    preferredLanguage = preferredLanguage.tag,
                    themeMode = themeMode.name,
                    unitSystem = unitSystem.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfilePreferences(
        displayName: String? = null,
        preferredLanguage: AppLanguage? = null,
        themeMode: ThemeMode? = null,
        unitSystem: UnitSystem? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = usersCollection().document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (displayName != null) {
                val trimmed = displayName.trim()
                require(trimmed.length in 1..50) { "Display name must be between 1 and 50 characters." }
                updates["displayName"] = trimmed
            }
            if (preferredLanguage != null) updates["preferredLanguage"] = preferredLanguage.tag
            if (themeMode != null) updates["themeMode"] = themeMode.name
            if (unitSystem != null) updates["unitSystem"] = unitSystem.name

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeHealthMetrics(uid: String): Flow<List<HealthMetricDto>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/health_metrics"
        emitAll(
            usersCollection().document(uid).collection("health_metrics")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HealthMetricDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertHealthMetricWithId(
        docId: String,
        metricType: HealthMetricType,
        value: Double,
        secondaryValue: Double? = null,
        note: String? = null,
        source: DataSource = DataSource.PHONE_MANUAL,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/health_metrics/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank() && docId.length <= 128) { "Invalid document ID." }
            require(value > 0.0 && value <= 500.0) { "Metric value must be between 0 and 500." }
            if (secondaryValue != null) {
                require(secondaryValue > 0.0 && secondaryValue <= 300.0) {
                    "Secondary value must be between 0 and 300."
                }
            }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
            val docRef = usersCollection().document(uid).collection("health_metrics").document(docId)
            path = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "metricType" to metricType.name,
                    "value" to value,
                    "secondaryValue" to secondaryValue,
                    "unit" to metricType.unitLabel,
                    "note" to cleanNote,
                    "source" to source.name,
                    "createdAt" to safeOriginalTimestamp(recordedAtMillis),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "value" to value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (secondaryValue != null) updatePayload["secondaryValue"] = secondaryValue
                if (cleanNote != null) updatePayload["note"] = cleanNote
                docRef.update(updatePayload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addHealthMetric(
        metricType: HealthMetricType,
        value: Double,
        secondaryValue: Double? = null,
        note: String? = null,
        source: DataSource = DataSource.PHONE_MANUAL
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/health_metrics"
        return try {
            val uid = requireUserId()
            require(value > 0.0 && value <= 500.0) { "Metric value must be between 0 and 500." }
            if (secondaryValue != null) {
                require(secondaryValue > 0.0 && secondaryValue <= 300.0) {
                    "Secondary value must be between 0 and 300."
                }
            }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
            val docRef = usersCollection().document(uid).collection("health_metrics").document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "metricType" to metricType.name,
                "value" to value,
                "secondaryValue" to secondaryValue,
                "unit" to metricType.unitLabel,
                "note" to cleanNote,
                "source" to source.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHealthMetric(metricId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/health_metrics/$metricId"
        return try {
            val uid = requireUserId()
            require(metricId.isNotBlank()) { "Metric ID cannot be blank." }
            val docRef = usersCollection().document(uid).collection("health_metrics").document(metricId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeNutritionLogs(uid: String): Flow<List<NutritionLogDto>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/nutrition_logs"
        emitAll(
            usersCollection().document(uid).collection("nutrition_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NutritionLogDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertNutritionLogWithId(
        docId: String,
        title: String,
        mealType: MealType,
        calories: Double,
        proteinGrams: Double? = null,
        carbsGrams: Double? = null,
        fatGrams: Double? = null,
        fiberGrams: Double? = null,
        servingSize: String? = null,
        waterMl: Double? = null,
        note: String? = null,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/nutrition_logs/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank() && docId.length <= 128) { "Invalid document ID." }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "Title must be between 1 and 80 characters." }
            require(calories in 0.0..20000.0) { "Calories must be between 0 and 20000." }
            if (proteinGrams != null) require(proteinGrams in 0.0..500.0)
            if (carbsGrams != null) require(carbsGrams in 0.0..1000.0)
            if (fatGrams != null) require(fatGrams in 0.0..500.0)
            if (fiberGrams != null) require(fiberGrams in 0.0..500.0)
            val cleanServing = servingSize?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            if (waterMl != null) require(waterMl in 0.0..10000.0)
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val docRef = usersCollection().document(uid).collection("nutrition_logs").document(docId)
            path = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "mealType" to mealType.name,
                    "calories" to calories,
                    "proteinGrams" to proteinGrams,
                    "carbsGrams" to carbsGrams,
                    "fatGrams" to fatGrams,
                    "fiberGrams" to fiberGrams,
                    "servingSize" to cleanServing,
                    "waterMl" to waterMl,
                    "note" to cleanNote,
                    "createdAt" to safeOriginalTimestamp(recordedAtMillis),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "mealType" to mealType.name,
                    "calories" to calories,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (proteinGrams != null) updatePayload["proteinGrams"] = proteinGrams
                if (carbsGrams != null) updatePayload["carbsGrams"] = carbsGrams
                if (fatGrams != null) updatePayload["fatGrams"] = fatGrams
                if (fiberGrams != null) updatePayload["fiberGrams"] = fiberGrams
                if (cleanServing != null) updatePayload["servingSize"] = cleanServing
                if (waterMl != null) updatePayload["waterMl"] = waterMl
                if (cleanNote != null) updatePayload["note"] = cleanNote
                docRef.update(updatePayload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addNutritionLog(
        title: String,
        mealType: MealType,
        calories: Double,
        proteinGrams: Double? = null,
        carbsGrams: Double? = null,
        fatGrams: Double? = null,
        fiberGrams: Double? = null,
        servingSize: String? = null,
        waterMl: Double? = null,
        note: String? = null
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/nutrition_logs"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "Title must be between 1 and 80 characters." }
            require(calories in 0.0..20000.0) { "Calories must be between 0 and 20000." }
            if (proteinGrams != null) require(proteinGrams in 0.0..500.0)
            if (carbsGrams != null) require(carbsGrams in 0.0..1000.0)
            if (fatGrams != null) require(fatGrams in 0.0..500.0)
            if (fiberGrams != null) require(fiberGrams in 0.0..500.0)
            val cleanServing = servingSize?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            if (waterMl != null) require(waterMl in 0.0..10000.0)
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val docRef = usersCollection().document(uid).collection("nutrition_logs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "mealType" to mealType.name,
                "calories" to calories,
                "proteinGrams" to proteinGrams,
                "carbsGrams" to carbsGrams,
                "fatGrams" to fatGrams,
                "fiberGrams" to fiberGrams,
                "servingSize" to cleanServing,
                "waterMl" to waterMl,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNutritionLog(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/nutrition_logs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Log ID cannot be blank." }
            val docRef = usersCollection().document(uid).collection("nutrition_logs").document(logId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeActivityLogs(uid: String): Flow<List<ActivityLogDto>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/activity_logs"
        emitAll(
            usersCollection().document(uid).collection("activity_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityLogDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertActivityLogWithId(
        docId: String,
        title: String,
        activityType: ActivityType,
        durationMinutes: Int,
        steps: Int? = null,
        distanceKm: Double? = null,
        caloriesBurned: Double? = null,
        source: DataSource = DataSource.PHONE_MANUAL,
        note: String? = null,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank() && docId.length <= 128) { "Invalid document ID." }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "Title must be between 1 and 80 characters." }
            require(durationMinutes in 1..1440) { "Duration must be between 1 and 1440 minutes." }
            if (steps != null) require(steps in 0..200000)
            if (distanceKm != null) require(distanceKm in 0.0..500.0)
            if (caloriesBurned != null) require(caloriesBurned in 0.0..15000.0)
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val docRef = usersCollection().document(uid).collection("activity_logs").document(docId)
            path = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "activityType" to activityType.name,
                    "durationMinutes" to durationMinutes,
                    "steps" to steps,
                    "distanceKm" to distanceKm,
                    "caloriesBurned" to caloriesBurned,
                    "source" to source.name,
                    "note" to cleanNote,
                    "createdAt" to safeOriginalTimestamp(recordedAtMillis),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "activityType" to activityType.name,
                    "durationMinutes" to durationMinutes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (steps != null) updatePayload["steps"] = steps
                if (distanceKm != null) updatePayload["distanceKm"] = distanceKm
                if (caloriesBurned != null) updatePayload["caloriesBurned"] = caloriesBurned
                if (cleanNote != null) updatePayload["note"] = cleanNote
                docRef.update(updatePayload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addActivityLog(
        title: String,
        activityType: ActivityType,
        durationMinutes: Int,
        steps: Int? = null,
        distanceKm: Double? = null,
        caloriesBurned: Double? = null,
        source: DataSource = DataSource.PHONE_MANUAL,
        note: String? = null
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "Title must be between 1 and 80 characters." }
            require(durationMinutes in 1..1440) { "Duration must be between 1 and 1440 minutes." }
            if (steps != null) require(steps in 0..200000)
            if (distanceKm != null) require(distanceKm in 0.0..500.0)
            if (caloriesBurned != null) require(caloriesBurned in 0.0..15000.0)
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val docRef = usersCollection().document(uid).collection("activity_logs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "activityType" to activityType.name,
                "durationMinutes" to durationMinutes,
                "steps" to steps,
                "distanceKm" to distanceKm,
                "caloriesBurned" to caloriesBurned,
                "source" to source.name,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteActivityLog(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Log ID cannot be blank." }
            val docRef = usersCollection().document(uid).collection("activity_logs").document(logId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfile(): Result<UserProfileDto?> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = usersCollection().document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            val dto = if (!snapshot.exists()) {
                null
            } else {
                snapshot.toObject(
                    UserProfileDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            Result.success(dto)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllUserHealthMetrics(): Result<List<HealthMetricDto>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/health_metrics"
        return try {
            val uid = requireUserId()
            path = "users/$uid/health_metrics"
            val snapshot = usersCollection().document(uid).collection("health_metrics")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(
                snapshot.toObjects(
                    HealthMetricDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { it.userId == uid }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllUserNutritionLogs(): Result<List<NutritionLogDto>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/nutrition_logs"
        return try {
            val uid = requireUserId()
            path = "users/$uid/nutrition_logs"
            val snapshot = usersCollection().document(uid).collection("nutrition_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(
                snapshot.toObjects(
                    NutritionLogDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { it.userId == uid }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllUserActivityLogs(): Result<List<ActivityLogDto>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs"
        return try {
            val uid = requireUserId()
            path = "users/$uid/activity_logs"
            val snapshot = usersCollection().document(uid).collection("activity_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(
                snapshot.toObjects(
                    ActivityLogDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { it.userId == uid }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes every Firestore document belonging to the authenticated user
     * in batched chunks (max 400 ops per batch) before removing the root user document.
     */
    suspend fun deleteAllUserCloudData(): Result<Int> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = usersCollection().document(uid)
            path = userRef.path
            var deletedCount = 0

            val subCollections = listOf("health_metrics", "nutrition_logs", "activity_logs")
            for (subName in subCollections) {
                val snap = userRef.collection(subName).get().await()
                val chunks = snap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                    deletedCount += chunk.size
                }
            }

            val profileSnap = userRef.get().await()
            if (profileSnap.exists()) {
                userRef.delete().await()
                deletedCount += 1
            }

            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
