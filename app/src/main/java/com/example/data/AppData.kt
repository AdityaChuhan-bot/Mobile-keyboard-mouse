package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trusted_devices")
data class TrustedDevice(
    @PrimaryKey val deviceId: String,
    val name: String,
    val ipAddress: String,
    val pairedAt: Long = System.currentTimeMillis(),
    val isBlocked: Boolean = false
)

@Entity(tableName = "macros")
data class Macro(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val shortcutKeys: String, // e.g. "CTRL+ALT+T" or "WIN+L" or "CTRL+C"
    val isSystemPreset: Boolean = false
)

@Entity(tableName = "clipboard_history")
data class ClipboardItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface CompanionDao {
    @Query("SELECT * FROM trusted_devices")
    fun getAllTrustedDevices(): Flow<List<TrustedDevice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: TrustedDevice)

    @Delete
    suspend fun deleteDevice(device: TrustedDevice)

    @Query("SELECT * FROM macros")
    fun getAllMacros(): Flow<List<Macro>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMacro(macro: Macro)

    @Delete
    suspend fun deleteMacro(macro: Macro)

    @Query("SELECT * FROM clipboard_history ORDER BY timestamp DESC LIMIT 50")
    fun getClipboardHistory(): Flow<List<ClipboardItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboardItem(item: ClipboardItem)

    @Query("DELETE FROM clipboard_history")
    suspend fun clearClipboardHistory()
}

@Database(entities = [TrustedDevice::class, Macro::class, ClipboardItem::class], version = 1, exportSchema = false)
abstract class CompanionDatabase : RoomDatabase() {
    abstract fun dao(): CompanionDao
}

class CompanionRepository(private val dao: CompanionDao) {
    val trustedDevices: Flow<List<TrustedDevice>> = dao.getAllTrustedDevices()
    val macros: Flow<List<Macro>> = dao.getAllMacros()
    val clipboardHistory: Flow<List<ClipboardItem>> = dao.getClipboardHistory()

    suspend fun addDevice(device: TrustedDevice) = dao.insertDevice(device)
    suspend fun removeDevice(device: TrustedDevice) = dao.deleteDevice(device)

    suspend fun addMacro(macro: Macro) = dao.insertMacro(macro)
    suspend fun removeMacro(macro: Macro) = dao.deleteMacro(macro)

    suspend fun addClipboardItem(item: ClipboardItem) = dao.insertClipboardItem(item)
    suspend fun clearClipboard() = dao.clearClipboardHistory()
}
