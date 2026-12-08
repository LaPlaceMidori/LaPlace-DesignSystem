package com.laplace.ui.patterns

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.laplace.ui.components.LaPlaceDivider
import com.laplace.ui.theme.LaPlaceRadius
import com.laplace.ui.theme.LocalLaPlaceTokens
import com.laplace.ui.theme.tabular
import kotlinx.coroutines.delay
import java.util.Locale

// ============================================================================
// Pure-Kotlin Markdown AST (JVM unit-testable without Android runtime)
// ============================================================================

/**
 * Column alignment parsed from a GFM table separator row (`:---`, `:---:`, `---:`).
 */
enum class LaPlaceMarkdownAlignment {
    START,
    CENTER,
    END
}

/**
 * Pure-Kotlin inline Markdown AST node.
 */
@Immutable
sealed interface LaPlaceInlineSpan {
    @Immutable
    data class Text(val text: String) : LaPlaceInlineSpan

    @Immutable
    data class Bold(val children: List<LaPlaceInlineSpan>) : LaPlaceInlineSpan

    @Immutable
    data class Italic(val children: List<LaPlaceInlineSpan>) : LaPlaceInlineSpan

    @Immutable
    data class BoldItalic(val children: List<LaPlaceInlineSpan>) : LaPlaceInlineSpan

    @Immutable
    data class Strikethrough(val children: List<LaPlaceInlineSpan>) : LaPlaceInlineSpan

    @Immutable
    data class Code(val code: String) : LaPlaceInlineSpan

    @Immutable
    data class Link(
        val label: List<LaPlaceInlineSpan>,
        val url: String
    ) : LaPlaceInlineSpan
}

/**
 * Single item inside a [LaPlaceMarkdownBlock.ListBlock], supporting unordered, ordered,
 * task-list checkboxes (`- [ ]` / `- [x]`), and nested indentation.
 */
@Immutable
data class LaPlaceMarkdownListItem(
    val indentLevel: Int = 0,
    val ordered: Boolean = false,
    val marker: String = "•",
    val checked: Boolean? = null,
    val text: String,
    val spans: List<LaPlaceInlineSpan> = parseLaPlaceInlineMarkdown(text)
)

/**
 * Pure-Kotlin block-level Markdown AST node.
 */
@Immutable
sealed interface LaPlaceMarkdownBlock {
    @Immutable
    data class Heading(
        val level: Int,
        val text: String,
        val spans: List<LaPlaceInlineSpan> = parseLaPlaceInlineMarkdown(text)
    ) : LaPlaceMarkdownBlock

    @Immutable
    data class Paragraph(
        val text: String,
        val spans: List<LaPlaceInlineSpan> = parseLaPlaceInlineMarkdown(text)
    ) : LaPlaceMarkdownBlock

    @Immutable
    data class ListBlock(
        val items: List<LaPlaceMarkdownListItem>
    ) : LaPlaceMarkdownBlock

    @Immutable
    data class Blockquote(
        val blocks: List<LaPlaceMarkdownBlock>
    ) : LaPlaceMarkdownBlock

    @Immutable
    data class CodeBlock(
        val language: String?,
        val code: String
    ) : LaPlaceMarkdownBlock

    @Immutable
    data class Table(
        val headers: List<String>,
        val alignments: List<LaPlaceMarkdownAlignment>,
        val rows: List<List<String>>,
        val headerSpans: List<List<LaPlaceInlineSpan>> = headers.map { parseLaPlaceInlineMarkdown(it) },
        val rowSpans: List<List<List<LaPlaceInlineSpan>>> = rows.map { row ->
            row.map { parseLaPlaceInlineMarkdown(it) }
        }
    ) : LaPlaceMarkdownBlock

    @Immutable
    data object HorizontalRule : LaPlaceMarkdownBlock
}

/**
 * Extracts plain text (with Markdown formatting syntax stripped) from parsed inline spans.
 */
fun List<LaPlaceInlineSpan>.toPlainText(): String {
    if (isEmpty()) return ""
    val sb = StringBuilder()
    appendPlainText(sb)
    return sb.toString()
}

private fun List<LaPlaceInlineSpan>.appendPlainText(sb: StringBuilder) {
    for (span in this) {
        when (span) {
            is LaPlaceInlineSpan.Text -> sb.append(span.text)
            is LaPlaceInlineSpan.Bold -> span.children.appendPlainText(sb)
            is LaPlaceInlineSpan.Italic -> span.children.appendPlainText(sb)
            is LaPlaceInlineSpan.BoldItalic -> span.children.appendPlainText(sb)
            is LaPlaceInlineSpan.Strikethrough -> span.children.appendPlainText(sb)
            is LaPlaceInlineSpan.Code -> sb.append(span.code)
            is LaPlaceInlineSpan.Link -> span.label.appendPlainText(sb)
        }
    }
}

// ============================================================================
// Pure-Kotlin Block Parser
// ============================================================================

private const val MAX_BLOCK_DEPTH = 4
private const val MAX_INLINE_DEPTH = 8

private val ATX_HEADING_REGEX = Regex("""^ {0,3}(#{1,6})\s+(.+?)\s*$""")
private val UNORDERED_LIST_REGEX = Regex("""^([ \t]*)([-*+•])\s+(.*)$""")
private val ORDERED_LIST_REGEX = Regex("""^([ \t]*)(\d{1,9}[.)])\s+(.*)$""")
private val CHECKLIST_PREFIX_REGEX = Regex("""^\[([ xX])]\s+(.*)$""")
private val TABLE_ALIGNMENT_CELL_REGEX = Regex("""^:?-{1,}:?$""")

/**
 * Parses common LLM / GFM Markdown into an immutable block AST.
 * Pure Kotlin: safe to execute in standard JVM unit tests without Android runtime.
 */
fun parseLaPlaceMarkdown(raw: String): List<LaPlaceMarkdownBlock> {
    if (raw.isBlank()) return emptyList()
    return parseMarkdownBlocksInternal(raw, depth = 0)
}

