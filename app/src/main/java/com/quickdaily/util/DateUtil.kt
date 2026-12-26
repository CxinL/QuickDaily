package com.quickdaily.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object DateUtil {

    data class TemplaterResult(
        val format: String,
        val dayOffset: Long = 0
    )

    fun parseTemplaterFormat(raw: String): TemplaterResult {
        var s = raw.trim()

        if (s.startsWith("[[") && s.endsWith("]]")) {
            s = s.substring(2, s.length - 2).trim()
        }

        if (s.startsWith("<%") && s.endsWith("%>")) {
            s = s.substring(2, s.length - 2).trim()
        }

        val dateFuncRegex = Regex("""tp\.date\.(\w+)\s*\(\s*"([^"]*)"\s*(?:,\s*(\d+))?\s*\)""")
        val match = dateFuncRegex.find(s)
        if (match != null) {
            val funcName = match.groupValues[1]
            val formatStr = match.groupValues[2]
            val extraArg = match.groupValues[3]

            val offset = when (funcName) {
                "now" -> 0L
                "tomorrow" -> 1L
                "yesterday" -> -1L
                "weekday" -> {
                    val targetDay = extraArg.toIntOrNull()?.let {
                        DayOfWeek.of(((it - 1) % 7) + 1)
                    } ?: DayOfWeek.MONDAY
                    val today = LocalDate.now()
                    val next = today.with(TemporalAdjusters.next(targetDay))
                    java.time.temporal.ChronoUnit.DAYS.between(today, next)
                }
                else -> 0L
            }
            return TemplaterResult(formatStr, offset)
        }

        return TemplaterResult(raw)
    }

    /**
     * Moment/Obsidian 格式 → Java DateTimeFormatter 格式
     */
    fun convertObsidianFormat(format: String): String {
        return format
            .replace("dddd", "EEEE")
            .replace("ddd", "EEE")
            .replace("dd", "EEEEE")
            .replace("YYYY", "yyyy")
            .replace("WW", "ww")
            .replace("DD", "dd")
            .replace("D", "d")   // 修复单个 D 在 Java 中变成“年内第几天”的问题
            .replace("YY", "yy")
    }

    private fun shouldKeepWikiLink(raw: String): Boolean {
        val t = raw.trim()
        return t.startsWith("[[") && t.endsWith("]]")
    }

    private fun containsTimeToken(format: String): Boolean {
        return Regex("""[HhmsS]""").containsMatchIn(format)
    }

    /**
     * 用给定格式格式化日期/日期时间（支持 Templater 格式、日期偏移、[[ ]] 包裹）
     */
    fun dateStr(format: String, daysOffset: Long = 0L): String {
        val parsed = parseTemplaterFormat(format)
        val javaFormat = convertObsidianFormat(parsed.format)
        val totalOffset = parsed.dayOffset + daysOffset

        val baseDate = LocalDate.now().plusDays(totalOffset)
        val baseDateTime = LocalDateTime.now().plusDays(totalOffset)

        val formatted = try {
            if (containsTimeToken(parsed.format)) {
                baseDateTime.format(DateTimeFormatter.ofPattern(javaFormat))
            } else {
                baseDate.format(DateTimeFormatter.ofPattern(javaFormat))
            }
        } catch (_: Exception) {
            try {
                baseDateTime.format(DateTimeFormatter.ofPattern(javaFormat))
            } catch (_: Exception) {
                baseDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            }
        }

        return if (shouldKeepWikiLink(format)) "[[$formatted]]" else formatted
    }

    fun todayStr(format: String): String = dateStr(format)

    /**
     * 当前时间，可自定义格式，默认 HH:mm
     */
    fun nowTimeStr(format: String = "HH:mm"): String =
        formatDateTimeNow(format, "HH:mm")

    /**
     * 当前时间（带秒），可自定义格式，默认 HH:mm:ss
     */
    fun nowTimeSecondsStr(format: String = "HH:mm:ss"): String =
        formatDateTimeNow(format, "HH:mm:ss")

    /**
     * 当前日期时间，可自定义格式，默认 yyyy年M月d日 HH:mm
     */
    fun nowDateTimeChineseStr(format: String = "yyyy年M月d日 HH:mm"): String =
        formatDateTimeNow(format, "yyyy年M月d日 HH:mm")

    /**
     * 通用当前日期时间格式化
     */
    fun nowDateTimeStr(format: String): String =
        formatDateTimeNow(format, "yyyy-MM-dd HH:mm")

    private fun formatDateTimeNow(rawFormat: String, defaultFormat: String): String {
        val parsed = parseTemplaterFormat(rawFormat)
        val javaFormat = convertObsidianFormat(parsed.format)
        val keepWiki = shouldKeepWikiLink(rawFormat)

        val value = try {
            LocalDateTime.now().format(DateTimeFormatter.ofPattern(javaFormat))
        } catch (_: Exception) {
            LocalDateTime.now().format(DateTimeFormatter.ofPattern(defaultFormat))
        }

        return if (keepWiki) "[[$value]]" else value
    }
}