package com.lucianbc.receiptscan.domain.extract.rules

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

private const val DIGIT_MISTAKES = "[\\doO]"
private const val NOT_DIGIT_BEFORE = "(?<!$DIGIT_MISTAKES)"
private const val NOT_DIGIT_AFTER = "(?!$DIGIT_MISTAKES)"
private val fakeZeros = Regex("[Oo]")

val formats = mapOf(
    "(?<![\\da-zA-Z])(?:19|20)$DIGIT_MISTAKES{6}(?![\\da-zA-Z])" to "yyyyMMdd",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{2}/$DIGIT_MISTAKES{2}/$DIGIT_MISTAKES{4}$NOT_DIGIT_AFTER" to "dd/MM/yyyy",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{2}-$DIGIT_MISTAKES{2}-$DIGIT_MISTAKES{4}$NOT_DIGIT_AFTER" to "dd-MM-yyyy",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{2}\\.$DIGIT_MISTAKES{2}\\.$DIGIT_MISTAKES{4}$NOT_DIGIT_AFTER" to "dd.MM.yyyy",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{2}/$DIGIT_MISTAKES{2}/$DIGIT_MISTAKES{2}$NOT_DIGIT_AFTER" to "dd/MM/yy",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{2}-$DIGIT_MISTAKES{2}-$DIGIT_MISTAKES{2}$NOT_DIGIT_AFTER" to "dd-MM-yy",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{2}\\.$DIGIT_MISTAKES{2}\\.$DIGIT_MISTAKES{2}$NOT_DIGIT_AFTER" to "dd.MM.yy",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{4}/$DIGIT_MISTAKES{2}/$DIGIT_MISTAKES{2}$NOT_DIGIT_AFTER" to "yyyy/MM/dd",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{4}-$DIGIT_MISTAKES{2}-$DIGIT_MISTAKES{2}$NOT_DIGIT_AFTER" to "yyyy-MM-dd",
    "$NOT_DIGIT_BEFORE$DIGIT_MISTAKES{4}\\.$DIGIT_MISTAKES{2}\\.$DIGIT_MISTAKES{2}$NOT_DIGIT_AFTER" to "yyyy.MM.dd"
)

fun findDatesWithPatterns(searchedString: String): Sequence<Date> {
    var results = sequenceOf<Pair<String, String>>()
    for ((regex, format) in formats) {
        val result = regex.toRegex().findAll(searchedString)
        val seq = result.map { it.value.replace(fakeZeros, "0") to format }
        results += seq
    }

    val now = Date()

    return results
        .mapNotNull {
            try {
                val parser = SimpleDateFormat(it.second, Locale.US).apply {
                    isLenient = false
                }
                parser.parse(it.first)
            } catch (e: ParseException) {
                null
            }
        }
        .sortedBy { abs(it.time - now.time) }
}

fun Date?.show(): String = if (this != null) SimpleDateFormat("dd-MM-yyyy", Locale.US).format(this) else ""