private fun parseMarkdownBlocksInternal(raw: String, depth: Int): List<LaPlaceMarkdownBlock> {
    val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
    val lines = normalized.split("\n")
    val result = mutableListOf<LaPlaceMarkdownBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // 1. Fenced code block (``` or ~~~, 3+ chars)
        val fenceOpen = parseCodeFenceOpen(line)
        if (fenceOpen != null) {
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !isCodeFenceClose(lines[i], fenceOpen.fenceChar, fenceOpen.fenceLength)) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++ // consume closing fence
            result.add(
                LaPlaceMarkdownBlock.CodeBlock(
                    language = fenceOpen.language,
                    code = codeLines.joinToString("\n")
                )
            )
            continue
        }

        // 2. ATX Heading (# .. ######)
        val heading = parseHeadingLine(line)
        if (heading != null) {
            result.add(heading)
            i++
            continue
        }

        // 3. Horizontal rule (---, ***, ___) — checked before list items so `* * *` / `- - -` win
        if (isHorizontalRuleLine(line)) {
            result.add(LaPlaceMarkdownBlock.HorizontalRule)
            i++
            continue
        }

        // 4. GFM Table (header row + separator row, with or without outer pipes)
        val tableHeader = tryParseTableHeader(lines, i)
        if (tableHeader != null) {
            val colCount = tableHeader.headers.size
            i += 2
            val bodyRows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowLine = lines[i]
                val rowTrimmed = rowLine.trim()
                if (rowTrimmed.isEmpty() ||
                    !rowTrimmed.contains('|') ||
                    parseCodeFenceOpen(rowLine) != null ||
                    parseHeadingLine(rowLine) != null ||
                    isHorizontalRuleLine(rowLine) ||
                    isBlockquoteLine(rowLine)
                ) {
                    break
                }
                val parsedRow = splitTableRow(rowTrimmed)
                val normalizedRow = normalizeRowColumns(parsedRow, colCount)
                bodyRows.add(normalizedRow)
                i++
            }
            result.add(
                LaPlaceMarkdownBlock.Table(
                    headers = tableHeader.headers,
                    alignments = tableHeader.alignments,
                    rows = bodyRows
                )
            )
            continue
        }

        // 5. Blockquote (> ...)
        if (isBlockquoteLine(line)) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && isBlockquoteLine(lines[i])) {
                quoteLines.add(stripBlockquotePrefix(lines[i]))
                i++
            }
            val innerRaw = quoteLines.joinToString("\n")
            val nestedBlocks = if (depth < MAX_BLOCK_DEPTH) {
                parseMarkdownBlocksInternal(innerRaw, depth + 1)
            } else {
                listOf(LaPlaceMarkdownBlock.Paragraph(innerRaw.trim()))
            }
            if (nestedBlocks.isNotEmpty()) {
                result.add(LaPlaceMarkdownBlock.Blockquote(nestedBlocks))
            }
            continue
        }

        // 6. Unordered / Ordered / Checklist / Nested List block
        val firstListItem = parseListItemHeader(line)
        if (firstListItem != null) {
            val items = mutableListOf<LaPlaceMarkdownListItem>()
            val indentStack = ArrayDeque<Int>()
            while (i < lines.size) {
                val curLine = lines[i]
                if (curLine.isBlank() || isHorizontalRuleLine(curLine)) break
                val parsed = parseListItemHeader(curLine) ?: break

                while (indentStack.isNotEmpty() && parsed.indentWidth < indentStack.last()) {
                    indentStack.removeLast()
                }
                if (indentStack.isEmpty() || parsed.indentWidth > indentStack.last()) {
                    indentStack.addLast(parsed.indentWidth)
                }
                val level = (indentStack.size - 1).coerceAtLeast(0)

                val itemLines = mutableListOf(parsed.content)
                i++

                // Collect soft-wrapped continuation lines belonging to this list item
                while (i < lines.size) {
                    val nextLine = lines[i]
                    val nextTrimmed = nextLine.trim()
                    if (nextTrimmed.isEmpty() ||
                        parseListItemHeader(nextLine) != null ||
                        parseCodeFenceOpen(nextLine) != null ||
                        parseHeadingLine(nextLine) != null ||
                        isHorizontalRuleLine(nextLine) ||
                        isBlockquoteLine(nextLine) ||
                        tryParseTableHeader(lines, i) != null
                    ) {
                        break
                    }
                    // Indented continuation line (or lazy continuation right below item)
                    if (countLeadingSpaces(nextLine) >= 2 || nextLine.startsWith("\t")) {
                        itemLines.add(nextTrimmed)
                        i++
                    } else {
                        break
                    }
                }

                val mergedText = mergeParagraphLines(itemLines)
                items.add(
                    LaPlaceMarkdownListItem(
                        indentLevel = level,
                        ordered = parsed.ordered,
                        marker = parsed.marker,
                        checked = parsed.checked,
                        text = mergedText
                    )
                )
            }
            if (items.isNotEmpty()) {
                result.add(LaPlaceMarkdownBlock.ListBlock(items))
            }
            continue
        }

        // 7. Paragraph (merge soft-wrapped lines until blank line or next block start)
        val paraLines = mutableListOf<String>()
        while (i < lines.size) {
            val curLine = lines[i]
            if (curLine.isBlank()) break
            if (paraLines.isNotEmpty() && isBlockStart(lines, i)) break
            paraLines.add(curLine)
            i++
        }
        if (paraLines.isNotEmpty()) {
            val merged = mergeParagraphLines(paraLines)
            if (merged.isNotEmpty()) {
                result.add(LaPlaceMarkdownBlock.Paragraph(merged))
            }
        } else {
            // Safety progress guarantee
            i++
        }
    }

    return result
}

private data class CodeFenceOpen(
    val fenceChar: Char,
    val fenceLength: Int,
    val language: String?
)

private fun parseCodeFenceOpen(line: String): CodeFenceOpen? {
    val leading = countLeadingSpaces(line)
    if (leading > 3) return null
    val s = line.trimStart()
    if (s.length < 3) return null
    val ch = s[0]
    if (ch != '`' && ch != '~') return null
    var len = 0
    while (len < s.length && s[len] == ch) len++
    if (len < 3) return null
    val info = s.substring(len).trim()
    // Backtick fence info string cannot contain backticks (prevents ```inline``` from opening a fence)
    if (ch == '`' && info.contains('`')) return null
    val language = info.split(Regex("""\s+"""), limit = 2).firstOrNull()?.takeIf { it.isNotEmpty() }
    return CodeFenceOpen(fenceChar = ch, fenceLength = len, language = language)
}

private fun isCodeFenceClose(line: String, fenceChar: Char, minLength: Int): Boolean {
    if (countLeadingSpaces(line) > 3) return false
    val s = line.trim()
    if (s.length < minLength) return false
    return s.all { it == fenceChar }
}

private fun parseHeadingLine(line: String): LaPlaceMarkdownBlock.Heading? {
    val match = ATX_HEADING_REGEX.matchEntire(line) ?: return null
    val level = match.groupValues[1].length.coerceIn(1, 6)
    var content = match.groupValues[2].trim()
    // Strip optional CommonMark closing ` ###` sequence when preceded by whitespace
    val closingMatch = Regex("""^(.*\S)\s+#+$""").matchEntire(content)
    if (closingMatch != null) {
        content = closingMatch.groupValues[1].trimEnd()
    }
    if (content.isEmpty()) return null
    return LaPlaceMarkdownBlock.Heading(level = level, text = content)
}

private fun isHorizontalRuleLine(line: String): Boolean {
    if (countLeadingSpaces(line) > 3) return false
    val s = line.trim()
    if (s.length < 3) return false
    val first = s[0]
    if (first != '-' && first != '*' && first != '_') return false
    var count = 0
    for (ch in s) {
        when (ch) {
            first -> count++
            ' ', '\t' -> Unit
            else -> return false
        }
    }
    return count >= 3
}

private fun isBlockquoteLine(line: String): Boolean {
    if (countLeadingSpaces(line) > 3) return false
    return line.trimStart().startsWith(">")
}

private fun stripBlockquotePrefix(line: String): String {
    val afterGt = line.trimStart().removePrefix(">")
    return if (afterGt.startsWith(' ')) afterGt.substring(1) else afterGt
}

private data class ParsedTableHeader(
    val headers: List<String>,
    val alignments: List<LaPlaceMarkdownAlignment>
)

private fun tryParseTableHeader(lines: List<String>, index: Int): ParsedTableHeader? {
    if (index + 1 >= lines.size) return null
    val headerLine = lines[index].trim()
    val sepLine = lines[index + 1].trim()
    if (headerLine.isEmpty() || sepLine.isEmpty()) return null
    if (!headerLine.contains('|') || !sepLine.contains('|')) return null

    val sepCells = splitTableRow(sepLine)
    if (sepCells.isEmpty()) return null
    if (sepCells.any { !TABLE_ALIGNMENT_CELL_REGEX.matches(it) }) return null

    val headerCells = splitTableRow(headerLine)
    if (headerCells.isEmpty()) return null

    // Require header and separator column counts to be compatible
    if (headerCells.size != sepCells.size) {
        // Still allow if both have >= 2 columns and differ only by accidental trailing pipe
        if (headerCells.size < 2 || sepCells.size < 2) return null
    }

    val colCount = headerCells.size
    val alignments = List(colCount) { idx ->
        val cell = sepCells.getOrNull(idx) ?: "---"
        val left = cell.startsWith(':')
        val right = cell.endsWith(':')
        when {
            left && right -> LaPlaceMarkdownAlignment.CENTER
            right -> LaPlaceMarkdownAlignment.END
            else -> LaPlaceMarkdownAlignment.START
        }
    }
    return ParsedTableHeader(headers = headerCells, alignments = alignments)
}

/**
 * Splits a GFM table row into trimmed cells while preserving `\|` escaped pipes
 * and `|` characters inside inline backtick code spans.
 */
internal fun splitTableRow(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith('|')) s = s.substring(1)
    if (s.endsWith('|') && !isEscapedAt(s, s.lastIndex)) {
        s = s.substring(0, s.lastIndex)
    }

    val cells = mutableListOf<String>()
    val current = StringBuilder()
    var i = 0
    var inCodeTicks = 0

    while (i < s.length) {
        val ch = s[i]
        if (ch == '\\' && inCodeTicks == 0 && i + 1 < s.length && s[i + 1] == '|') {
            current.append('|')
            i += 2
            continue
        }
        if (ch == '`') {
            var tickCount = 0
            while (i + tickCount < s.length && s[i + tickCount] == '`') tickCount++
            if (inCodeTicks == 0) {
                inCodeTicks = tickCount
            } else if (inCodeTicks == tickCount) {
                inCodeTicks = 0
            }
            repeat(tickCount) { current.append('`') }
            i += tickCount
            continue
        }
        if (ch == '|' && inCodeTicks == 0) {
            cells.add(current.toString().trim())
            current.clear()
            i++
            continue
        }
        current.append(ch)
        i++
    }
    cells.add(current.toString().trim())
    return cells
}

