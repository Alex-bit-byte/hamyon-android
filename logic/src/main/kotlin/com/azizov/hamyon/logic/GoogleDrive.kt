package com.azizov.hamyon.logic

import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

// Google Диск того же пользователя (перенос GoogleAccount.swift и GoogleDrive.swift). Сеть и вход делает приложение.
//
// ВАЖНО: папка `appDataFolder` общая только для клиентов ОДНОГО проекта Google Cloud. Чтобы iPhone и Android с одним
// аккаунтом видели одни данные, Android-клиент (имя пакета + SHA-1 подписи) должен быть заведён в том же проекте,
// что и клиент iPhone (477395422602-…). Иначе у каждого своя скрытая папка и обмена между ними нет.

class DriveRequest(val method: String, val url: String, val headers: Map<String, String> = emptyMap(), val body: ByteArray? = null)
class DriveReply(val status: Int, val body: ByteArray)

/** Один запрос по сети; без связи бросает [CloudProblem.Offline]. */
fun interface DriveHttp {
    suspend fun send(request: DriveRequest): DriveReply
}

class GoogleGrant(val login: String?, val token: String, val scopes: List<String>)

/** Вход Google на устройстве: на Android это `AuthorizationClient` из play-services-auth, секретов нет. */
interface GoogleTokens {
    /** С показом страниц: выбор аккаунта и согласие. */
    suspend fun signIn(ui: SignInUi?): GoogleGrant
    /** Без вопросов для уже выбранного аккаунта; [CloudProblem.NoAccount], если нужен человек. */
    suspend fun silent(login: String): GoogleGrant
    /** Ключ, который Google не принял, выбрасывается из кэша. */
    suspend fun forget(token: String)
}

/** Место, где помнится вход. Ключей доступа там нет: их держат службы Google. */
interface Safe {
    fun load(): String?
    fun save(text: String)
    fun remove()
}

/** Аккаунт Google, которым вошли, — только ради папки приложения на его Диске. */
class GoogleAccount(private val tokens: GoogleTokens, private val http: DriveHttp, private val safe: Safe) {
    @Serializable
    private data class Session(
        /** Адрес, по которому устройство узнаёт аккаунт. */
        val login: String,
        /** Номер аккаунта (`permissionId`), как на iPhone. */
        val id: String,
        val name: String? = null,
        val email: String? = null,
        /** Google перестал принимать вход: человеку надо войти заново. */
        val expired: Boolean = false,
    )

    private var session: Session? = safe.load()?.let { runCatching { Json.decodeFromString(Session.serializer(), it) }.getOrNull() }
    private var access: String? = null

    val isSignedIn: Boolean get() = session?.expired == false
    val person: CloudPerson? get() = session?.let { CloudPerson(it.name, it.email) }

    fun id(): String = session?.takeUnless { it.expired }?.id ?: throw CloudProblem.NoAccount

    suspend fun signIn(ui: SignInUi?) {
        if (isSignedIn) return
        val grant = tokens.signIn(ui)
        // На странице согласия можно войти и всё же отказать в доступе.
        if (SCOPE !in grant.scopes) throw CloudProblem.Denied
        val about = whoIs(grant.token)
        val email = about.text("emailAddress")
        keep(
            Session(
                login = grant.login ?: email ?: throw CloudProblem.Other("no account"),
                id = about.text("permissionId") ?: throw CloudProblem.Other("no account"),
                name = about.text("displayName"), email = email,
            ),
        )
        access = grant.token
    }

    /** Только на этом устройстве: отзыв у Google выключил бы и другие устройства человека. */
    suspend fun signOut() {
        access?.let { tokens.forget(it) }
        access = null
        session = null
        safe.remove()
    }

    /** `refused` — ключ, который Google только что отверг. */
    suspend fun token(refused: String? = null): String {
        val now = session?.takeUnless { it.expired } ?: throw CloudProblem.NoAccount
        if (refused != null) {
            tokens.forget(refused)
            access = null
        }
        val grant = try {
            tokens.silent(now.login).also { if (SCOPE !in it.scopes || it.token == refused) throw CloudProblem.NoAccount }
        } catch (e: CloudProblem.NoAccount) {
            if (session == now) keep(now.copy(expired = true))
            throw e
        }
        access = grant.token
        return grant.token
    }

    private suspend fun whoIs(token: String): JsonObject {
        val reply = http.send(
            DriveRequest("GET", "https://www.googleapis.com/drive/v3/about?fields=user(permissionId,displayName,emailAddress)", mapOf("Authorization" to "Bearer $token")),
        )
        if (reply.status != 200) throw GoogleDrive.problem(reply.status, reply.body)
        return parse(reply.body)["user"] as? JsonObject ?: throw CloudProblem.Busy
    }

