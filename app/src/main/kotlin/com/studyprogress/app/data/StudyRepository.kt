package com.studyprogress.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.studyprogress.domain.Role
import com.studyprogress.domain.SheetData
import java.io.IOException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.serialization.json.Json

/** [data] already includes toggles that are still waiting to be sent. */
data class StudyState(
    val role: Role? = null,
    val url: String? = null,
    val data: SheetData = SheetData(),
    val lastQuote: String? = null,
)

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
            data = prefs[SHEET]?.let { runCatching { parseSheet(it) }.getOrNull() }
                .orEmpty()
                .withPending(prefs.pending()),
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
            parseSheet(body)
            store.edit {
                it[URL] = url
                it[SHEET] = body
            }
            _offline.value = false
        }
        onDataChanged()
    }

    suspend fun setDone(id: String, done: Boolean) {
        if (state.first().role != Role.STUDENT) return
        store.edit { it[PENDING] = Json.encodeToString(it.pending() + (id to done)) }
        onDataChanged()
        scheduleSync()
    }

    /**
     * Sends queued toggles, then reloads. Toggles leave the queue only together with the fresh sheet,
     * so the screen never flips back in between; resending after a failure is harmless.
     */
    suspend fun sync(): Boolean = syncLock.withLock {
        val before = store.data.first()
        val url = before[URL] ?: return true
        val sent = before.pending()
        val body = try {
            sent.forEach { (id, done) -> api.toggle(url, id, done) }
            api.fetch(url).also(::parseSheet)
        } catch (_: IOException) {
            _offline.value = true
            return false
        }
        store.edit { prefs ->
            prefs[SHEET] = body
            prefs[PENDING] = Json.encodeToString(prefs.pending().filter { (id, done) -> sent[id] != done })
        }
        _offline.value = false
        onDataChanged()
        return true
    }

    private fun SheetData?.orEmpty() = this ?: SheetData()

    private fun Preferences.pending(): Map<String, Boolean> =
        this[PENDING]?.let { Json.decodeFromString(it) } ?: emptyMap()

    private companion object {
        val ROLE = stringPreferencesKey("role")
        val URL = stringPreferencesKey("url")
        val SHEET = stringPreferencesKey("sheet")
        val PENDING = stringPreferencesKey("pending")
        val LAST_QUOTE = stringPreferencesKey("last_quote")
    }
}