private fun isEscapedAt(s: String, index: Int): Boolean {
    var backslashes = 0
    var j = index - 1
    while (j >= 0 && s[j] == '\\') {
        backslashes++
        j--
    }
    return backslashes % 2 == 1
}

private fun normalizeRowColumns(row: List<String>, colCount: Int): List<String> =
    when {
        row.size == colCount -> row
        row.size < colCount -> row + List(colCount - row.size) { "" }
        else -> row.take(colCount)
    }

private data class ParsedListItemHeader(
    val indentWidth: Int,
    val ordered: Boolean,
    val marker: String,
    val checked: Boolean?,
    val content: String
)

private fun parseListItemHeader(line: String): ParsedListItemHeader? {
    val unordered = UNORDERED_LIST_REGEX.matchEntire(line)
    if (unordered != null) {
        val indentWidth = measureIndentWidth(unordered.groupValues[1])
        val rawContent = unordered.groupValues[3]
        val checklist = CHECKLIST_PREFIX_REGEX.matchEntire(rawContent)
        return if (checklist != null) {
            val isChecked = checklist.groupValues[1].equals("x", ignoreCase = true)
            ParsedListItemHeader(
                indentWidth = indentWidth,
                ordered = false,
                marker = "•",
                checked = isChecked,
                content = checklist.groupValues[2]
            )
        } else {
            ParsedListItemHeader(
                indentWidth = indentWidth,
                ordered = false,
                marker = "•",
                checked = null,
                content = rawContent
            )
        }
    }

    val ordered = ORDERED_LIST_REGEX.matchEntire(line)
    if (ordered != null) {
        return ParsedListItemHeader(
            indentWidth = measureIndentWidth(ordered.groupValues[1]),
            ordered = true,
            marker = ordered.groupValues[2],
            checked = null,
            content = ordered.groupValues[3]
        )
    }

    return null
}

private fun isBlockStart(lines: List<String>, index: Int): Boolean {
    val line = lines[index]
    return parseCodeFenceOpen(line) != null ||
        parseHeadingLine(line) != null ||
        isHorizontalRuleLine(line) ||
        isBlockquoteLine(line) ||
        parseListItemHeader(line) != null ||
        tryParseTableHeader(lines, index) != null
}

private fun countLeadingSpaces(line: String): Int {
    var count = 0
    for (ch in line) {
        if (ch == ' ') count++ else break
    }
    return count
}

private fun measureIndentWidth(ws: String): Int {
    var width = 0
    for (ch in ws) {
        width += if (ch == '\t') 4 else 1
    }
    return width
}

/**
 * Merges soft-wrapped paragraph lines naturally:
 * - Lines ending in two spaces (`  `) or a trailing backslash (`\`) become hard line breaks (`\n`).
 * - Adjacent CJK lines join seamlessly without inserting a stray ASCII space.
 * - Latin / mixed lines join with a single space.
 */
private fun mergeParagraphLines(rawLines: List<String>): String {
    if (rawLines.isEmpty()) return ""
    val sb = StringBuilder()
    rawLines.forEachIndexed { idx, rawLine ->
        val hasTrailingTwoSpaces = rawLine.endsWith("  ")
        val trimmed = rawLine.trim()
        val hasTrailingBackslash = !hasTrailingTwoSpaces && trimmed.endsWith("\\") && !trimmed.endsWith("\\\\")
        val cleanLine = if (hasTrailingBackslash) trimmed.dropLast(1).trimEnd() else trimmed

        if (idx > 0 && cleanLine.isNotEmpty() && sb.isNotEmpty() && sb.last() != '\n') {
            val prevChar = sb.last()
            val nextChar = cleanLine.first()
            if (isCjkOrFullwidth(prevChar) && isCjkOrFullwidth(nextChar)) {
                // Seamless CJK continuation without injecting an ASCII space
            } else {
                sb.append(' ')
            }
        }
        sb.append(cleanLine)
        if (idx < rawLines.lastIndex && (hasTrailingTwoSpaces || hasTrailingBackslash)) {
            sb.append('\n')
        }
    }
    return sb.toString()
}

private fun isCjkOrFullwidth(ch: Char): Boolean {
    val code = ch.code
    return (code in 0x3000..0x303F) || // CJK Symbols & Punctuation
        (code in 0x3040..0x30FF) ||    // Hiragana & Katakana
        (code in 0x3400..0x4DBF) ||    // CJK Extension A
        (code in 0x4E00..0x9FFF) ||    // CJK Unified Ideographs
        (code in 0xF900..0xFAFF) ||    // CJK Compatibility Ideographs
        (code in 0xFF00..0xFFEF)       // Fullwidth forms & punctuation
}

// ============================================================================
// Pure-Kotlin Inline Parser (CJK-safe, snake_case-safe, recursive)
// ============================================================================

/**
 * Parses inline Markdown spans (`**bold**`, `__bold__`, `*italic*`, `_italic_`,
 * `***bold italic***`, `~~strikethrough~~`, `` `code` ``, `[label](url)`, bare `https://...`,
 * and backslash escapes).
 *
 * Specifically designed to handle CJK characters and CJK punctuation (`。`, `：`, `，`, `、`,
 * `（`, `）`, `「`, `」`) directly adjacent to delimiters without leaving stray `*` characters,
 * while preserving ASCII snake_case identifiers like `foo_bar_baz`.
 */
fun parseLaPlaceInlineMarkdown(raw: String): List<LaPlaceInlineSpan> {
    if (raw.isEmpty()) return emptyList()
    return parseInlineInternal(raw, depth = 0)
}

