package com.example.liuxueba.ui.common

import androidx.compose.runtime.saveable.listSaver

internal const val SEARCH_CHARACTER_LIMIT = 80

internal data class TextDraft(val input: String = "", val rejectedPaste: Boolean = false) {
    val text = input.trim { it.isWhitespace() || it == '\u0085' }
    val characterCount = text.codePointCount(0, text.length)

    fun updated(input: String, limit: Int): TextDraft {
        // Leave room for supplementary characters and padding, and keep saved drafts small.
        val editingLimit = limit * 2 + 128
        return if (input.length > editingLimit) copy(rejectedPaste = true) else TextDraft(input)
    }

    fun error(label: String, limit: Int, required: Boolean = false): String? = when {
        rejectedPaste || characterCount > limit -> "${label}最多 $limit 个字符"
        text.codePoints().anyMatch { it == 0 || it in 0xD800..0xDFFF } -> "${label}包含不支持的字符"
        required && input.isNotEmpty() && text.isEmpty() -> "${label}不能为空"
        else -> null
    }

    companion object {
        val Saver = listSaver<TextDraft, Any>(
            save = { listOf(it.input, it.rejectedPaste) },
            restore = { TextDraft(it[0] as String, it[1] as Boolean) }
        )
    }
}
