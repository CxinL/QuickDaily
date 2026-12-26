package com.quickdaily

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStampPolicyTest {

    @Test
    fun toolbarTimestampUsesCustomTimeTemplate() {
        val value = EditorStampPolicy.toolbarTimestampInsertion()
        assertTrue(
            "Expected '\\n#### 【HH:mm】 ', but was: $value",
            Regex("""\n#### 【\d{2}:\d{2}】 """).matches(value),
        )
    }

    @Test
    fun dateStampUsesCustomDateTemplate() {
        val value = EditorStampPolicy.dateInsertion()
        assertTrue(
            "Expected '\\n### 📝【yyyy-MM-dd 星期】', but was: $value",
            Regex("""\n### 📝【\d{4}-\d{2}-\d{2} .+】""").matches(value),
        )
    }

    @Test
    fun timestampInsertionCustomTemplateCombinesDateAndTime() {
        val value = EditorStampPolicy.timestampInsertion("custom_template")
        assertTrue(
            "Expected combined custom template with leading newline, but was: $value",
            value != null &&
                value.startsWith("\n") &&
                value.contains("### 📝【") &&
                value.contains("#### 【"),
        )
    }

    @Test
    fun timestampInsertionNoneReturnsNull() {
        assertEquals(null, EditorStampPolicy.timestampInsertion("none"))
    }
}