private fun parseInlineInternal(raw: String, depth: Int): List<LaPlaceInlineSpan> {
    val out = mutableListOf<LaPlaceInlineSpan>()
    var i = 0
    val n = raw.length

    while (i < n) {
        val ch = raw[i]

        // 1. Backslash escape
        if (ch == '\\' && i + 1 < n && isEscapableMarkdownPunctuation(raw[i + 1])) {
            appendTextSpan(out, raw[i + 1].toString())
            i += 2
            continue
        }

        // 2. Inline code span (1+ backticks)
        if (ch == '`') {
            var tickCount = 0
            while (i + tickCount < n && raw[i + tickCount] == '`') tickCount++
            val close = findClosingBackticks(raw, i + tickCount, tickCount)
            if (close != -1) {
                var code = raw.substring(i + tickCount, close)
                if (code.length >= 2 && code.startsWith(' ') && code.endsWith(' ') && code.any { it != ' ' }) {
                    code = code.substring(1, code.length - 1)
                }
                out.add(LaPlaceInlineSpan.Code(code))
                i = close + tickCount
            } else {
                appendTextSpan(out, raw.substring(i, i + tickCount))
                i += tickCount
            }
            continue
        }

        // 3. Markdown image ![alt](url) -> graceful link / alt text fallback
        if (ch == '!' && i + 1 < n && raw[i + 1] == '[' && depth < MAX_INLINE_DEPTH) {
            val link = parseBracketedLink(raw, i + 1)
            if (link != null) {
                val altSpans = if (link.labelRaw.isNotBlank()) {
                    parseInlineInternal(link.labelRaw, depth + 1)
                } else {
                    listOf(LaPlaceInlineSpan.Text(link.url))
                }
                if (link.url.startsWith("http://") || link.url.startsWith("https://")) {
                    out.add(LaPlaceInlineSpan.Link(label = altSpans, url = link.url))
                } else {
                    altSpans.forEach { span ->
                        if (span is LaPlaceInlineSpan.Text) appendTextSpan(out, span.text) else out.add(span)
                    }
                }
                i = link.nextIndex
                continue
            }
        }

        // 4. Markdown link [label](url)
        if (ch == '[' && depth < MAX_INLINE_DEPTH) {
            val link = parseBracketedLink(raw, i)
            if (link != null) {
                val labelSpans = if (link.labelRaw.isNotEmpty()) {
                    parseInlineInternal(link.labelRaw, depth + 1)
                } else {
                    listOf(LaPlaceInlineSpan.Text(link.url))
                }
                out.add(LaPlaceInlineSpan.Link(label = labelSpans, url = link.url))
                i = link.nextIndex
                continue
            }
        }

        // 5. Bare HTTP(S) autolink
        if (ch == 'h' &&
            (raw.startsWith("https://", i) || raw.startsWith("http://", i)) &&
            (i == 0 || !isAsciiWordChar(raw[i - 1]))
        ) {
            val url = extractBareUrl(raw, i)
            if (url != null) {
                out.add(
                    LaPlaceInlineSpan.Link(
                        label = listOf(LaPlaceInlineSpan.Text(url)),
                        url = url
                    )
                )
                i += url.length
                continue
            }
        }

        // 6. Strikethrough ~~...~~
        if (ch == '~' && depth < MAX_INLINE_DEPTH && i + 2 < n && raw[i + 1] == '~') {
            if (!raw[i + 2].isWhitespace() && raw[i + 2] != '~') {
                val close = findClosingTildePair(raw, i + 2)
                if (close != -1) {
                    val inner = raw.substring(i + 2, close)
                    out.add(LaPlaceInlineSpan.Strikethrough(parseInlineInternal(inner, depth + 1)))
                    i = close + 2
                    continue
                }
            }
            appendTextSpan(out, "~~")
            i += 2
            continue
        }

        // 7. Asterisk emphasis: ***, **, *
        if (ch == '*' && depth < MAX_INLINE_DEPTH) {
            var runLen = 0
            while (i + runLen < n && raw[i + runLen] == '*') runLen++

            when (runLen) {
                3 -> {
                    val canOpen = i + 3 < n && !raw[i + 3].isWhitespace()
                    val closeTriple = if (canOpen) findClosingTripleAsterisk(raw, i + 3) else -1
                    if (closeTriple != -1) {
                        val inner = raw.substring(i + 3, closeTriple)
                        out.add(LaPlaceInlineSpan.BoldItalic(parseInlineInternal(inner, depth + 1)))
                        i = closeTriple + 3
                        continue
                    }
                    // Handle ***bold** and italic*
                    val closeSingle = if (canOpen) findClosingSingleAsterisk(raw, i + 1) else -1
                    if (closeSingle != -1) {
                        val inner = raw.substring(i + 1, closeSingle)
                        out.add(LaPlaceInlineSpan.Italic(parseInlineInternal(inner, depth + 1)))
                        i = closeSingle + 1
                        continue
                    }
                    // Handle ***italic* and bold**
                    val closeDouble = if (canOpen) findClosingDoubleAsterisk(raw, i + 2) else -1
                    if (closeDouble != -1) {
                        val inner = raw.substring(i + 2, closeDouble)
                        out.add(LaPlaceInlineSpan.Bold(parseInlineInternal(inner, depth + 1)))
                        i = closeDouble + 2
                        continue
                    }
                    appendTextSpan(out, "***")
                    i += 3
                    continue
                }
                2 -> {
                    val canOpen = i + 2 < n && !raw[i + 2].isWhitespace()
                    val close = if (canOpen) findClosingDoubleAsterisk(raw, i + 2) else -1
                    if (close != -1) {
                        val inner = raw.substring(i + 2, close)
                        out.add(LaPlaceInlineSpan.Bold(parseInlineInternal(inner, depth + 1)))
                        i = close + 2
                    } else {
                        appendTextSpan(out, "**")
                        i += 2
                    }
                    continue
                }
                1 -> {
                    val canOpen = i + 1 < n && !raw[i + 1].isWhitespace()
                    val close = if (canOpen) findClosingSingleAsterisk(raw, i + 1) else -1
                    if (close != -1) {
                        val inner = raw.substring(i + 1, close)
                        out.add(LaPlaceInlineSpan.Italic(parseInlineInternal(inner, depth + 1)))
                        i = close + 1
                    } else {
                        appendTextSpan(out, "*")
                        i += 1
                    }
                    continue
                }
                else -> {
                    appendTextSpan(out, raw.substring(i, i + runLen))
                    i += runLen
                    continue
                }
            }
        }

        // 8. Underscore emphasis: ___, __, _ (guards ASCII identifiers like foo_bar_baz)
        if (ch == '_' && depth < MAX_INLINE_DEPTH) {
            var runLen = 0
            while (i + runLen < n && raw[i + runLen] == '_') runLen++
            val prevIsAsciiWord = i > 0 && isAsciiWordChar(raw[i - 1])

            if (!prevIsAsciiWord && runLen in 1..3) {
                val contentStart = i + runLen
                val canOpen = contentStart < n && !raw[contentStart].isWhitespace()
                val close = if (canOpen) findClosingUnderscore(raw, contentStart, runLen) else -1
                if (close != -1) {
                    val inner = raw.substring(contentStart, close)
                    val children = parseInlineInternal(inner, depth + 1)
                    when (runLen) {
                        3 -> out.add(LaPlaceInlineSpan.BoldItalic(children))
                        2 -> out.add(LaPlaceInlineSpan.Bold(children))
                        else -> out.add(LaPlaceInlineSpan.Italic(children))
                    }
                    i = close + runLen
                    continue
                }
            }
            appendTextSpan(out, raw.substring(i, i + runLen))
            i += runLen
            continue
        }

        // 9. Plain character
        appendTextSpan(out, ch.toString())
        i++
    }

    return out
}

private fun appendTextSpan(out: MutableList<LaPlaceInlineSpan>, text: String) {
    if (text.isEmpty()) return
    val last = out.lastOrNull()
    if (last is LaPlaceInlineSpan.Text) {
        out[out.lastIndex] = LaPlaceInlineSpan.Text(last.text + text)
    } else {
        out.add(LaPlaceInlineSpan.Text(text))
    }
}

private fun isEscapableMarkdownPunctuation(ch: Char): Boolean =
    ch in "\\`*_{}[]()#+-.!~|>"

private fun isAsciiWordChar(ch: Char): Boolean =
    (ch in 'a'..'z') || (ch in 'A'..'Z') || (ch in '0'..'9')

private fun findClosingBackticks(raw: String, start: Int, tickCount: Int): Int {
    val n = raw.length
    var j = start
    while (j < n) {
        if (raw[j] == '`') {
            var count = 0
            while (j + count < n && raw[j + count] == '`') count++
            if (count == tickCount) return j
            j += count
        } else {
            j++
        }
    }
    return -1
}

private fun skipCodeSpanIfPresent(raw: String, index: Int): Int {
    if (index >= raw.length || raw[index] != '`') return index
    var ticks = 0
    while (index + ticks < raw.length && raw[index + ticks] == '`') ticks++
    val close = findClosingBackticks(raw, index + ticks, ticks)
    return if (close != -1) close + ticks else index + ticks
}

private data class ParsedBracketedLink(
    val labelRaw: String,
    val url: String,
    val nextIndex: Int
)

private fun parseBracketedLink(raw: String, openBracket: Int): ParsedBracketedLink? {
    val n = raw.length
    if (openBracket >= n || raw[openBracket] != '[') return null

    // Find matching ']' supporting nested brackets and inline code spans
    var j = openBracket + 1
    var bracketDepth = 1
    while (j < n && bracketDepth > 0) {
        when (raw[j]) {
            '\\' -> j = (j + 2).coerceAtMost(n)
            '`' -> j = skipCodeSpanIfPresent(raw, j)
            '[' -> {
                bracketDepth++
                j++
            }
            ']' -> {
                bracketDepth--
                if (bracketDepth == 0) break
                j++
            }
            else -> j++
        }
    }
    if (bracketDepth != 0 || j >= n || raw[j] != ']') return null
    val closeBracket = j
    if (closeBracket + 1 >= n || raw[closeBracket + 1] != '(') return null

    // Find matching ')' supporting balanced parentheses in URLs (e.g. Wikipedia links)
    var k = closeBracket + 2
    var parenDepth = 1
    var inQuotes: Char? = null
    while (k < n && parenDepth > 0) {
        val c = raw[k]
        if (c == '\\') {
            k = (k + 2).coerceAtMost(n)
            continue
        }
        if (inQuotes != null) {
            if (c == inQuotes) inQuotes = null
            k++
            continue
        }
        when (c) {
            '"', '\'' -> {
                inQuotes = c
                k++
            }
            '(' -> {
                parenDepth++
                k++
            }
            ')' -> {
                parenDepth--
                if (parenDepth == 0) break
                k++
            }
            else -> k++
        }
    }
    if (parenDepth != 0 || k >= n || raw[k] != ')') return null

    val labelRaw = raw.substring(openBracket + 1, closeBracket)
    val destRaw = raw.substring(closeBracket + 2, k).trim()
    if (destRaw.isEmpty()) return null

    val url = extractLinkDestination(destRaw) ?: return null
    return ParsedBracketedLink(labelRaw = labelRaw, url = url, nextIndex = k + 1)
}

