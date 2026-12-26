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

    // \u200B 零宽空格防止 trim 把前面的换行裁掉；\n\n 用来生成空行
    private const val LEADING_GAP = "\u200B\n\n"

    fun customDateRaw(): String =
        "### 📝【${LocalDate.now().format(CUSTOM_DATE_FORMATTER)}】"

    fun customTimeRaw(): String =
        "#### 【${LocalDateTime.now().format(CUSTOM_TIME_FORMATTER)}】"

    fun customDateText(): String = "$LEADING_GAP${customDateRaw()}"

    fun customTimeText(): String = "$LEADING_GAP${customTimeRaw()}"

    /** 工具栏时间戳按钮 */
    fun toolbarTimestampInsertion(): String =
        "${customTimeText()} "

    fun timestampInsertion(format: String): String? = when (format) {
        "none" -> null
        "time_only" -> "${customTimeText()} "
        "time_only_seconds" -> "${customTimeText()} "
        "list" -> "- "
        "ordered" -> "1. "
        "list_time" -> "$LEADING_GAP- ${customTimeRaw()} "
        "list_time_seconds" -> "$LEADING_GAP- ${customTimeRaw()} "
        "date_time" -> "$LEADING_GAP${customDateRaw()}\n${customTimeRaw()} "
        "list_date_time" -> "$LEADING_GAP- ${customDateRaw()}\n${customTimeRaw()} "
        "custom_template" -> "$LEADING_GAP${customDateRaw()}\n${customTimeRaw()} "
        else -> "${customTimeText()} "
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