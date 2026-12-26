package com.quickdaily

import com.quickdaily.util.DateUtil
import androidx.compose.ui.text.TextRange
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object EditorStampPolicy {
    private val CUSTOM_DATE_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd EEE", Locale.SIMPLIFIED_CHINESE)
    private val CUSTOM_TIME_FORMATTER =
        DateTimeFormatter.ofPattern("HH:mm", Locale.SIMPLIFIED_CHINESE)

    /** 你的日期模板实际输出：### 📝【2026-12-26 周六】 */
    fun customDateText(): String =
        "### 📝【${LocalDate.now().format(CUSTOM_DATE_FORMATTER)}】"

    /** 你的时间模板实际输出：#### 【04:21】 */
    fun customTimeText(): String =
        "#### 【${LocalDateTime.now().format(CUSTOM_TIME_FORMATTER)}】"

    /** 工具栏时间戳按钮 */
    fun toolbarTimestampInsertion(): String =
        "${customTimeText()} "

    fun timestampInsertion(format: String): String? = when (format) {
        "none" -> null
        "time_only" -> "${DateUtil.nowTimeStr()} "
        "time_only_seconds" -> "${DateUtil.nowTimeSecondsStr()} "
        "list" -> "- "
        "ordered" -> "1. "
        "list_time" -> "- ${DateUtil.nowTimeStr()} "
        "list_time_seconds" -> "- ${DateUtil.nowTimeSecondsStr()} "
        "date_time" -> "${DateUtil.nowDateTimeChineseStr()} "
        "list_date_time" -> "- ${DateUtil.nowDateTimeChineseStr()} "
        "custom_template" -> "${customDateText()}\n${customTimeText()} "
        else -> "${DateUtil.nowTimeStr()} "
    }

    /** 工具栏日期戳按钮 */
    fun dateInsertion(): String =
        customDateText()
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