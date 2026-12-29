package com.azizov.hamyon.logic

import java.net.URI
import java.net.URLDecoder
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

/** Google, каким его видит приложение: вход, скрытая папка и отказы — из памяти вместо сети. */
private class FakeGoogle : DriveHttp, GoogleTokens {
    class File(val id: String, val name: String, val created: String, val properties: Map<String, String>, val data: ByteArray)

    val files = mutableListOf<File>()
    private var made = 0
    private val good = HashMap<String, String>()
    /** Как кэш служб Google: выданный ключ возвращается, пока его не выбросят. */
    private val cache = HashMap<String, String>()
    var person = "me"
    var granted = listOf(GoogleAccount.SCOPE)
    var refreshWorks = true
    var closesPage = false
    /** Ответ на любой запрос к Диску вместо настоящего. */
    var refusal: Pair<Int, String>? = null
    var pageSize = 1000
    /** Один раз перед следующим созданием файла, будто другое устройство успело раньше. */
    var beforeCreate: (suspend () -> Unit)? = null
    var asked = 0

    fun names() = files.map { it.name }.sorted()
    fun expireTokens() = good.clear()

    private fun issue(who: String): String = "access${++made}".also { good[it] = who; cache[who] = it }

    override suspend fun signIn(ui: SignInUi?): GoogleGrant {
        asked += 1
        if (closesPage) throw CloudProblem.Cancelled
        return GoogleGrant("$person@gmail.com", issue(person), granted)
    }

    override suspend fun silent(login: String): GoogleGrant {
        val who = login.substringBefore('@')
        val token = cache[who] ?: if (refreshWorks) issue(who) else throw CloudProblem.NoAccount
        return GoogleGrant(login, token, granted)
    }

    override suspend fun forget(token: String) {
        cache.values.remove(token)
    }

    override suspend fun send(request: DriveRequest): DriveReply {
        val uri = URI(request.url)
        val path = uri.path
        if (path.startsWith("/upload/")) beforeCreate?.let { beforeCreate = null; it() }
        val query = (uri.rawQuery ?: "").split("&").filter { "=" in it }
            .associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        val who = good[request.headers["Authorization"]?.removePrefix("Bearer ")] ?: return reply(401)
        refusal?.let { return reply(it.first, """{"error":{"message":"no","errors":[{"reason":"${it.second}"}]}}""") }
        if (path.endsWith("/about")) {
            return reply(200, """{"user":{"permissionId":"$who","displayName":"${who.replaceFirstChar { it.uppercase() }}","emailAddress":"$who@gmail.com"}}""")
        }
        if (path.endsWith("/generateIds")) return reply(200, """{"ids":["id${++made}"]}""")
        if (path.startsWith("/upload/")) return create(request.body!!)
        if (path == "/drive/v3/files") return list(query["q"] ?: "", query["pageToken"]?.toInt() ?: 0)
        val file = files.firstOrNull { it.id == path.substringAfterLast('/') } ?: return reply(404)
        if (request.method == "DELETE") {
            files.remove(file)
            return reply(204)
        }
        return DriveReply(200, file.data)
    }

    private fun reply(status: Int, text: String = "") = DriveReply(status, text.toByteArray())

