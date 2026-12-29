package com.studyprogress.app

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.studyprogress.app.data.SheetApi
import com.studyprogress.app.data.StudyRepository
import com.studyprogress.app.data.parseSheet
import com.studyprogress.domain.Role
import com.studyprogress.domain.Subject
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StudyRepositoryTest {
    private val server = MockWebServer()
    private var scheduled = 0
    private lateinit var repository: StudyRepository

    @Before fun setUp() {
        server.start()
        repository = StudyRepository(MemoryStore(), SheetApi(), { scheduled++ }, {})
    }

    @After fun tearDown() = server.close()

    private fun sheet(done: Boolean, doneAt: String = "") = """
        {"tasks":[{"row":2,"id":"a","date":"2026-12-29","subject":"수학","book_id":1,"from":30,"to":45,
        "unit":"번","done":$done,"done_at":"$doneAt"}],
        "books":[{"row":2,"id":1,"title":"쎈 수학","subject":"수학","total":100,"unit":"번","status":"진행 중"}],
        "quotes":["글"]}
    """

    private fun reply(body: String, code: Int = 200) = server.enqueue(MockResponse(code = code, body = body))

    private suspend fun isDone() = repository.state.first().data.tasks.single().done

    private suspend fun connectAs(role: Role) {
        repository.setRole(role)
        reply(sheet(done = false))
        repository.connect(server.url("/exec").toString())
        server.takeRequest()
    }

    @Test fun `offline toggle is shown at once, kept, and sent later`() = runBlocking {
        connectAs(Role.STUDENT)
        repository.setDone("a", true)
        assertTrue(isDone())
        assertEquals(1, scheduled)

        reply("", code = 500)
        assertFalse(repository.sync())
        assertTrue(repository.offline.value)
        assertTrue(isDone())
        server.takeRequest()

        reply("""{"ok":true}""")
        reply(sheet(done = true))
        assertTrue(repository.sync())
        assertFalse(repository.offline.value)
        val sent = server.takeRequest().body!!.utf8()
        assertTrue(sent, sent.startsWith("""{"action":"toggle","id":"a","done":true,"checked_at":"""))
        server.takeRequest()

        reply(sheet(done = false))
        repository.sync()
        assertFalse("queue must be empty so the sheet wins", isDone())
    }

    @Test fun `delivered check is not sent again when the reload fails`() = runBlocking {
        connectAs(Role.STUDENT)
        repository.setDone("a", true)
        reply("""{"ok":true}""")
        reply("", code = 500)
        assertFalse(repository.sync())
        assertTrue(isDone())
        repeat(2) { server.takeRequest() }

        reply(sheet(done = false))
        assertTrue(repository.sync())
        assertEquals("GET", server.takeRequest().method)
        assertFalse("a correction made in the sheet wins", isDone())
    }

    @Test fun `waiting checks follow a redeployed sheet but not a different one`() = runBlocking {
        connectAs(Role.STUDENT)
        repository.setDone("a", true)
        reply(sheet(done = false))
        repository.connect(server.url("/new/exec").toString())
        assertTrue(isDone())

        reply(sheet(done = false).replace("2026-12-29", "2027-03-02"))
        repository.connect(server.url("/other/exec").toString())
        assertFalse(isDone())
    }

    @Test fun `check made after the day is late at once and after the sync`() = runBlocking {
        repository.setRole(Role.STUDENT)
        reply(sheet(done = false).replace("2026-12-29", "2020-01-01"))
        repository.connect(server.url("/exec").toString())
        repository.setDone("a", true)
        repository.state.first().data.tasks.single().let { assertTrue(it.done && !it.doneOnTime) }

        reply("""{"ok":true}""")
        reply(sheet(done = true, doneAt = "2020-01-02 00:00:01").replace("2026-12-29", "2020-01-01"))
        repository.sync()
        val task = repository.state.first().data.tasks.single()
        assertEquals(LocalDate.of(2020, 1, 2), task.doneOn)
        assertFalse(task.doneOnTime)
    }

    @Test fun `waiting uncheck survives reconnecting to a sheet with a check time`() = runBlocking {
        connectAs(Role.STUDENT)
        repository.setDone("a", false)
        reply(sheet(done = true, doneAt = "2026-12-29 20:00:00"))
        repository.connect(server.url("/new/exec").toString())
        assertFalse(isDone())
    }

    @Test fun `toggle for a deleted row does not block the queue`() = runBlocking {
        connectAs(Role.STUDENT)
        repository.setDone("gone", true)
        reply("""{"ok":false,"error":"not_found"}""")
        reply(sheet(done = false))
        assertTrue(repository.sync())
    }

    @Test fun `guardian cannot toggle`() = runBlocking {
        connectAs(Role.GUARDIAN)
        repository.setDone("a", true)
        assertFalse(isDone())
        assertEquals(0, scheduled)
    }

    @Test fun `url is not saved when the sheet cannot be read`() = runBlocking {
        reply("<html>로그인</html>")
        assertThrows(IOException::class.java) {
            runBlocking { repository.connect(server.url("/exec").toString()) }
        }
        assertEquals(null, repository.state.first().url)
    }

    @Test fun `bad rows are skipped and reported`() {
        val data = parseSheet(
            """{"tasks":[
                {"row":2,"id":"a","date":"12/29","subject":"수학","book_id":"b"},
                {"row":3,"id":"b","date":"2026-12-29","subject":"국어","book_id":"b","from":"3","to":"","done":"TRUE"}],
                "books":[{"row":2,"id":"b","title":"책","subject":"체육"}],"quotes":[]}""",
        )
        assertEquals(listOf("tasks 2행", "books 2행"), data.skippedRows)
        val task = data.tasks.single()
        assertEquals(LocalDate.of(2026, 12, 29), task.date)
        assertEquals(Subject.KOREAN, task.subject)
        assertEquals(3, task.from)
        assertEquals(null, task.to)
        assertTrue(task.done)
    }
}

private class MemoryStore : DataStore<Preferences> {
    override val data = MutableStateFlow(emptyPreferences())

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        transform(data.value).also { data.value = it }
}
