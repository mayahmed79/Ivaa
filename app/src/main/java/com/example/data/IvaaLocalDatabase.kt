package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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

    val sessionFlow: Flow<LocalSession?> = context.localSessionStore.data.map { prefs ->
        val uid = prefs[keyUid].orEmpty()
        val roleRaw = prefs[keyRole].orEmpty()
        if (uid.isBlank() || roleRaw.isBlank()) {
            null
        } else {
            LocalSession(
                userId = uid,
                role = safeRole(roleRaw),
                displayName = prefs[keyName].orEmpty().ifBlank { "IVAA User" },
                email = prefs[keyEmail].orEmpty().ifBlank { "studio@ivaa.in" },
                phone = prefs[keyPhone].orEmpty()
            )
        }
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

    suspend fun clearSession() {
        context.localSessionStore.edit { it.clear() }
    }
}