    private fun list(query: String, start: Int): DriveReply {
        val wanted = query.substringAfter('\'').substringBeforeLast('\'').replace("\\'", "'")
        val found = files.filter { if ("!=" in query) it.name != wanted else it.name == wanted }
        val page = found.drop(start).take(pageSize)
        val items = page.map { file ->
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive(file.id), "name" to JsonPrimitive(file.name), "createdTime" to JsonPrimitive(file.created),
                    "appProperties" to JsonObject(file.properties.mapValues { JsonPrimitive(it.value) }),
                ),
            )
        }
        val answer = LinkedHashMap<String, kotlinx.serialization.json.JsonElement>()
        answer["files"] = JsonArray(items)
        if (start + page.size < found.size) answer["nextPageToken"] = JsonPrimitive((start + page.size).toString())
        return reply(200, JsonObject(answer).toString())
    }

    private fun create(body: ByteArray): DriveReply {
        // Latin-1 переводит байты в знаки один к одному, поэтому по строке можно искать границы.
        val text = String(body, Charsets.ISO_8859_1)
        val edge = text.substringBefore("\r\n")
        val headStart = text.indexOf("\r\n\r\n") + 4
        val headEnd = text.indexOf("\r\n$edge", headStart)
        val dataStart = text.indexOf("\r\n\r\n", headEnd) + 4
        val dataEnd = text.lastIndexOf("\r\n$edge")
        val head = Json.parseToJsonElement(String(body, headStart, headEnd - headStart, Charsets.UTF_8)).jsonObject
        if (head["parents"]!!.jsonArray.map { it.jsonPrimitive.content } != listOf("appDataFolder")) return reply(400)
        val id = head["id"]?.jsonPrimitive?.content ?: "id${++made}"
        if (files.any { it.id == id }) return reply(409)
        made += 1
        add(id, head["name"]!!.jsonPrimitive.content, head["appProperties"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }.orEmpty(), body.copyOfRange(dataStart, dataEnd))
        return reply(200, """{"id":"$id"}""")
    }

    fun add(id: String, name: String, properties: Map<String, String>, data: ByteArray) {
        files += File(id, name, "2026-12-29T10:00:%05d.000Z".format(++made), properties, data)
    }
}

private class MemorySafe : Safe {
    var text: String? = null
    override fun load() = text
    override fun save(text: String) { this.text = text }
    override fun remove() { text = null }
}

/** Все случаи GoogleDriveTests.swift; проверки адреса входа и PKCE здесь нет: страницу показывают службы Google. */
class GoogleDriveTest {
    private val google = FakeGoogle()

    private fun account(safe: MemorySafe = MemorySafe()) = GoogleAccount(google, google, safe)
    private fun drive() = GoogleDrive(account(), google)
    private suspend fun signedIn() = drive().also { it.signIn(null) }
    private fun text(content: CloudContent) = (content as? CloudContent.Data)?.bytes?.decodeToString()

    @Test fun signingInIsRemembered() = syncTest {
        val safe = MemorySafe()
        val first = account(safe)
        first.signIn(null)
        assertEquals("me@gmail.com", first.person?.email)
        // После перезапуска никого не спрашивают снова.
        val second = account(safe)
        second.signIn(null)
        assertEquals(1, google.asked)
        assertEquals("me", second.id())
        second.signOut()
        assertNull(safe.text)
        assertFailsWith<CloudProblem.NoAccount> { second.id() }
    }

    @Test fun aClosedPageOrRefusedAccessDoesNotSignIn() = syncTest {
        val me = account()
        google.closesPage = true
        assertFailsWith<CloudProblem.Cancelled> { me.signIn(null) }
        google.closesPage = false
        google.granted = listOf("openid")
        assertFailsWith<CloudProblem.Denied> { me.signIn(null) }
        assertTrue(!me.isSignedIn)
    }

    @Test fun anOldKeyIsChangedForANewOne() = syncTest {
        val drive = signedIn()
        google.expireTokens()
        drive.write("one".toByteArray(), null)
        google.expireTokens()
        google.refreshWorks = false
        assertFailsWith<CloudProblem.NoAccount> { drive.read(null) }
        // Дальше без обращения к Google.
        assertFailsWith<CloudProblem.NoAccount> { drive.account() }
        assertEquals("me@gmail.com", drive.person()?.email)
    }

    @Test fun refusalsAreToldApart() = syncTest {
        val drive = signedIn()
        val cases = listOf(
            (403 to "storageQuotaExceeded") to CloudProblem.Full, (403 to "userRateLimitExceeded") to CloudProblem.Busy,
            (503 to "") to CloudProblem.Busy, (403 to "insufficientPermissions") to CloudProblem.NoAccount,
        )
        for ((refusal, problem) in cases) {
            google.refusal = refusal
            assertEquals(problem, assertFailsWith<CloudProblem> { drive.read(null) })
        }
    }

    @Test fun theBookIsReadAsWritten() = syncTest {
        val one = signedIn()
        val two = signedIn()
        assertEquals(CloudContent.Empty, one.read(null))
        var tag: String? = null
        for (number in 1..6) tag = one.write("$number".toByteArray(), tag)
        assertEquals("6", text(two.read(null)))
        assertEquals(CloudContent.Unchanged, two.read(tag))
        // Старые версии не копятся.
        assertEquals(3, google.files.size)
        assertFailsWith<CloudProblem.Changed> { two.write("x".toByteArray(), null) }
    }