private fun extractLinkDestination(destRaw: String): String? {
    if (destRaw.startsWith('<')) {
        val endAngle = destRaw.indexOf('>')
        if (endAngle > 1) return destRaw.substring(1, endAngle).trim().takeIf { it.isNotEmpty() }
    }
    // Strip optional trailing "title" or 'title' separated by whitespace
    val wsIdx = destRaw.indexOfFirst { it.isWhitespace() }
    val rawUrl = if (wsIdx > 0) destRaw.substring(0, wsIdx) else destRaw
    return rawUrl.trim().takeIf { it.isNotEmpty() }
}

private fun extractBareUrl(raw: String, start: Int): String? {
    val n = raw.length
    var end = start
    while (end < n) {
        val c = raw[end]
        if (c.isWhitespace() || c in "<>\"'" || isCjkOrFullwidth(c)) break
        end++
    }
    var url = raw.substring(start, end)
    // Trim trailing sentence punctuation and unmatched closing brackets/parens
    while (url.isNotEmpty()) {
        val last = url.last()
        val shouldTrim = when (last) {
            '.', ',', ';', ':', '!', '?' -> true
            ')' -> url.count { it == ')' } > url.count { it == '(' }
            ']' -> url.count { it == ']' } > url.count { it == '[' }
            else -> false
        }
        if (shouldTrim) url = url.dropLast(1) else break
    }
    val minLen = if (url.startsWith("https://")) 9 else 8
    return url.takeIf { it.length >= minLen }
}

private fun findClosingTildePair(raw: String, start: Int): Int {
    val n = raw.length
    var j = start
    while (j + 1 < n) {
        when (raw[j]) {
            '\\' -> j += 2
            '`' -> j = skipCodeSpanIfPresent(raw, j)
            '~' -> {
                if (raw[j + 1] == '~' && j > start && !raw[j - 1].isWhitespace()) {
                    return j
                }
                j++
            }
            else -> j++
        }
    }
    return -1
}

private fun findClosingTripleAsterisk(raw: String, start: Int): Int {
    val n = raw.length
    var j = start
    while (j + 2 < n) {
        when (raw[j]) {
            '\\' -> j += 2
            '`' -> j = skipCodeSpanIfPresent(raw, j)
            '*' -> {
                var run = 0
                while (j + run < n && raw[j + run] == '*') run++
                if (run == 3 && j > start && !raw[j - 1].isWhitespace()) {
                    return j
                }
                j += run
            }
            else -> j++
        }
    }
    return -1
}

private fun findClosingDoubleAsterisk(raw: String, start: Int): Int {
    val n = raw.length
    var j = start
    var inSingleItalic = false
    while (j + 1 < n) {
        when (raw[j]) {
            '\\' -> j += 2
            '`' -> j = skipCodeSpanIfPresent(raw, j)
            '*' -> {
                var run = 0
                while (j + run < n && raw[j + run] == '*') run++
                when (run) {
                    1 -> {
                        if (!inSingleItalic && j + 1 < n && !raw[j + 1].isWhitespace()) {
                            inSingleItalic = true
                        } else if (inSingleItalic && j > start && !raw[j - 1].isWhitespace()) {
                            inSingleItalic = false
                        }
                        j++
                    }
                    2 -> {
                        if (j > start && !raw[j - 1].isWhitespace()) return j
                        j += 2
                    }
                    3 -> {
                        // In `**bold with *italic***`, the first `*` closes italic and the last `**` closes bold
                        if (inSingleItalic && j > start && !raw[j - 1].isWhitespace()) {
                            return j + 1
                        }
                        if (j > start && !raw[j - 1].isWhitespace()) {
                            return j
                        }
                        j += 3
                    }
                    else -> j += run
                }
            }
            else -> j++
        }
    }
    return -1
}

private fun findClosingSingleAsterisk(raw: String, start: Int): Int {
    val n = raw.length
    var j = start
    while (j < n) {
        when (raw[j]) {
            '\\' -> j += 2
            '`' -> j = skipCodeSpanIfPresent(raw, j)
            '*' -> {
                var run = 0
                while (j + run < n && raw[j + run] == '*') run++
                when (run) {
                    1 -> {
                        if (j > start && !raw[j - 1].isWhitespace()) return j
                        j++
                    }
                    2 -> {
                        // Skip nested **bold** span inside *italic*
                        val nestedClose = if (j + 2 < n && !raw[j + 2].isWhitespace()) {
                            findClosingDoubleAsterisk(raw, j + 2)
                        } else {
                            -1
                        }
                        j = if (nestedClose != -1) nestedClose + 2 else j + 2
                    }
                    3 -> {
                        if ((j == start || raw[j - 1].isWhitespace()) && j + 3 < n && !raw[j + 3].isWhitespace()) {
                            val nestedTriple = findClosingTripleAsterisk(raw, j + 3)
                            j = if (nestedTriple != -1) nestedTriple + 3 else j + 3
                        } else if (j > start && !raw[j - 1].isWhitespace()) {
                            // e.g. `*italic with **bold***`: first two close bold, third closes italic
                            return j + 2
                        } else {
                            j += 3
                        }
                    }
                    else -> j += run
                }
            }
            else -> j++
        }
    }
    return -1
}

private fun findClosingUnderscore(raw: String, start: Int, delimLen: Int): Int {
    val n = raw.length
    var j = start
    while (j + delimLen <= n) {
        when (raw[j]) {
            '\\' -> j += 2
            '`' -> j = skipCodeSpanIfPresent(raw, j)
            '_' -> {
                var run = 0
                while (j + run < n && raw[j + run] == '_') run++
                val afterEnd = j + run
                val nextIsAsciiWord = afterEnd < n && isAsciiWordChar(raw[afterEnd])
                if (run == delimLen && j > start && !raw[j - 1].isWhitespace() && !nextIsAsciiWord) {
                    return j
                }
                if (delimLen == 1 && run == 2 && j + 2 < n && !raw[j + 2].isWhitespace()) {
                    val nestedClose = findClosingUnderscore(raw, j + 2, 2)
                    j = if (nestedClose != -1) nestedClose + 2 else j + 2
                } else {
                    j += run
                }
            }
            else -> j++
        }
    }
    return -1
}

// ============================================================================
// Pure-Kotlin Table Column Layout Calculation (unit-testable)
// ============================================================================

internal data class LaPlaceTableColumnLayout(
    val columnWidthsDp: List<Float>,
    val totalWidthDp: Float,
    val needsHorizontalScroll: Boolean
)

/**
 * Computes deterministic, vertically aligned column widths for a GFM table:
 * - Narrow tables (1-3 columns) expand smoothly to fill [availableWidthDp] with proportional
 *   column weights so columns like `09:00-10:00` never clip and wide text columns wrap cleanly.
 * - Wide tables (4+ columns, or when columns exceed [availableWidthDp]) scroll horizontally
 *   with crisp per-column widths aligned identically across header and body rows.
 */
