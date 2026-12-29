package com.studyprogress.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.studyprogress.domain.Check
import com.studyprogress.domain.Role
import com.studyprogress.domain.SheetData
import com.studyprogress.domain.StudyTask
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** [data] already includes toggles that are still waiting to be sent. */
data class StudyState(
    val role: Role? = null,
    val url: String? = null,
    val data: SheetData = SheetData(),
    val lastQuote: String? = null,
)

/** [sent] checks stay queued as an overlay until the reloaded sheet contains them, but are not sent twice. */
@Serializable
private data class PendingCheck(val done: Boolean, val checkedAt: Long, val sent: Boolean = false) {
    fun toCheck() = Check(done, Instant.ofEpochMilli(checkedAt).atZone(ZoneId.systemDefault()).toLocalDate())
}

private fun StudyTask.unchecked() = copy(done = false, doneOn = null)

class StudyRepository(
    private val store: DataStore<Preferences>,
    private val api: SheetApi,
    private val scheduleSync: () -> Unit,
    private val onDataChanged: suspend () -> Unit,
) {
    private val syncLock = Mutex()
    private val _offline = MutableStateFlow(false)

    /** True when the last sync failed and the cached data is on screen. */
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    val state: Flow<StudyState> = store.data.map { prefs ->
        StudyState(
            role = prefs[ROLE]?.let(Role::valueOf),
            url = prefs[URL],
            data = prefs.sheet().withPending(prefs.pending().mapValues { it.value.toCheck() }),
            lastQuote = prefs[LAST_QUOTE],
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    suspend fun setRole(role: Role) {
        store.edit { it[ROLE] = role.name }
        onDataChanged()
    }

    suspend fun setLastQuote(quote: String) {
        store.edit { it[LAST_QUOTE] = quote }
    }

    /** Saves the URL only after it has returned a readable sheet. */
    @Throws(IOException::class)
    suspend fun connect(url: String) {
        syncLock.withLock {
            val body = api.fetch(url)
            val sheet = parseSheet(body)
            store.edit { prefs ->
                // A redeployed sheet keeps its waiting checks; another sheet that reuses the ids must not get them.
                val before = prefs.sheet().tasks.associateBy { it.id }
                val after = sheet.tasks.associateBy { it.id }
                prefs.setPending(
                    prefs.pending().filterKeys { id ->
                        after[id] != null && after[id]?.unchecked() == before[id]?.unchecked()
                    },
                )
                prefs[URL] = url
                prefs[SHEET] = body
            }
            _offline.value = false
        }
        onDataChanged()
    }

    suspend fun setDone(id: String, done: Boolean) {
        if (state.first().role != Role.STUDENT) return
        val check = PendingCheck(done, System.currentTimeMillis())
        store.edit { it.setPending(it.pending() + (id to check)) }
        onDataChanged()
        scheduleSync()
    }

    /**
     * Sends waiting checks, then reloads. Checks leave the queue only together with the fresh sheet,
     * so the screen never flips back in between.
     */
    suspend fun sync(): Boolean = syncLock.withLock {
        val before = store.data.first()
        val url = before[URL] ?: return true
        val body = try {
            before.pending().filterValues { !it.sent }.forEach { (id, check) ->
                api.toggle(url, id, check.done, check.checkedAt)
                store.edit { prefs ->
                    val pending = prefs.pending()
                    if (pending[id] == check) prefs.setPending(pending + (id to check.copy(sent = true)))
                }
            }
            api.fetch(url).also(::parseSheet)
        } catch (_: IOException) {
            // An interrupted call also surfaces as IOException when the caller is cancelled.
            currentCoroutineContext().ensureActive()
            _offline.value = true
            return false
        }
        store.edit { prefs ->
            prefs[SHEET] = body
            prefs.setPending(prefs.pending().filterValues { !it.sent })
        }
        _offline.value = false
        onDataChanged()
        return true
    }

    private fun Preferences.sheet(): SheetData =
        this[SHEET]?.let { runCatching { parseSheet(it) }.getOrNull() } ?: SheetData()

    private fun Preferences.pending(): Map<String, PendingCheck> =
        this[PENDING]?.let { Json.decodeFromString(it) } ?: emptyMap()

    private fun MutablePreferences.setPending(pending: Map<String, PendingCheck>) {
        this[PENDING] = Json.encodeToString(pending)
    }

    private companion object {
        val ROLE = stringPreferencesKey("role")
        val URL = stringPreferencesKey("url")
        val SHEET = stringPreferencesKey("sheet")
        val PENDING = stringPreferencesKey("pending")
        val LAST_QUOTE = stringPreferencesKey("last_quote")
    }
}