    /** Байты, похожие на границу запроса, проходят. */
    @Test fun anyBytesGoThrough() = syncTest {
        val drive = signedIn()
        val data = ByteArray(2000) { (it * 7).toByte() } + "\r\n--hamyon\r\n\r\n".toByteArray()
        drive.write(data, null)
        assertContentEquals(data, (drive.read(null) as CloudContent.Data).bytes)
    }

    @Test fun ofTwoWritesAtOnceOneIsRefused() = syncTest {
        val one = signedIn()
        val two = signedIn()
        val tag = one.write("start".toByteArray(), null)
        google.beforeCreate = { two.write("two".toByteArray(), tag) }
        assertFailsWith<CloudProblem.Changed> { one.write("one".toByteArray(), tag) }
        assertEquals("two", text(one.read(tag)))
    }

    @Test fun ofTwoFirstBooksTheEarlierStays() = syncTest {
        val one = signedIn()
        val two = signedIn()
        google.beforeCreate = { two.write("two".toByteArray(), null) }
        assertFailsWith<CloudProblem.Changed> { one.write("one".toByteArray(), null) }
        assertEquals(1, google.files.size)
        assertEquals("two", text(one.read(null)))
    }

    @Test fun removingLeavesNothing() = syncTest {
        val drive = signedIn()
        google.pageSize = 2
        var tag: String? = null
        for (number in 1..4) tag = drive.write("$number".toByteArray(), tag)
        for (name in listOf("a.jpg", "it's.jpg", "c.jpg", "a.jpg")) drive.putPhoto(name, "receipt".toByteArray())
        assertEquals(listOf("book", "book", "book", "photo.a.jpg", "photo.c.jpg", "photo.it's.jpg"), google.names())
        assertContentEquals("receipt".toByteArray(), drive.photo("a.jpg"))
        assertNull(drive.photo("none.jpg"))
        drive.removePhotos(listOf("a.jpg", "it's.jpg"))
        assertEquals(listOf("book", "book", "book", "photo.c.jpg"), google.names())
        drive.removeBook()
        assertEquals(listOf("photo.c.jpg"), google.names())
    }

    // MARK: Весь обмен

    private fun SyncScope.phone(book: Book = DefaultData.book("TJS")) = device(mapOf(Cloud.Google to drive()), book)
    private fun amounts(device: TestDevice) = device.store.current.records.map { it.amount }.sorted()

    @Test fun twoDevicesMeetOnGoogle() = syncTest {
        val phone = phone()
        val mac = phone()
        phone.store.spend(1_00)
        mac.store.spend(2_00)
        phone.sync.signIn(Cloud.Google)
        mac.sync.signIn(Cloud.Google)
        phone.sync.sync()
        assertNull(phone.problem)
        assertNull(mac.problem)
        assertEquals(CloudPerson("Me", "me@gmail.com"), phone.sync.state.value.person)
        assertEquals(listOf(1_00L, 2_00L), amounts(phone))
        assertEquals(listOf(1_00L, 2_00L), amounts(mac))
    }

    @Test fun aClosedSignInPageChangesNothing() = syncTest {
        val phone = phone()
        google.closesPage = true
        phone.sync.signIn(Cloud.Google)
        val state = phone.sync.state.value
        assertTrue(!state.isOn && state.problem == null && state.signingIn == null)
    }

    @Test fun signingInAgainGoesOn() = syncTest {
        val phone = phone()
        phone.sync.signIn(Cloud.Google)
        google.expireTokens()
        google.refreshWorks = false
        phone.store.spend(1_00)
        phone.sync.sync()
        assertTrue(phone.sync.state.value.needsSignIn && phone.sync.state.value.current == Cloud.Google)
        google.refreshWorks = true
        phone.sync.signInAgain()
        val state = phone.sync.state.value
        assertTrue(!state.needsSignIn && state.problem == null && state.lastExchange != null)
        // Теперь вошёл другой: его Диск не трогаем.
        val before = google.files.size
        google.person = "other"
        phone.sync.signInAgain()
        assertTrue(!phone.sync.isOn && phone.problem == SyncProblem.OtherAccount)
        assertEquals(before, google.files.size)
    }