internal fun computeLaPlaceTableColumnLayout(
    headerSpans: List<List<LaPlaceInlineSpan>>,
    rowSpans: List<List<List<LaPlaceInlineSpan>>>,
    availableWidthDp: Float
): LaPlaceTableColumnLayout {
    val colCount = headerSpans.size
    if (colCount == 0) {
        return LaPlaceTableColumnLayout(emptyList(), 0f, needsHorizontalScroll = false)
    }

    val safeAvail = availableWidthDp.coerceAtLeast(160f)
    if (colCount == 1) {
        return LaPlaceTableColumnLayout(
            columnWidthsDp = listOf(safeAvail),
            totalWidthDp = safeAvail,
            needsHorizontalScroll = false
        )
    }

    val minWidthPerCol = if (colCount <= 3) 72f else 92f
    val maxPreferredPerCol = 240f

    val preferred = FloatArray(colCount) { col ->
        var maxUnits = estimateVisualUnits(headerSpans[col].toPlainText())
        for (row in rowSpans) {
            val cell = row.getOrNull(col) ?: continue
            val units = estimateVisualUnits(cell.toPlainText())
            if (units > maxUnits) maxUnits = units
        }
        (maxUnits * 8.0f + 26f).coerceIn(minWidthPerCol, maxPreferredPerCol)
    }

    val preferredSum = preferred.sum()

    // Case 1: Fits completely inside available width -> expand proportionally to fill card width
    if (preferredSum <= safeAvail) {
        val surplus = safeAvail - preferredSum
        val weightsSum = preferred.sum().coerceAtLeast(1f)
        val widths = preferred.map { w -> w + surplus * (w / weightsSum) }
        return LaPlaceTableColumnLayout(
            columnWidthsDp = widths,
            totalWidthDp = safeAvail,
            needsHorizontalScroll = false
        )
    }

    // Case 2: Narrow table (2-3 columns) that fits comfortably without horizontal scrolling
    val minTotal = colCount * minWidthPerCol
    if (colCount <= 3 && minTotal <= safeAvail) {
        val reducible = preferred.map { (it - minWidthPerCol).coerceAtLeast(0f) }
        val reducibleSum = reducible.sum()
        val overflow = preferredSum - safeAvail
        val widths = if (reducibleSum > 0.01f) {
            preferred.indices.map { idx ->
                (preferred[idx] - overflow * (reducible[idx] / reducibleSum)).coerceAtLeast(minWidthPerCol)
            }
        } else {
            List(colCount) { safeAvail / colCount }
        }
        return LaPlaceTableColumnLayout(
            columnWidthsDp = widths,
            totalWidthDp = safeAvail,
            needsHorizontalScroll = false
        )
    }

    // Case 3: Wide table (4+ columns or constrained container) -> horizontal scroll with fixed aligned columns
    val widths = preferred.toList()
    return LaPlaceTableColumnLayout(
        columnWidthsDp = widths,
        totalWidthDp = preferredSum,
        needsHorizontalScroll = true
    )
}

private fun estimateVisualUnits(text: String): Float {
    var units = 0f
    for (ch in text) {
        units += when {
            isCjkOrFullwidth(ch) -> 1.85f
            ch in '0'..'9' -> 1.05f
            ch in "WM@" -> 1.2f
            ch in " .,:;-/il|!'" -> 0.72f
            else -> 1.0f
        }
    }
    return units
}

// ============================================================================
// Compose Inline & Block Renderers (LDS 3.0 Light / Dark / OLED / E-Ink)
// ============================================================================

/**
 * Converts parsed [LaPlaceInlineSpan] nodes into a styled Compose [AnnotatedString]
 * with native [LinkAnnotation.Url] links, inline code highlights, bold, italic, and strikethrough.
 */
fun renderLaPlaceInlineMarkdown(
    spans: List<LaPlaceInlineSpan>,
    accentColor: Color,
    codeBackgroundColor: Color,
    codeTextColor: Color = accentColor,
    strikethroughColor: Color = Color.Unspecified,
    codeFontSize: TextUnit = TextUnit.Unspecified,
    onOpenLink: ((String) -> Unit)? = null
): AnnotatedString = buildAnnotatedString {
    appendInlineSpans(
        spans = spans,
        accentColor = accentColor,
        codeBackgroundColor = codeBackgroundColor,
        codeTextColor = codeTextColor,
        strikethroughColor = strikethroughColor,
        codeFontSize = codeFontSize,
        onOpenLink = onOpenLink
    )
}

/**
 * Convenience overload that parses [raw] inline Markdown and renders it to an [AnnotatedString].
 */
fun renderLaPlaceInlineMarkdown(
    raw: String,
    accentColor: Color,
    codeBackgroundColor: Color,
    codeTextColor: Color = accentColor,
    strikethroughColor: Color = Color.Unspecified,
    codeFontSize: TextUnit = TextUnit.Unspecified,
    onOpenLink: ((String) -> Unit)? = null
): AnnotatedString = renderLaPlaceInlineMarkdown(
    spans = parseLaPlaceInlineMarkdown(raw),
    accentColor = accentColor,
    codeBackgroundColor = codeBackgroundColor,
    codeTextColor = codeTextColor,
    strikethroughColor = strikethroughColor,
    codeFontSize = codeFontSize,
    onOpenLink = onOpenLink
)

private fun AnnotatedString.Builder.appendInlineSpans(
    spans: List<LaPlaceInlineSpan>,
    accentColor: Color,
    codeBackgroundColor: Color,
    codeTextColor: Color,
    strikethroughColor: Color,
    codeFontSize: TextUnit,
    onOpenLink: ((String) -> Unit)?
) {
    for (span in spans) {
        when (span) {
            is LaPlaceInlineSpan.Text -> append(span.text)
            is LaPlaceInlineSpan.Bold -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendInlineSpans(
                        span.children,
                        accentColor,
                        codeBackgroundColor,
                        codeTextColor,
                        strikethroughColor,
                        codeFontSize,
                        onOpenLink
                    )
                }
            }
            is LaPlaceInlineSpan.Italic -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendInlineSpans(
                        span.children,
                        accentColor,
                        codeBackgroundColor,
                        codeTextColor,
                        strikethroughColor,
                        codeFontSize,
                        onOpenLink
                    )
                }
            }
            is LaPlaceInlineSpan.BoldItalic -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    appendInlineSpans(
                        span.children,
                        accentColor,
                        codeBackgroundColor,
                        codeTextColor,
                        strikethroughColor,
                        codeFontSize,
                        onOpenLink
                    )
                }
            }
            is LaPlaceInlineSpan.Strikethrough -> {
                val style = if (strikethroughColor != Color.Unspecified) {
                    SpanStyle(
                        color = strikethroughColor,
                        textDecoration = TextDecoration.LineThrough
                    )
                } else {
                    SpanStyle(textDecoration = TextDecoration.LineThrough)
                }
                withStyle(style) {
                    appendInlineSpans(
                        span.children,
                        accentColor,
                        codeBackgroundColor,
                        codeTextColor,
                        strikethroughColor,
                        codeFontSize,
                        onOpenLink
                    )
                }
            }
            is LaPlaceInlineSpan.Code -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = codeFontSize,
                        color = codeTextColor,
                        background = codeBackgroundColor
                    )
                ) {
                    append(span.code)
                }
            }
            is LaPlaceInlineSpan.Link -> {
                val linkAnnotation = LinkAnnotation.Url(
                    url = span.url,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = accentColor,
                            textDecoration = TextDecoration.Underline
                        )
                    ),
                    linkInteractionListener = if (onOpenLink != null) {
                        LinkInteractionListener { _ -> onOpenLink(span.url) }
                    } else {
                        null
                    }
                )
                val token = pushLink(linkAnnotation)
                try {
                    appendInlineSpans(
                        span.label,
                        accentColor,
                        codeBackgroundColor,
                        codeTextColor,
                        strikethroughColor,
                        codeFontSize,
                        onOpenLink
                    )
                } finally {
                    pop(token)
                }
            }
        }
    }
}

/**
 * Shared LDS 3.0 Markdown renderer for AI chat responses, daily briefings, and rich prose.
 *
 * Supports headings (`#`..`######`), CJK-safe inline styles (`**bold**`, `__bold__`, `*italic*`,
 * `_italic_`, `***bold italic***`, `~~strikethrough~~`, `` `code` ``, `[label](url)`),
 * unordered/ordered/checklist/nested lists, blockquotes, fenced code blocks with one-tap copy,
 * GFM tables with inline formatting and adaptive narrow/wide layout, and horizontal rules.
 *
 * Fully honors [LocalLaPlaceTokens] across Light Porcelain, Dark, OLED True Dark, and E-Ink modes.
 */
