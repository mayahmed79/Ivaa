package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

@Entity(tableName = "ivaa_records", primaryKeys = ["collection", "docId"])
data class IvaaRecordEntity(
    val collection: String,
    val docId: String,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface IvaaRecordDao {
    @Query("SELECT * FROM ivaa_records WHERE collection = :collection ORDER BY updatedAt DESC")
    fun observeCollection(collection: String): Flow<List<IvaaRecordEntity>>

    @Query("SELECT * FROM ivaa_records WHERE collection = :collection ORDER BY updatedAt DESC")
    suspend fun getAllInCollection(collection: String): List<IvaaRecordEntity>

    @Query("SELECT * FROM ivaa_records WHERE collection = :collection AND docId = :docId LIMIT 1")
    fun observeDocument(collection: String, docId: String): Flow<IvaaRecordEntity?>

    @Query("SELECT * FROM ivaa_records WHERE collection = :collection AND docId = :docId LIMIT 1")
    suspend fun getDocument(collection: String, docId: String): IvaaRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: IvaaRecordEntity)

    @Query("DELETE FROM ivaa_records WHERE collection = :collection AND docId = :docId")
    suspend fun deleteDocument(collection: String, docId: String)
}

@Database(entities = [IvaaRecordEntity::class], version = 1, exportSchema = false)
abstract class IvaaLocalDatabase : RoomDatabase() {
    abstract fun recordDao(): IvaaRecordDao

    companion object {
        @Volatile
        private var INSTANCE: IvaaLocalDatabase? = null

        fun getInstance(context: Context): IvaaLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IvaaLocalDatabase::class.java,
                    "ivaa_studio_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

data class LocalSession(
    val userId: String,
    val role: UserRole,
    val displayName: String,
    val email: String,
    val phone: String = ""
)

private val Context.localSessionStore by preferencesDataStore(name = "ivaa_local_session")

class LocalSessionManager(private val context: Context) {
    private val keyUid = stringPreferencesKey("session_uid")
    private val keyRole = stringPreferencesKey("session_role")
    private val keyName = stringPreferencesKey("session_name")
    private val keyEmail = stringPreferencesKey("session_email")
    private val keyPhone = stringPreferencesKey("session_phone")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_slides_completed")
    private val keyFcmToken = stringPreferencesKey("fcm_device_token")
    private val keyDeviceInstallId = stringPreferencesKey("device_install_id")
    private val keyDeliveredNotifs = stringSetPreferencesKey("delivered_system_notif_ids")

    val sessionFlow: Flow<LocalSession?> = context.localSessionStore.data.map { prefs ->
        val uid = prefs[keyUid].orEmpty()
        val roleRaw = prefs[keyRole].orEmpty()
        if (uid.isBlank() || roleRaw.isBlank()) {
            null
        } else {
            LocalSession(
                userId = uid,
                role = safeRole(roleRaw),
                displayName = prefs[keyName].orEmpty().ifBlank { "IVAA Client" },
                email = prefs[keyEmail].orEmpty().ifBlank { "client@ivaa.in" },
                phone = prefs[keyPhone].orEmpty()
            )
        }
    }

    val onboardingCompletedFlow: Flow<Boolean?> = context.localSessionStore.data.map { prefs ->
        prefs[keyOnboardingDone] ?: false
    }

    val fcmTokenFlow: Flow<String> = context.localSessionStore.data.map { prefs ->
        prefs[keyFcmToken].orEmpty()
    }

    val deliveredNotifIdsFlow: Flow<Set<String>> = context.localSessionStore.data.map { prefs ->
        prefs[keyDeliveredNotifs] ?: emptySet()
    }

    suspend fun getActiveSessionOnce(): LocalSession? = sessionFlow.firstOrNull()

    suspend fun getOrCreateDeviceInstallId(): String {
        val existing = context.localSessionStore.data.map { it[keyDeviceInstallId] }.firstOrNull()
        if (!existing.isNullOrBlank()) return existing
        val created = "dev_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}"
        context.localSessionStore.edit { prefs -> prefs[keyDeviceInstallId] = created }
        return created
    }

    suspend fun setSession(session: LocalSession) {
        context.localSessionStore.edit { prefs ->
            prefs[keyUid] = session.userId
            prefs[keyRole] = session.role.name
            prefs[keyName] = session.displayName
            prefs[keyEmail] = session.email
            prefs[keyPhone] = session.phone
        }
    }

    suspend fun updateSessionDetails(displayName: String, phone: String, email: String) {
        context.localSessionStore.edit { prefs ->
            if (displayName.isNotBlank()) prefs[keyName] = displayName.trim()
            if (phone.isNotBlank()) prefs[keyPhone] = phone.trim()
            if (email.isNotBlank()) prefs[keyEmail] = email.trim()
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.localSessionStore.edit { prefs ->
            prefs[keyOnboardingDone] = completed
        }
    }

    suspend fun saveFcmToken(token: String) {
        context.localSessionStore.edit { prefs ->
            prefs[keyFcmToken] = token
        }
    }

    suspend fun markNotificationDelivered(notificationId: String) {
        context.localSessionStore.edit { prefs ->
            val current = prefs[keyDeliveredNotifs] ?: emptySet()
            prefs[keyDeliveredNotifs] = (current + notificationId).toList().takeLast(120).toSet()
        }
    }

    /**
     * Clears ONLY the active session tokens without deleting onboarding state,
     * device ID, FCM token, or any persisted customer/project database records.
     */
    suspend fun clearSession() {
        context.localSessionStore.edit { prefs ->
            prefs.remove(keyUid)
            prefs.remove(keyRole)
            prefs.remove(keyName)
            prefs.remove(keyEmail)
            prefs.remove(keyPhone)
        }
    }
}