    @Test fun changingTheCloudKeepsBothInOrder() = syncTest {
        val folder = MemoryCloud()
        val phone = device(mapOf(Cloud.ICloud to folder, Cloud.Google to drive()))
        val mac = device(folder)
        phone.store.spend(1_00)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        // Пока вошли в одно, в другое входа нет.
        phone.sync.signIn(Cloud.Google)
        assertEquals(Cloud.ICloud, phone.sync.state.value.current)
        phone.sync.signOut()
        phone.sync.signIn(Cloud.Google)
        assertEquals(Cloud.Google, phone.sync.state.value.current)
        phone.store.deleteRecord(phone.store.current.records[0].id)
        phone.store.spend(2_00)
        phone.sync.sync()
        mac.store.spend(3_00)
        mac.sync.sync()
        // Обратно: удаление доходит до iCloud, добавленное там остаётся.
        phone.sync.signOut()
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.sync()
        assertEquals(listOf(2_00L, 3_00L), amounts(phone))
        assertEquals(listOf(2_00L, 3_00L), amounts(mac))
    }

    @Test fun erasingWithOneCloudDoesNotEmptyTheOther() = syncTest {
        val phone = device(mapOf(Cloud.ICloud to MemoryCloud(), Cloud.Google to drive()))
        phone.store.spend(1_00)
        phone.sync.signIn(Cloud.ICloud)
        phone.sync.signOut()
        phone.sync.signIn(Cloud.Google)
        phone.store.eraseAll()
        phone.sync.sync()
        phone.store.setUp("TJS")
        phone.sync.signOut()
        phone.sync.signIn(Cloud.ICloud)
        assertEquals(listOf(1_00L), amounts(phone))
    }

    /** Новый телефон: вход на первом экране приносит книгу без настройки. */
    @Test fun signingInBeforeSettingUpBringsTheBook() = syncTest {
        val old = phone()
        old.store.spend(1_00)
        old.sync.signIn(Cloud.Google)
        val new = phone(Book())
        new.sync.signIn(Cloud.Google)
        assertTrue(new.store.current.isSetUp)
        assertEquals(listOf(1_00L), amounts(new))
        assertNull(new.problem)
    }

    @Test fun anotherAccountAfterSigningOutIsAFirstMeeting() = syncTest {
        val phone = phone()
        phone.sync.signIn(Cloud.Google)
        phone.sync.signOut()
        google.person = "other"
        phone.sync.signIn(Cloud.Google)
        assertEquals(Cloud.Google, phone.sync.state.value.current)
        assertNull(phone.problem)
        assertEquals("other@gmail.com", phone.sync.state.value.person?.email)
    }

    @Test fun signingOutLeavesTheData() = syncTest {
        val phone = phone()
        phone.store.spend(1_00)
        phone.sync.signIn(Cloud.Google)
        phone.sync.signOut()
        assertTrue(!phone.sync.isOn && phone.sync.state.value.person == null)
        assertTrue(phone.store.current.records.size == 1 && google.files.isNotEmpty())
        phone.sync.signIn(Cloud.Google)
        assertNull(phone.problem)
        assertEquals(1, phone.store.current.records.size)
    }

    /** Файл прежней синхронизации Android читается один раз как первый обмен, и появляется книга нового вида. */
    @Test fun theOldAndroidFileIsTakenOnce() = syncTest {
        val old = DefaultData.book("TJS")
        val record = Record(type = RecordType.Expense, amount = 7_00, accountID = old.accounts[0].id, date = java.time.Instant.parse("2026-12-01T10:00:00Z"))
        google.add("legacy", "hamyon.json", emptyMap(), BookJson.encode(old.copy(records = listOf(record))).toByteArray())
        val phone = phone()
        phone.store.spend(1_00)
        phone.sync.signIn(Cloud.Google)
        assertNull(phone.problem)
        assertEquals(listOf(1_00L, 7_00L), amounts(phone))
        assertTrue("book" in google.names())
        phone.store.deleteRecord(record.id)
        phone.sync.sync()
        assertEquals(listOf(1_00L), amounts(phone))
    }
}