@Composable
fun LaPlaceMarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = LocalLaPlaceTokens.current.textPrimary,
    selectable: Boolean = true,
    fontSize: TextUnit = TextUnit.Unspecified,
    onCopyCode: ((String) -> Unit)? = null,
    onOpenLink: ((String) -> Unit)? = null
) {
    val blocks = remember(markdown) { parseLaPlaceMarkdown(markdown) }
    if (blocks.isEmpty()) return

    val uriHandler = LocalUriHandler.current
    val safeOpenLink: (String) -> Unit = remember(onOpenLink, uriHandler) {
        { url ->
            if (onOpenLink != null) {
                onOpenLink(url)
            } else {
                val lower = url.trim().lowercase(Locale.US)
                if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:")) {
                    runCatching { uriHandler.openUri(url) }
                }
            }
        }
    }

    val resolvedBaseFontSize = if (fontSize.isSpecified) fontSize else 15.sp

    if (selectable) {
        SelectionContainer(modifier = modifier) {
            MarkdownBlockColumn(
                blocks = blocks,
                textColor = textColor,
                baseFontSize = resolvedBaseFontSize,
                onCopyCode = onCopyCode,
                onOpenLink = safeOpenLink
            )
        }
    } else {
        MarkdownBlockColumn(
            blocks = blocks,
            textColor = textColor,
            baseFontSize = resolvedBaseFontSize,
            onCopyCode = onCopyCode,
            onOpenLink = safeOpenLink,
            modifier = modifier
        )
    }
}