    private fun keep(new: Session) {
        safe.save(Json.encodeToString(Session.serializer(), new))
        session = new
    }

    companion object {
        /** Только папка самого приложения: остальные файлы Диска не видны. */
        const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    }
}

private fun parse(body: ByteArray): JsonObject =
    runCatching { Json.parseToJsonElement(body.toString(Charsets.UTF_8)) as JsonObject }.getOrNull() ?: throw CloudProblem.Busy

private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

/**
 * Скрытая папка приложения на Диске.
 *
 * Записи «только если не менялся» на Диске нет, поэтому книга не переписывается. Каждая версия — новый файл, и в нём
 * заранее назван идентификатор следующей. Два устройства, продолжающие одну версию, создают файл с одним
 * идентификатором: первому Google отвечает «да», второму 409, и оно читает, сливает и пробует снова.
 */
class GoogleDrive(private val me: GoogleAccount, private val http: DriveHttp) : CloudDrive {
    private class Entry(val id: String, val name: String, val createdTime: String, private val properties: JsonObject?) {
        /** Номер версии, с единицы. */
        val number: Int get() = properties?.text("n")?.toIntOrNull() ?: 0
        val next: String? get() = properties?.text("next")
        /** Первая версия этой книги. Два устройства, начавшие разом, делают две. */
        val root: String get() = properties?.text("root") ?: id
        /** Когда первая версия сделана, по часам Google. */
        val born: String get() = properties?.text("born") ?: createdTime
    }

    private class Versions(val book: List<Entry>, val stray: List<Entry>)
    private class Missing : Exception()

    override suspend fun signIn(ui: SignInUi?) = me.signIn(ui)
    override suspend fun signOut() = me.signOut()
    override suspend fun person() = me.person
    override suspend fun account() = me.id()

    // MARK: Книга

    /** Версии книги, старые первыми. Из двух книг берётся начатая раньше. */
    private suspend fun versions(): Versions {
        val files = list("name = '$BOOK'")
        val first = files.minWithOrNull(compareBy<Entry>({ it.born }, { it.root })) ?: return Versions(emptyList(), emptyList())
        val (book, stray) = files.partition { it.root == first.root }
        return Versions(book.sortedBy { it.number }, stray)
    }

    override suspend fun read(since: String?): CloudContent {
        val last = versions().book.lastOrNull()
        if (last == null) {
            // Файл прежней версии Android: если телефонов было два, берётся самый старый, как раньше.
            val old = list("name = '$OLD'").minByOrNull { it.createdTime } ?: return CloudContent.Empty
            return content(old.id)?.let { CloudContent.Old(it) } ?: CloudContent.Empty
        }
        if (last.id == since) return CloudContent.Unchanged
        // Пропал между двумя запросами: его место занял новый.
        return CloudContent.Data(content(last.id) ?: throw CloudProblem.Changed, last.id)
    }

    override suspend fun write(data: ByteArray, replacing: String?): String {
        val last = versions().book.lastOrNull()
        if (last?.id != replacing) throw CloudProblem.Changed
        val properties = LinkedHashMap<String, String>()
        properties["n"] = ((last?.number ?: 0) + 1).toString()
        properties["next"] = newID()
        if (last != null) {
            properties["root"] = last.root
            properties["born"] = last.born
        }
        val new = create(BOOK, data, last?.next, properties)
        // Посмотреть ещё раз: другую книгу могли начать мигом раньше, или эта запись сильно опоздала.
        val now = versions()
        if (now.book.lastOrNull()?.id != new) {
            if (now.stray.any { it.id == new }) delete(new)
            throw CloudProblem.Changed
        }
        // Книга записана. Оставшееся не мешает и уберётся в другой раз.
        for (old in now.book.dropLast(KEPT)) {
            try {
                delete(old.id)
            } catch (e: CloudProblem) {
                continue
            }
        }
        return new
    }

    override suspend fun removeBook() {
        // Новейший уходит последним: до этого другие устройства видят книгу как есть, а не старую.
        // Повтор — если устройство записало посередине.
        repeat(3) {
            for (file in list("name = '$OLD'")) delete(file.id)
            val all = versions()
            if (all.book.isEmpty()) return
            for (file in all.stray + all.book) delete(file.id)
        }
    }

    // MARK: Фото

    private fun photoName(name: String) = "photo.$name"

    override suspend fun photo(name: String): ByteArray? {
        val file = list("name = '${quoted(photoName(name))}'").firstOrNull() ?: return null
        return content(file.id)
    }

    override suspend fun putPhoto(name: String, data: ByteArray) {
        // Фото под своим именем не меняется.
        if (list("name = '${quoted(photoName(name))}'").isNotEmpty()) return
        create(photoName(name), data, null, null)
    }

