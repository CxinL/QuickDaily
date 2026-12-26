package com.quickdaily

import com.quickdaily.util.DateUtil
import androidx.compose.ui.text.TextRange

object EditorStampPolicy {
    /** Toolbar timestamp: 支持自定义格式，默认 24 小时制 HH:mm，后跟一个空格 */
    fun toolbarTimestampInsertion(customTimeFormat: String? = null): String {
        val fmt = customTimeFormat?.trim().takeUnless { it.isNullOrEmpty() } ?: "HH:mm"
        return "${DateUtil.nowTimeStr(fmt)} "
    }

    fun timestampInsertion(
        format: String,
        customTimeFormat: String? = null,
        customDateTimeFormat: String? = null,
    ): String? = when (format) {
        "none" -> null
        "time_only" -> {
            val fmt = customTimeFormat?.trim().takeUnless { it.isNullOrEmpty() }
            if (fmt != null) "${DateUtil.nowTimeStr(fmt)} " else "${DateUtil.nowTimeStr()} "
        }
        "time_only_seconds" -> {
            val fmt = customTimeFormat?.trim().takeUnless { it.isNullOrEmpty() } ?: "HH:mm:ss"
            "${DateUtil.nowTimeStr(fmt)} "
        }
        "list" -> "- "
        "ordered" -> "1. "
        "list_time" -> {
            val fmt = customTimeFormat?.trim().takeUnless { it.isNullOrEmpty() }
            if (fmt != null) "- ${DateUtil.nowTimeStr(fmt)} " else "- ${DateUtil.nowTimeStr()} "
        }
        "list_time_seconds" -> {
            val fmt = customTimeFormat?.trim().takeUnless { it.isNullOrEmpty() } ?: "HH:mm:ss"
            "- ${DateUtil.nowTimeStr(fmt)} "
        }
        "date_time" -> {
            val fmt = customDateTimeFormat?.trim().takeUnless { it.isNullOrEmpty() }
            if (fmt != null) "${DateUtil.nowTimeStr(fmt)} " else "${DateUtil.nowDateTimeChineseStr()} "
        }
        "list_date_time" -> {
            val fmt = customDateTimeFormat?.trim().takeUnless { it.isNullOrEmpty() }
            if (fmt != null) "- ${DateUtil.nowTimeStr(fmt)} " else "- ${DateUtil.nowDateTimeChineseStr()} "
        }
        else -> {
            // 允许设置里直接填写自定义格式，例如 yyyy-MM-dd HH:mm
            val custom = format.trim()
            if (custom.isNotEmpty()) "${DateUtil.nowTimeStr(custom)} " else "${DateUtil.nowTimeStr()} "
        }
    }

    fun dateInsertion(customDateFormat: String? = null): String {
        val fmt = customDateFormat?.trim().takeUnless { it.isNullOrEmpty() } ?: "YYYY-MM-DD"
        return "${DateUtil.todayStr(fmt)} "
    }
}

enum class EditorStampAction {
    TIMESTAMP,
    DATE_STAMP,
}

data class EditorStampToggleRecord(
    val action: EditorStampAction,
    val start: Int,
    val insertedText: String,
    val replacedText: String,
)

data class EditorStampToggleState(
    val record: EditorStampToggleRecord? = null,
) {
    fun clear(): EditorStampToggleState = EditorStampToggleState()

    fun toggle(
        text: String,
        selection: TextRange,
        action: EditorStampAction,
        insertion: String,
    ): Pair<EditorTextActionResult, EditorStampToggleState> {
        val existing = record
        if (existing != null && existing.action == action) {
            val end = existing.start + existing.insertedText.length
            if (existing.start >= 0 && end <= text.length &&
                text.substring(existing.start, end) == existing.insertedText
            ) {
                val restored = text.substring(0, existing.start) +
                    existing.replacedText +
                    text.substring(end)
                val restoredCursor = existing.start + existing.replacedText.length
                return EditorTextActionResult(
                    text = restored,
                    selection = TextRange(restoredCursor),
                ) to EditorStampToggleState()
            }
        }

        val start = selection.min.coerceIn(0, text.length)
        val end = selection.max.coerceIn(start, text.length)
        val result = EditorTextActionPolicy.insert(text, selection, insertion)
        return result to EditorStampToggleState(
            record = EditorStampToggleRecord(
                action = action,
                start = start,
                insertedText = insertion,
                replacedText = text.substring(start, end),
            )
        )
    }
}