@Composable
private fun MarkdownBlockColumn(
    blocks: List<LaPlaceMarkdownBlock>,
    textColor: Color,
    baseFontSize: TextUnit,
    onCopyCode: ((String) -> Unit)?,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLaPlaceTokens.current
    val bodyLineHeight = (baseFontSize.value * 1.58f).sp
    val inlineCodeSize = (baseFontSize.value * 0.90f).coerceAtLeast(11.5f).sp
    val accentColor = if (tokens.isEInk) tokens.textPrimary else tokens.accent
    val codeBgColor = tokens.accentSoftFill
    val codeTextColor = if (tokens.isEInk) tokens.textPrimary else tokens.accent
    val strikeColor = tokens.textSecondary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is LaPlaceMarkdownBlock.Heading -> {
                    val headingSp = when (block.level) {
                        1 -> (baseFontSize.value + 6f).sp
                        2 -> (baseFontSize.value + 4f).sp
                        3 -> (baseFontSize.value + 2f).sp
                        4 -> (baseFontSize.value + 0.5f).sp
                        5 -> baseFontSize
                        else -> (baseFontSize.value - 1f).coerceAtLeast(12f).sp
                    }
                    val headingWeight = when (block.level) {
                        1 -> FontWeight.Bold
                        2, 3, 4, 5 -> FontWeight.SemiBold
                        else -> FontWeight.Medium
                    }
                    val headingLineHeight = (headingSp.value * 1.36f).sp
                    val headingColor = if (block.level == 6 && textColor == tokens.textPrimary) {
                        tokens.textSecondary
                    } else {
                        textColor
                    }
                    val topGap = if (index == 0) {
                        0.dp
                    } else {
                        when (block.level) {
                            1 -> 8.dp
                            2 -> 6.dp
                            3 -> 4.dp
                            else -> 2.dp
                        }
                    }
                    val headingCodeSize = (headingSp.value * 0.88f).coerceAtLeast(12f).sp
                    val annotated = remember(block.spans, accentColor, codeBgColor, codeTextColor, strikeColor, headingCodeSize, onOpenLink) {
                        renderLaPlaceInlineMarkdown(
                            spans = block.spans,
                            accentColor = accentColor,
                            codeBackgroundColor = codeBgColor,
                            codeTextColor = codeTextColor,
                            strikethroughColor = strikeColor,
                            codeFontSize = headingCodeSize,
                            onOpenLink = onOpenLink
                        )
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = headingSp,
                            fontWeight = headingWeight,
                            lineHeight = headingLineHeight
                        ),
                        color = headingColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = topGap)
                    )
                }

                is LaPlaceMarkdownBlock.Paragraph -> {
                    val annotated = remember(block.spans, accentColor, codeBgColor, codeTextColor, strikeColor, inlineCodeSize, onOpenLink) {
                        renderLaPlaceInlineMarkdown(
                            spans = block.spans,
                            accentColor = accentColor,
                            codeBackgroundColor = codeBgColor,
                            codeTextColor = codeTextColor,
                            strikethroughColor = strikeColor,
                            codeFontSize = inlineCodeSize,
                            onOpenLink = onOpenLink
                        )
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = baseFontSize,
                            lineHeight = bodyLineHeight
                        ),
                        color = textColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is LaPlaceMarkdownBlock.ListBlock -> {
                    MarkdownListBlockView(
                        items = block.items,
                        textColor = textColor,
                        baseFontSize = baseFontSize,
                        bodyLineHeight = bodyLineHeight,
                        inlineCodeSize = inlineCodeSize,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor,
                        codeTextColor = codeTextColor,
                        strikeColor = strikeColor,
                        onOpenLink = onOpenLink
                    )
                }

                is LaPlaceMarkdownBlock.Blockquote -> {
                    val barColor = if (tokens.isEInk) {
                        tokens.textPrimary
                    } else {
                        tokens.accent.copy(alpha = 0.72f)
                    }
                    val quoteBg = if (tokens.isEInk) {
                        tokens.surfaceCanvas
                    } else {
                        tokens.surfaceInset.copy(alpha = if (tokens.isDark) 0.55f else 0.65f)
                    }
                    val quoteShape = RoundedCornerShape(
                        topStart = 4.dp,
                        bottomStart = 4.dp,
                        topEnd = LaPlaceRadius.Chip,
                        bottomEnd = LaPlaceRadius.Chip
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(quoteShape)
                            .background(quoteBg)
                            .drawBehind {
                                val barWidthPx = 3.dp.toPx()
                                val radiusPx = 1.5.dp.toPx()
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(width = barWidthPx, height = size.height),
                                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                                )
                            }
                            .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        MarkdownBlockColumn(
                            blocks = block.blocks,
                            textColor = if (textColor == tokens.textPrimary) tokens.textSecondary else textColor,
                            baseFontSize = baseFontSize,
                            onCopyCode = onCopyCode,
                            onOpenLink = onOpenLink
                        )
                    }
                }

                is LaPlaceMarkdownBlock.CodeBlock -> {
                    MarkdownCodeBlockView(
                        language = block.language,
                        code = block.code,
                        onCopyCode = onCopyCode
                    )
                }

                is LaPlaceMarkdownBlock.Table -> {
                    MarkdownTableView(
                        table = block,
                        textColor = textColor,
                        baseFontSize = baseFontSize,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor,
                        codeTextColor = codeTextColor,
                        strikeColor = strikeColor,
                        onOpenLink = onOpenLink
                    )
                }

                LaPlaceMarkdownBlock.HorizontalRule -> {
                    LaPlaceDivider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        color = tokens.hairline
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownListBlockView(
    items: List<LaPlaceMarkdownListItem>,
    textColor: Color,
    baseFontSize: TextUnit,
    bodyLineHeight: TextUnit,
    inlineCodeSize: TextUnit,
    accentColor: Color,
    codeBgColor: Color,
    codeTextColor: Color,
    strikeColor: Color,
    onOpenLink: (String) -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items.forEach { item ->
            val indentDp = (item.indentLevel.coerceIn(0, 4) * 16).dp
            val isCompletedCheck = item.checked == true
            val itemTextColor = if (isCompletedCheck && textColor == tokens.textPrimary) {
                tokens.textSecondary
            } else {
                textColor
            }
            val annotated = remember(item.spans, accentColor, codeBgColor, codeTextColor, strikeColor, inlineCodeSize, onOpenLink) {
                renderLaPlaceInlineMarkdown(
                    spans = item.spans,
                    accentColor = accentColor,
                    codeBackgroundColor = codeBgColor,
                    codeTextColor = codeTextColor,
                    strikethroughColor = strikeColor,
                    codeFontSize = inlineCodeSize,
                    onOpenLink = onOpenLink
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = indentDp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                when {
                    item.checked != null -> {
                        Icon(
                            imageVector = if (item.checked) {
                                Icons.Rounded.CheckBox
                            } else {
                                Icons.Rounded.CheckBoxOutlineBlank
                            },
                            contentDescription = if (item.checked) "已完成" else "未完成",
                            tint = if (item.checked) accentColor else tokens.textTertiary,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(18.dp)
                        )
                    }
                    item.ordered -> {
                        Text(
                            text = item.marker,
                            style = MaterialTheme.typography.bodyLarge.tabular().copy(
                                fontSize = baseFontSize,
                                lineHeight = bodyLineHeight,
                                fontWeight = FontWeight.Medium
                            ),
                            color = accentColor,
                            modifier = Modifier.widthIn(min = 18.dp)
                        )
                    }
                    else -> {
                        val bulletGlyph = when (item.indentLevel) {
                            0 -> "•"
                            1 -> "◦"
                            else -> "▪"
                        }
                        Text(
                            text = bulletGlyph,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = baseFontSize,
                                lineHeight = bodyLineHeight,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accentColor,
                            modifier = Modifier.widthIn(min = 12.dp)
                        )
                    }
                }

                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = baseFontSize,
                        lineHeight = bodyLineHeight,
                        textDecoration = if (isCompletedCheck) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = itemTextColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MarkdownCodeBlockView(
    language: String?,
    code: String,
    onCopyCode: ((String) -> Unit)?
) {
    val tokens = LocalLaPlaceTokens.current
    val clipboardManager = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    val shape = RoundedCornerShape(LaPlaceRadius.Control)
    val bgColor = if (tokens.isEInk) tokens.surfaceCanvas else tokens.surfaceInset
    val borderStroke = BorderStroke(
        width = if (tokens.isEInk) 1.25.dp else 0.8.dp,
        color = tokens.hairline
    )
    val label = language?.takeIf { it.isNotBlank() }?.lowercase(Locale.US) ?: "code"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(borderStroke, shape)
    ) {
        DisableSelection {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = tokens.textSecondary
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(LaPlaceRadius.Chip))
                        .clickable {
                            if (onCopyCode != null) {
                                onCopyCode(code)
                            } else {
                                clipboardManager.setText(AnnotatedString(code))
                            }
                            copied = true
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (copied) "已复制" else "复制代码",
                        tint = if (copied) tokens.resolveTint(tokens.success) else tokens.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (copied) "已复制" else "复制",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (copied) tokens.resolveTint(tokens.success) else tokens.textSecondary
                    )
                }
            }
        }

        LaPlaceDivider(color = tokens.hairline.copy(alpha = if (tokens.isEInk) 1f else 0.65f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp
                ),
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
private fun MarkdownTableView(
    table: LaPlaceMarkdownBlock.Table,
    textColor: Color,
    baseFontSize: TextUnit,
    accentColor: Color,
    codeBgColor: Color,
    codeTextColor: Color,
    strikeColor: Color,
    onOpenLink: (String) -> Unit
) {
    if (table.headers.isEmpty()) return
    val tokens = LocalLaPlaceTokens.current
    val shape = RoundedCornerShape(LaPlaceRadius.Control)
    val tableBg = if (tokens.isEInk) tokens.surfaceCanvas else tokens.surfaceCard
    val headerBg = if (tokens.isEInk) {
        tokens.surfaceInset
    } else {
        tokens.surfaceInset.copy(alpha = if (tokens.isDark) 0.90f else 0.85f)
    }
    val zebraBg = if (tokens.isEInk) {
        Color.Transparent
    } else {
        tokens.surfaceInset.copy(alpha = if (tokens.isDark) 0.28f else 0.34f)
    }
    val borderStroke = BorderStroke(
        width = if (tokens.isEInk) 1.25.dp else 0.8.dp,
        color = tokens.hairline
    )
    val headerTextStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = (baseFontSize.value - 1.5f).coerceAtLeast(12f).sp,
        lineHeight = ((baseFontSize.value - 1.5f).coerceAtLeast(12f) * 1.40f).sp,
        fontWeight = FontWeight.SemiBold
    )
    val cellTextStyle = MaterialTheme.typography.bodySmall.tabular().copy(
        fontSize = (baseFontSize.value - 1.5f).coerceAtLeast(12f).sp,
        lineHeight = ((baseFontSize.value - 1.5f).coerceAtLeast(12f) * 1.48f).sp
    )
    val tableCodeSize = (baseFontSize.value - 2.5f).coerceAtLeast(11f).sp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tableBg)
            .border(borderStroke, shape)
    ) {
        val availableWidthDp = if (constraints.hasBoundedWidth && maxWidth > 0.dp) {
            maxWidth.value
        } else {
            340f
        }
        val layout = remember(table.headerSpans, table.rowSpans, availableWidthDp) {
            computeLaPlaceTableColumnLayout(
                headerSpans = table.headerSpans,
                rowSpans = table.rowSpans,
                availableWidthDp = availableWidthDp
            )
        }
        val rowWidthModifier = if (layout.needsHorizontalScroll) {
            Modifier.width(layout.totalWidthDp.dp)
        } else {
            Modifier.fillMaxWidth()
        }

        Column(
            modifier = if (layout.needsHorizontalScroll) {
                Modifier.horizontalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }
        ) {
            // Header row
            Row(
                modifier = rowWidthModifier.background(headerBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                table.headerSpans.forEachIndexed { colIdx, spans ->
                    val colWidth = layout.columnWidthsDp.getOrElse(colIdx) { 100f }
                    val cellWidthMod = if (layout.needsHorizontalScroll) {
                        Modifier.width(colWidth.dp)
                    } else {
                        Modifier.weight(colWidth)
                    }
                    val align = table.alignments.getOrElse(colIdx) { LaPlaceMarkdownAlignment.START }
                    MarkdownTableCell(
                        spans = spans,
                        style = headerTextStyle,
                        color = tokens.textPrimary,
                        alignment = align,
                        accentColor = accentColor,
                        codeBgColor = codeBgColor,
                        codeTextColor = codeTextColor,
                        strikeColor = strikeColor,
                        codeFontSize = tableCodeSize,
                        onOpenLink = onOpenLink,
                        modifier = cellWidthMod.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            if (table.rowSpans.isNotEmpty()) {
                LaPlaceDivider(
                    modifier = rowWidthModifier,
                    color = tokens.hairline
                )
            }

            // Body rows
            table.rowSpans.forEachIndexed { rowIdx, row ->
                val rowBg = if (rowIdx % 2 == 1) zebraBg else Color.Transparent
                Row(
                    modifier = rowWidthModifier.background(rowBg),
                    verticalAlignment = Alignment.Top
                ) {
                    layout.columnWidthsDp.indices.forEach { colIdx ->
                        val colWidth = layout.columnWidthsDp[colIdx]
                        val cellWidthMod = if (layout.needsHorizontalScroll) {
                            Modifier.width(colWidth.dp)
                        } else {
                            Modifier.weight(colWidth)
                        }
                        val spans = row.getOrNull(colIdx).orEmpty()
                        val align = table.alignments.getOrElse(colIdx) { LaPlaceMarkdownAlignment.START }
                        MarkdownTableCell(
                            spans = spans,
                            style = cellTextStyle,
                            color = textColor,
                            alignment = align,
                            accentColor = accentColor,
                            codeBgColor = codeBgColor,
                            codeTextColor = codeTextColor,
                            strikeColor = strikeColor,
                            codeFontSize = tableCodeSize,
                            onOpenLink = onOpenLink,
                            modifier = cellWidthMod.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                if (rowIdx < table.rowSpans.lastIndex) {
                    LaPlaceDivider(
                        modifier = rowWidthModifier,
                        color = tokens.hairline.copy(alpha = if (tokens.isEInk) 0.85f else 0.50f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownTableCell(
    spans: List<LaPlaceInlineSpan>,
    style: TextStyle,
    color: Color,
    alignment: LaPlaceMarkdownAlignment,
    accentColor: Color,
    codeBgColor: Color,
    codeTextColor: Color,
    strikeColor: Color,
    codeFontSize: TextUnit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val boxAlign = when (alignment) {
        LaPlaceMarkdownAlignment.START -> Alignment.CenterStart
        LaPlaceMarkdownAlignment.CENTER -> Alignment.Center
        LaPlaceMarkdownAlignment.END -> Alignment.CenterEnd
    }
    val textAlign = when (alignment) {
        LaPlaceMarkdownAlignment.START -> TextAlign.Start
        LaPlaceMarkdownAlignment.CENTER -> TextAlign.Center
        LaPlaceMarkdownAlignment.END -> TextAlign.End
    }
    val annotated = remember(spans, accentColor, codeBgColor, codeTextColor, strikeColor, codeFontSize, onOpenLink) {
        renderLaPlaceInlineMarkdown(
            spans = spans,
            accentColor = accentColor,
            codeBackgroundColor = codeBgColor,
            codeTextColor = codeTextColor,
            strikethroughColor = strikeColor,
            codeFontSize = codeFontSize,
            onOpenLink = onOpenLink
        )
    }
    Box(
        modifier = modifier,
        contentAlignment = boxAlign
    ) {
        Text(
            text = annotated,
            style = style.copy(textAlign = textAlign),
            color = color,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