    override suspend fun removePhotos(names: List<String>) {
        if (names.isEmpty()) return
        val spare = names.map(::photoName).toSet()
        for (file in list("name != '$BOOK'")) if (file.name in spare) delete(file.id)
    }

    // MARK: Запросы

    private suspend fun list(query: String): List<Entry> {
        val all = mutableListOf<Entry>()
        var next: String? = null
        do {
            fun encoded(text: String) = URLEncoder.encode(text, "UTF-8")
            val address = "$FILES?spaces=appDataFolder&q=${encoded(query)}" +
                "&fields=${encoded("nextPageToken,files(id,name,createdTime,appProperties)")}&pageSize=1000" +
                (next?.let { "&pageToken=${encoded(it)}" } ?: "")
            val page = parse(send(DriveRequest("GET", address)))
            for (item in (page["files"] as? JsonArray).orEmpty()) {
                val file = item as? JsonObject ?: continue
                all += Entry(
                    file.text("id") ?: continue, file.text("name").orEmpty(), file.text("createdTime").orEmpty(),
                    file["appProperties"] as? JsonObject,
                )
            }
            next = page.text("nextPageToken")
        } while (next != null)
        return all
    }

    private suspend fun newID(): String {
        val answer = parse(send(DriveRequest("GET", "$FILES/generateIds?count=1&space=appDataFolder")))
        return ((answer["ids"] as? JsonArray)?.firstOrNull() as? JsonPrimitive)?.contentOrNull ?: throw CloudProblem.Busy
    }

    /** Null, когда файла уже нет. */
    private suspend fun content(id: String): ByteArray? = try {
        send(DriveRequest("GET", "$FILES/$id?alt=media"))
    } catch (e: Missing) {
        null
    }

    private suspend fun delete(id: String) {
        try {
            send(DriveRequest("DELETE", "$FILES/$id"))
        } catch (e: Missing) {
            // Уже удалён.
        }
    }

    private suspend fun create(name: String, data: ByteArray, id: String?, properties: Map<String, String>?): String {
        val head = buildJsonObject {
            if (id != null) put("id", id)
            put("name", name)
            putJsonArray("parents") { add(JsonPrimitive("appDataFolder")) }
            if (properties != null) putJsonObject("appProperties") { properties.forEach { (key, value) -> put(key, value) } }
        }
        val edge = "hamyon-" + UUID.randomUUID()
        val body = ByteArrayOutputStream()
        body.write("--$edge\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray())
        body.write(head.toString().toByteArray(Charsets.UTF_8))
        body.write("\r\n--$edge\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
        body.write(data)
        body.write("\r\n--$edge--".toByteArray())
        val answer = send(
            DriveRequest(
                "POST", "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id",
                mapOf("Content-Type" to "multipart/related; boundary=$edge"), body.toByteArray(),
            ),
        )
        return parse(answer).text("id") ?: throw CloudProblem.Busy
    }

    private suspend fun send(request: DriveRequest): ByteArray {
        var refused: String? = null
        while (true) {
            val token = me.token(refused)
            val reply = http.send(DriveRequest(request.method, request.url, request.headers + ("Authorization" to "Bearer $token"), request.body))
            when {
                reply.status in 200..299 -> return reply.body
                reply.status == 401 && refused == null -> refused = token
                reply.status == 404 -> throw Missing()
                else -> throw problem(reply.status, reply.body)
            }
        }
    }

    companion object {
        private const val BOOK = "book"
        /** Один файл прежней синхронизации Android. */
        private const val OLD = "hamyon.json"
        /** Старые версии остаются: опоздавшее устройство всё ещё встретит ту, к которой опоздало. */
        private const val KEPT = 3
        private const val FILES = "https://www.googleapis.com/drive/v3/files"

        private fun quoted(text: String) = text.replace("\\", "\\\\").replace("'", "\\'")

        fun problem(status: Int, body: ByteArray): CloudProblem {
            val error = runCatching { parse(body)["error"] as? JsonObject }.getOrNull()
            val reason = ((error?.get("errors") as? JsonArray)?.firstOrNull() as? JsonObject)?.text("reason").orEmpty()
            return when {
                status == 409 -> CloudProblem.Changed
                status == 401 || (status == 403 && reason == "insufficientPermissions") -> CloudProblem.NoAccount
                status == 403 && reason == "storageQuotaExceeded" -> CloudProblem.Full
                status == 429 || status >= 500 || (status == 403 && (reason == "rateLimitExceeded" || reason == "userRateLimitExceeded")) -> CloudProblem.Busy
                else -> CloudProblem.Other(error?.text("message").orEmpty(), status)
            }
        }
    }
}
