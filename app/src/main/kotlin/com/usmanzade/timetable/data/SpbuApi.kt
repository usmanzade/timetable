package com.usmanzade.timetable.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

class ApiException(val code: Int) : IOException("HTTP $code")

class MalformedResponseException : IOException("Malformed response")

object SpbuApi {
    private const val BASE = "https://timetable.spbu.ru/api/v1/"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    private suspend fun get(path: String): JsonElement = withContext(Dispatchers.IO) {
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "ru")
            setRequestProperty("User-Agent", "SPbU-Timetable-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw ApiException(code)
            Json.parseToJsonElement(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (_: SerializationException) {
            throw MalformedResponseException()
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    suspend fun divisions(): List<Division> = ApiParser.divisions(get("study/divisions"))

    suspend fun levels(alias: String): List<StudyLevel> =
        ApiParser.levels(get("study/divisions/${encode(alias)}/programs/levels"))

    suspend fun groups(programId: Long): List<GroupInfo> = ApiParser.groups(get("programs/$programId/groups"))

    suspend fun searchEducators(query: String): List<EducatorInfo> =
        listOf(query, query.replace('ё', 'е').replace('Ё', 'Е'))
            .distinct()
            .flatMap { ApiParser.educators(get("educators/search/${encode(it)}")) }
            .distinctBy { it.id }

    suspend fun events(subject: Subject, from: LocalDate, to: LocalDate): List<Lesson> {
        val owner = when (subject.kind) {
            Subject.Kind.GROUP -> "groups"
            Subject.Kind.EDUCATOR -> "educators"
        }
        val exclusiveEnd = to.plusDays(1)
        return ApiParser.lessons(get("$owner/${subject.id}/events/$from/$exclusiveEnd"))
            .filter { it.date in from..to }
    }
}
