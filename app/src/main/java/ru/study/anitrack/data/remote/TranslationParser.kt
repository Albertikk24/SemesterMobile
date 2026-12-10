package ru.study.anitrack.data.remote

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Разбор ответа Google Translate и нарезка длинных описаний на куски.
 *
 * Формат ответа — вложенные массивы: [[["перевод","оригинал",...], ...], ...].
 * Каждый элемент первого массива — одно предложение.
 */
object TranslationParser {

    /** Достаёт склеенный перевод из JSON-ответа. null — если формат неожиданный. */
    fun parse(response: JsonElement): String? {
        val sentences = response as? JsonArray ?: return null
        val parts = sentences.firstOrNull() as? JsonArray ?: return null
        val text = parts.mapNotNull { part ->
            val sentence = part as? JsonArray ?: return@mapNotNull null
            (sentence.firstOrNull() as? JsonPrimitive)
                ?.takeIf { it.isString }
                ?.content
        }.joinToString(separator = "")
        return text.trim().takeIf { it.isNotEmpty() }
    }

    /**
     * Режет текст по предложениям так, чтобы кусок не превышал [maxLength]:
     * длинная строка в query-параметре упирается в лимит URL.
     */
    fun chunks(text: String, maxLength: Int = MAX_CHUNK_LENGTH): List<String> {
        if (text.length <= maxLength) return listOf(text)

        val sentences = text.split(SENTENCE_BOUNDARY).filter { it.isNotBlank() }
        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotBlank()) {
                chunks += current.toString().trim()
                current.clear()
            }
        }

        sentences.forEach { sentence ->
            when {
                sentence.length > maxLength -> {
                    flush()
                    // Одно гигантское «предложение» (без точек) режем жёстко.
                    sentence.chunked(maxLength).forEach { chunks += it }
                }

                current.length + sentence.length + 1 > maxLength -> {
                    flush()
                    current.append(sentence)
                }

                else -> {
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(sentence)
                }
            }
        }
        flush()
        return chunks
    }

    private val SENTENCE_BOUNDARY = Regex("(?<=[.!?…])\\s+")
    private const val MAX_CHUNK_LENGTH = 1600
}
