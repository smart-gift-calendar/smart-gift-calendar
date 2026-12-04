package com.smartgiftcalendar.app.data.local

import com.smartgiftcalendar.app.data.local.dao.AppSnapshotDao
import com.smartgiftcalendar.app.data.local.entity.AppSnapshotEntity
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Executors

/**
 * Room-backed [AppStateStore]: the whole immutable snapshot is one row in `app_snapshots`.
 *
 * Room already owns accounts, the catalogue and discount codes, so panel data now lives in the
 * same transactional database. Saves are serialized on one writer thread, which keeps two quick
 * taps from writing an older snapshot last. [legacyStore] is read once so data saved by the
 * previous SharedPreferences build survives the upgrade.
 */
class RoomAppStateStore(
    private val dao: AppSnapshotDao,
    private val legacyStore: AppStateStore? = null
) : AppStateStore {

    private val writer = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    )

    override fun load(): AppState? {
        val stored = runBlocking(Dispatchers.IO) { dao.get() }?.json
        stored?.let { json ->
            runCatching { AppStateJson.decode(json) }.getOrNull()?.let { return it }
        }

        // First launch after the upgrade: copy the old JSON once, then never read it again.
        val legacy = legacyStore?.load() ?: return null
        writeNow(legacy)
        return legacy
    }

    override fun save(state: AppState) {
        writer.launch {
            val json = runCatching { AppStateJson.encode(state) }.getOrNull() ?: return@launch
            dao.upsert(
                AppSnapshotEntity(
                    json = json,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun writeNow(state: AppState) {
        val json = runCatching { AppStateJson.encode(state) }.getOrNull() ?: return
        runBlocking(Dispatchers.IO) {
            dao.upsert(
                AppSnapshotEntity(
                    json = json,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}
