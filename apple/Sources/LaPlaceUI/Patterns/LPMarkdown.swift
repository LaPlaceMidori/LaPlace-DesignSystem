import AppKit
import SwiftUI

// MARK: - Markdown AST (Pure Swift, Sendable, Zero Dependencies)

/// Horizontal column alignment for a GFM table.
public enum LPMarkdownTableAlignment: Sendable, Equatable, Hashable {
    case leading
    case center
    case trailing
}

/// One item in a Markdown list (unordered, ordered, or GFM checklist), with optional nested child items.
public struct LPMarkdownListItem: Sendable, Equatable, Hashable {
    public enum Kind: Sendable, Equatable, Hashable {
        case unordered
        case ordered(Int)
        case checklist(checked: Bool)
    }

    public let kind: Kind
    public let text: String
    public let children: [LPMarkdownListItem]

    public init(kind: Kind, text: String, children: [LPMarkdownListItem] = []) {
        self.kind = kind
        self.text = text
        self.children = children
    }
}

/// Structured block-level Markdown node produced by `LPMarkdownParser.parse(_:)`.
public enum LPMarkdownBlock: Sendable, Equatable, Hashable {
    case heading(level: Int, text: String)
    case paragraph(text: String)
    case list(items: [LPMarkdownListItem])
    case blockquote(blocks: [LPMarkdownBlock])
    case codeBlock(language: String?, code: String)
    case table(headers: [String], alignments: [LPMarkdownTableAlignment], rows: [[String]])
    case thematicBreak
}

/// Structured inline Markdown node produced by `LPMarkdownInline.parse(_:)`.
public enum LPMarkdownInlineNode: Sendable, Equatable, Hashable {
    case text(String)
    case strong([LPMarkdownInlineNode])
    case emphasis([LPMarkdownInlineNode])
    case strikethrough([LPMarkdownInlineNode])
    case code(String)
    case link(label: [LPMarkdownInlineNode], destination: String)
}

// MARK: - Block Parser

/// Deterministic, CJK-safe GFM block parser for AI responses and rich prose.
public enum LPMarkdownParser {
    private static let maxBlockDepth = 8

    /// Parses Markdown source text into an ordered list of `LPMarkdownBlock` values.
    public static func parse(_ markdown: String) -> [LPMarkdownBlock] {
        let normalized = markdown
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n")
        let lines = normalized.split(separator: "\n", omittingEmptySubsequences: false).map(String.init)
        return parseLines(lines, depth: 0)
    }

    private static func parseLines(_ lines: [String], depth: Int) -> [LPMarkdownBlock] {
        var blocks: [LPMarkdownBlock] = []
        var i = 0
        let count = lines.count

        while i < count {
            let line = lines[i]
            let trimmed = trimHorizontalWhitespace(line)

            // 1. Blank line
            if trimmed.isEmpty {
                i += 1
                continue
            }

            // 2. Fenced code block (``` or ~~~, up to 3 leading spaces)
            if let fence = matchCodeFenceOpen(line) {
                i += 1
                var codeLines: [String] = []
                while i < count {
                    if isCodeFenceClose(lines[i], fenceChar: fence.char, minCount: fence.count) {
                        i += 1
                        break
                    }
                    codeLines.append(stripLeadingSpaces(lines[i], upTo: fence.indent))
                    i += 1
                }
                let language = fence.info.isEmpty ? nil : fence.info
                blocks.append(.codeBlock(language: language, code: codeLines.joined(separator: "\n")))
                continue
            }

            // 3. ATX Heading (# .. ######)
            if let heading = matchHeading(line) {
                blocks.append(.heading(level: heading.level, text: heading.text))
                i += 1
                continue
            }

            // 4. Thematic break / Horizontal rule (---, ***, ___)
            if isThematicBreak(line) {
                blocks.append(.thematicBreak)
                i += 1
                continue
            }

            // 5. GFM Table (header row + delimiter row)
            if i + 1 < count, let tableHeader = matchTableHeaderAndDelimiter(headerLine: line, delimiterLine: lines[i + 1]) {
                i += 2
                var headers = tableHeader.headers
                var alignments = tableHeader.alignments
                var rows: [[String]] = []

                while i < count {
                    let rowLine = lines[i]
                    let rowTrimmed = trimHorizontalWhitespace(rowLine)
                    if rowTrimmed.isEmpty { break }
                    if matchCodeFenceOpen(rowLine) != nil
                        || matchHeading(rowLine) != nil
                        || isThematicBreak(rowLine)
                        || matchBlockquoteLine(rowLine) != nil
                    {
                        break
                    }
                    guard containsUnescapedPipe(rowTrimmed) else { break }
                    let rawCells = splitTableRow(rowTrimmed)
                    if rawCells.isEmpty { break }

                    if rawCells.count > headers.count {
                        let extra = rawCells.count - headers.count
                        headers.append(contentsOf: repeatElement("", count: extra))
                        alignments.append(contentsOf: repeatElement(.leading, count: extra))
                        for idx in rows.indices {
                            rows[idx].append(contentsOf: repeatElement("", count: extra))
                        }
                    }

                    var normalizedRow = rawCells
                    if normalizedRow.count < headers.count {
                        normalizedRow.append(contentsOf: repeatElement("", count: headers.count - normalizedRow.count))
                    }
                    rows.append(normalizedRow)
                    i += 1
                }

                blocks.append(.table(headers: headers, alignments: alignments, rows: rows))
                continue
            }

            // 6. Blockquote (> ...)
            if matchBlockquoteLine(line) != nil {
                var quoteLines: [String] = []
                while i < count {
                    if let stripped = matchBlockquoteLine(lines[i]) {
                        quoteLines.append(stripped)
                        i += 1
                    } else {
                        break
                    }
                }
                if depth < maxBlockDepth {
                    let innerBlocks = parseLines(quoteLines, depth: depth + 1)
                    if !innerBlocks.isEmpty {
                        blocks.append(.blockquote(blocks: innerBlocks))
                    }
                } else {
                    let fallback = mergeSoftWrap(quoteLines)
                    if !fallback.isEmpty {
                        blocks.append(.paragraph(text: fallback))
                    }
                }
                continue
            }

            // 7. Lists (unordered, ordered, checklist, nested)
            if matchListItem(line) != nil {
                let (items, nextIndex) = parseList(lines, start: i)
                if !items.isEmpty {
                    blocks.append(.list(items: items))
                }
                i = nextIndex
                continue
            }

            // 8. Paragraph with soft-wrap merging
            var paraLines: [String] = [line]
            i += 1
            while i < count {
                let next = lines[i]
                let nextTrimmed = trimHorizontalWhitespace(next)
                if nextTrimmed.isEmpty { break }
                if matchCodeFenceOpen(next) != nil
                    || matchHeading(next) != nil
                    || isThematicBreak(next)
                    || matchBlockquoteLine(next) != nil
                    || canListItemInterruptParagraph(next)
                {
                    break
                }
                if i + 1 < count, matchTableHeaderAndDelimiter(headerLine: next, delimiterLine: lines[i + 1]) != nil {
                    break
                }
                paraLines.append(next)
                i += 1
            }
            let merged = mergeSoftWrap(paraLines)
            if !merged.isEmpty {
                blocks.append(.paragraph(text: merged))
            }
        }

        return blocks
    }

    // MARK: - Code Fence Helpers

    private struct FenceOpen {
        let char: Character
        let count: Int
        let indent: Int
        let info: String
    }

    private static func matchCodeFenceOpen(_ line: String) -> FenceOpen? {
        let (indent, rest) = leadingSpaceCountAndRest(line)
        guard indent <= 3, let first = rest.first, first == "`" || first == "~" else { return nil }
        let fencePrefix = rest.prefix { $0 == first }
        guard fencePrefix.count >= 3 else { return nil }
        let afterFence = rest.dropFirst(fencePrefix.count)
        if first == "`", afterFence.contains("`") {
            return nil
        }
        let infoTrimmed = trimHorizontalWhitespace(String(afterFence))
        let lang = infoTrimmed.split(whereSeparator: { $0 == " " || $0 == "\t" }).first.map(String.init) ?? ""
        return FenceOpen(char: first, count: fencePrefix.count, indent: indent, info: lang)
    }

    private static func isCodeFenceClose(_ line: String, fenceChar: Character, minCount: Int) -> Bool {
        let (indent, rest) = leadingSpaceCountAndRest(line)
        guard indent <= 3 else { return false }
        let fencePrefix = rest.prefix { $0 == fenceChar }
        guard fencePrefix.count >= minCount else { return false }
        let trailing = rest.dropFirst(fencePrefix.count)
        return trailing.allSatisfy { $0 == " " || $0 == "\t" }
    }

    private static func stripLeadingSpaces(_ line: String, upTo maxSpaces: Int) -> String {
        guard maxSpaces > 0 else { return line }
        var idx = line.startIndex
        var stripped = 0
        while idx < line.endIndex && stripped < maxSpaces && line[idx] == " " {
            idx = line.index(after: idx)
            stripped += 1
        }
        return String(line[idx...])
    }

    // MARK: - Heading Helpers

    private static func matchHeading(_ line: String) -> (level: Int, text: String)? {
        let (indent, rest) = leadingSpaceCountAndRest(line)
        guard indent <= 3, rest.first == "#" else { return nil }
        let hashes = rest.prefix { $0 == "#" }
        guard (1...6).contains(hashes.count) else { return nil }
        let after = rest.dropFirst(hashes.count)
        if let next = after.first, next != " " && next != "\t" {
            return nil
        }
        var content = trimHorizontalWhitespace(String(after))
        // Strip optional closing ATX hashes preceded by horizontal whitespace
        if content.hasSuffix("#") {
            let withoutTrailingHashes = content.reversed().drop { $0 == "#" }
            if withoutTrailingHashes.isEmpty {
                content = ""
            } else if let beforeHash = withoutTrailingHashes.first, beforeHash == " " || beforeHash == "\t" {
                content = trimHorizontalWhitespace(String(withoutTrailingHashes.reversed()))
            }
        }
        return (hashes.count, content)
    }

    // MARK: - Thematic Break Helpers

    private static func isThematicBreak(_ line: String) -> Bool {
        let (indent, rest) = leadingSpaceCountAndRest(line)
        guard indent <= 3 else { return false }
        var marker: Character?
        var count = 0
        for ch in rest {
            if ch == " " || ch == "\t" { continue }
            if ch == "-" || ch == "*" || ch == "_" {
                if let m = marker, m != ch { return false }
                marker = ch
                count += 1
            } else {
                return false
            }
        }
        return count >= 3
    }

    // MARK: - Blockquote Helpers

    private static func matchBlockquoteLine(_ line: String) -> String? {
        let (indent, rest) = leadingSpaceCountAndRest(line)
        guard indent <= 3, rest.first == ">" else { return nil }
        let after = rest.dropFirst()
        if after.first == " " {
            return String(after.dropFirst())
        }
        return String(after)
    }

    // MARK: - GFM Table Helpers

    private static func matchTableHeaderAndDelimiter(
        headerLine: String,
        delimiterLine: String
    ) -> (headers: [String], alignments: [LPMarkdownTableAlignment])? {
        let headerTrimmed = trimHorizontalWhitespace(headerLine)
        let delimTrimmed = trimHorizontalWhitespace(delimiterLine)
        guard !headerTrimmed.isEmpty, !delimTrimmed.isEmpty else { return nil }
        guard containsUnescapedPipe(headerTrimmed), containsUnescapedPipe(delimTrimmed) else { return nil }

        let headerCells = splitTableRow(headerTrimmed)
        let delimCells = splitTableRow(delimTrimmed)
        guard !headerCells.isEmpty, headerCells.count == delimCells.count else { return nil }

        var alignments: [LPMarkdownTableAlignment] = []
        alignments.reserveCapacity(delimCells.count)
        for cell in delimCells {
            guard let alignment = parseTableAlignment(cell) else { return nil }
            alignments.append(alignment)
        }
        return (headerCells, alignments)
    }

    private static func parseTableAlignment(_ cell: String) -> LPMarkdownTableAlignment? {
        let s = trimHorizontalWhitespace(cell)
        guard !s.isEmpty else { return nil }
        let leadingColon = s.first == ":"
        let trailingColon = s.last == ":" && s.count > 1
        let start = leadingColon ? s.index(after: s.startIndex) : s.startIndex
        let end = trailingColon ? s.index(before: s.endIndex) : s.endIndex
        guard start < end else { return nil }
        let dashes = s[start..<end]
        guard !dashes.isEmpty, dashes.allSatisfy({ $0 == "-" }) else { return nil }

        switch (leadingColon, trailingColon) {
        case (true, true):  return .center
        case (false, true): return .trailing
        default:            return .leading
        }
    }

    private static func containsUnescapedPipe(_ s: String) -> Bool {
        let chars = Array(s)
        var i = 0
        while i < chars.count {
            let ch = chars[i]
            if ch == "\\" && i + 1 < chars.count {
                i += 2
                continue
            }
            if ch == "`" {
                var ticks = 0
                while i + ticks < chars.count && chars[i + ticks] == "`" { ticks += 1 }
                if let close = findClosingBackticks(in: chars, from: i + ticks, end: chars.count, count: ticks) {
                    i = close + ticks
                    continue
                }
                i += ticks
                continue
            }
            if ch == "|" {
                return true
            }
            i += 1
        }
        return false
    }

    private static func splitTableRow(_ trimmedLine: String) -> [String] {
        let chars = Array(trimmedLine)
        var rawCells: [String] = []
        var current = ""
        var i = 0
        let n = chars.count

        let startsWithPipe = chars.first == "|"
        if startsWithPipe { i = 1 }

        while i < n {
            let ch = chars[i]
            if ch == "\\" && i + 1 < n && chars[i + 1] == "|" {
                current.append("|")
                i += 2
                continue
            }
            if ch == "`" {
                var ticks = 0
                while i + ticks < n && chars[i + ticks] == "`" { ticks += 1 }
                if let close = findClosingBackticks(in: chars, from: i + ticks, end: n, count: ticks) {
                    // Inside backticks, unescape GFM `\|` to `|` while preserving backticks
                    for k in i..<(i + ticks) { current.append(chars[k]) }
                    var k = i + ticks
                    while k < close {
                        if chars[k] == "\\" && k + 1 < close && chars[k + 1] == "|" {
                            current.append("|")
                            k += 2
                        } else {
                            current.append(chars[k])
                            k += 1
                        }
                    }
                    for k in close..<(close + ticks) { current.append(chars[k]) }
                    i = close + ticks
                    continue
                }
                for _ in 0..<ticks { current.append("`") }
                i += ticks
                continue
            }
            if ch == "|" {
                rawCells.append(trimHorizontalWhitespace(current))
                current.removeAll(keepingCapacity: true)
                i += 1
                continue
            }
            current.append(ch)
            i += 1
        }

        // Only append trailing buffer if row didn't end with an unescaped pipe (or had non-empty content)
        let trailingTrimmed = trimHorizontalWhitespace(current)
        let endedWithUnescapedPipe = endsWithUnescapedPipe(chars)
        if !endedWithUnescapedPipe || !trailingTrimmed.isEmpty {
            rawCells.append(trailingTrimmed)
        }
        return rawCells
    }

    private static func endsWithUnescapedPipe(_ chars: [Character]) -> Bool {
        guard chars.last == "|" else { return false }
        var backslashes = 0
        var idx = chars.count - 2
        while idx >= 0 && chars[idx] == "\\" {
            backslashes += 1
            idx -= 1
        }
        return backslashes.isMultiple(of: 2)
    }

    // MARK: - List Helpers

    private struct RawListItem {
        let indent: Int
        let kind: LPMarkdownListItem.Kind
        var lines: [String]
    }

    private static func canListItemInterruptParagraph(_ line: String) -> Bool {
        guard let item = matchListItem(line), !item.content.isEmpty else { return false }
        switch item.kind {
        case .unordered, .checklist:
            return true
        case .ordered(let number):
            // Per CommonMark: only an ordered list starting at 1 interrupts an active paragraph
            // (prevents wrapped years like "2026. More text" from splitting a paragraph).
            return number == 1
        }
    }

    private static func matchListItem(_ line: String) -> (indent: Int, kind: LPMarkdownListItem.Kind, content: String)? {
        var indent = 0
        var idx = line.startIndex
        while idx < line.endIndex {
            let ch = line[idx]
            if ch == " " {
                indent += 1
                idx = line.index(after: idx)
            } else if ch == "\t" {
                indent += 4 - (indent % 4)
                idx = line.index(after: idx)
            } else {
                break
            }
        }
        guard idx < line.endIndex else { return nil }
        let rest = line[idx...]

        // Unordered list markers: -, *, +, •
        if let first = rest.first, first == "-" || first == "*" || first == "+" || first == "•" {
            let afterMarker = rest.index(after: rest.startIndex)
            guard afterMarker < rest.endIndex, rest[afterMarker] == " " || rest[afterMarker] == "\t" else {
                return nil
            }
            let contentStart = rest.index(after: afterMarker)
            let content = trimHorizontalWhitespace(String(rest[contentStart...]))

            // Check GFM task list syntax: [ ] / [x] / [X]
            if let checklist = matchChecklistPrefix(content) {
                return (indent, .checklist(checked: checklist.checked), checklist.text)
            }
            return (indent, .unordered, content)
        }

        // Ordered list markers: 1. / 1) / 1、
        var numEnd = rest.startIndex
        var digitCount = 0
        while numEnd < rest.endIndex && digitCount < 9 {
            let ch = rest[numEnd]
            if ch.isASCII && ch.isNumber {
                digitCount += 1
                numEnd = rest.index(after: numEnd)
            } else {
                break
            }
        }
        guard digitCount > 0, numEnd < rest.endIndex else { return nil }
        let delimiter = rest[numEnd]
        guard delimiter == "." || delimiter == ")" || delimiter == "、" else { return nil }
        let afterDelim = rest.index(after: numEnd)

        if delimiter == "、" {
            // Chinese enumeration comma `1、项目` often omits space; require non-empty content after it
            guard digitCount <= 3, afterDelim < rest.endIndex else { return nil }
            let content = trimHorizontalWhitespace(String(rest[afterDelim...]))
            guard !content.isEmpty, let number = Int(rest[rest.startIndex..<numEnd]) else { return nil }
            return (indent, .ordered(number), content)
        } else {
            guard afterDelim < rest.endIndex, rest[afterDelim] == " " || rest[afterDelim] == "\t" else {
                return nil
            }
            let contentStart = rest.index(after: afterDelim)
            let content = trimHorizontalWhitespace(String(rest[contentStart...]))
            guard let number = Int(rest[rest.startIndex..<numEnd]) else { return nil }
            return (indent, .ordered(number), content)
        }
    }

    private static func matchChecklistPrefix(_ content: String) -> (checked: Bool, text: String)? {
        let chars = Array(content)
        guard chars.count >= 3, chars[0] == "[", chars[2] == "]" else { return nil }
        let flag = chars[1]
        let checked: Bool
        if flag == " " {
            checked = false
        } else if flag == "x" || flag == "X" {
            checked = true
        } else {
            return nil
        }
        if chars.count == 3 {
            return (checked, "")
        }
        guard chars[3] == " " || chars[3] == "\t" else { return nil }
        let remaining = trimHorizontalWhitespace(String(chars[4...]))
        return (checked, remaining)
    }

    private static func parseList(_ lines: [String], start: Int) -> ([LPMarkdownListItem], Int) {
        var flatItems: [RawListItem] = []
        var i = start
        let count = lines.count

        while i < count {
            let line = lines[i]
            let trimmed = trimHorizontalWhitespace(line)

            if trimmed.isEmpty {
                // Allow a single blank line inside loose lists if the next line is a list item
                if i + 1 < count, matchListItem(lines[i + 1]) != nil {
                    i += 1
                    continue
                }
                break
            }

            if isThematicBreak(line) { break }
            if matchCodeFenceOpen(line) != nil
                || matchHeading(line) != nil
                || matchBlockquoteLine(line) != nil
            {
                break
            }
            if i + 1 < count, matchTableHeaderAndDelimiter(headerLine: line, delimiterLine: lines[i + 1]) != nil {
                break
            }

            if let item = matchListItem(line) {
                flatItems.append(RawListItem(indent: item.indent, kind: item.kind, lines: [item.content]))
                i += 1
                continue
            }

            // Soft-wrap continuation line for the current list item
            if !flatItems.isEmpty {
                flatItems[flatItems.count - 1].lines.append(trimmed)
                i += 1
                continue
            }

            break
        }

        let tree = buildListTree(flatItems)
        return (tree, i)
    }

    private static func buildListTree(_ rawItems: [RawListItem]) -> [LPMarkdownListItem] {
        guard !rawItems.isEmpty else { return [] }
        var index = 0
        return buildListLevel(rawItems, index: &index, baseIndent: rawItems[0].indent, depth: 0)
    }

    private static func buildListLevel(
        _ rawItems: [RawListItem],
        index: inout Int,
        baseIndent: Int,
        depth: Int
    ) -> [LPMarkdownListItem] {
        var result: [LPMarkdownListItem] = []
        while index < rawItems.count {
            let current = rawItems[index]
            if current.indent < baseIndent {
                break
            }
            index += 1

            var children: [LPMarkdownListItem] = []
            if index < rawItems.count && rawItems[index].indent > current.indent && depth < maxBlockDepth {
                children = buildListLevel(rawItems, index: &index, baseIndent: rawItems[index].indent, depth: depth + 1)
            }
            let mergedText = mergeSoftWrap(current.lines)
            result.append(LPMarkdownListItem(kind: current.kind, text: mergedText, children: children))
        }
        return result
    }

    // MARK: - Soft-Wrap Merging & Whitespace Utilities

    private static func mergeSoftWrap(_ lines: [String]) -> String {
        guard !lines.isEmpty else { return "" }
        if lines.count == 1 {
            return trimHorizontalWhitespace(lines[0])
        }

        var output = ""
        for idx in lines.indices {
            let raw = lines[idx]
            let isLast = idx == lines.count - 1
            if isLast {
                output.append(trimLeadingHorizontalWhitespace(raw).trimmingCharacters(in: .whitespaces))
                break
            }

            let leadingTrimmed = idx == 0 ? trimLeadingHorizontalWhitespace(raw) : trimLeadingHorizontalWhitespace(raw)
            let hardBreakBySpaces = hasTwoOrMoreTrailingSpaces(leadingTrimmed)
            let hardBreakByBackslash = hasSingleTrailingBackslash(leadingTrimmed)

            if hardBreakByBackslash {
                output.append(String(leadingTrimmed.dropLast()))
                output.append("\n")
            } else if hardBreakBySpaces {
                output.append(trimTrailingHorizontalWhitespace(leadingTrimmed))
                output.append("\n")
            } else {
                let currentClean = trimTrailingHorizontalWhitespace(leadingTrimmed)
                let nextClean = trimLeadingHorizontalWhitespace(lines[idx + 1])
                output.append(currentClean)
                if !currentClean.isEmpty && !nextClean.isEmpty {
                    if shouldJoinWithoutSpace(previous: currentClean, next: nextClean) {
                        // CJK-to-CJK soft wrap: avoid spurious Latin spaces
                    } else {
                        output.append(" ")
                    }
                }
            }
        }
        return output
    }

    private static func hasTwoOrMoreTrailingSpaces(_ s: String) -> Bool {
        var spaces = 0
        for ch in s.reversed() {
            if ch == " " {
                spaces += 1
                if spaces >= 2 { return true }
            } else {
                break
            }
        }
        return false
    }

    private static func hasSingleTrailingBackslash(_ s: String) -> Bool {
        guard s.last == "\\" else { return false }
        var backslashes = 0
        for ch in s.reversed() {
            if ch == "\\" { backslashes += 1 } else { break }
        }
        return !backslashes.isMultiple(of: 2)
    }

    private static func shouldJoinWithoutSpace(previous: String, next: String) -> Bool {
        guard let lastScalar = previous.unicodeScalars.last,
              let firstScalar = next.unicodeScalars.first else {
            return false
        }
        return isCJKOrFullwidth(lastScalar) && isCJKOrFullwidth(firstScalar)
    }

    private static func leadingSpaceCountAndRest(_ line: String) -> (Int, Substring) {
        var count = 0
        var idx = line.startIndex
        while idx < line.endIndex && line[idx] == " " {
            count += 1
            idx = line.index(after: idx)
        }
        return (count, line[idx...])
    }

    private static func trimHorizontalWhitespace(_ s: String) -> String {
        trimTrailingHorizontalWhitespace(trimLeadingHorizontalWhitespace(s))
    }

    private static func trimLeadingHorizontalWhitespace(_ s: String) -> String {
        var idx = s.startIndex
        while idx < s.endIndex && (s[idx] == " " || s[idx] == "\t") {
            idx = s.index(after: idx)
        }
        return String(s[idx...])
    }

    private static func trimTrailingHorizontalWhitespace(_ s: String) -> String {
        var idx = s.endIndex
        while idx > s.startIndex {
            let prev = s.index(before: idx)
            if s[prev] == " " || s[prev] == "\t" {
                idx = prev
            } else {
                break
            }
        }
        return String(s[..<idx])
    }
}

// MARK: - Inline Parser & AttributedString Builder

/// Deterministic, CJK-safe inline Markdown parser and `AttributedString` renderer.
///
/// Unlike Foundation's `AttributedString(markdown:)`, handles CJK punctuation adjacent to
/// `**bold**`, `*italic*`, `~~strikethrough~~`, `` `code` ``, and `[links](url)` without
/// dropping emphasis, while strictly preserving `snake_case` identifiers.
public enum LPMarkdownInline {
    private static let maxInlineDepth = 8

    /// Parses inline Markdown into structured `LPMarkdownInlineNode` elements.
    public static func parse(_ markdown: String) -> [LPMarkdownInlineNode] {
        guard !markdown.isEmpty else { return [] }
        let chars = Array(markdown)
        return parseRange(chars, start: 0, end: chars.count, depth: 0)
    }

    /// Returns the visible plain text of an inline Markdown string with markup removed.
    public static func plainText(from markdown: String) -> String {
        extractPlainText(from: parse(markdown))
    }

    /// Parses inline Markdown into a SwiftUI-ready `AttributedString`.
    public static func attributedString(
        from markdown: String,
        accent: Color = LPTheme.brand,
        codeBackground: Color = Color.primary.opacity(0.08),
        textColor: Color = .primary,
        fontSize: CGFloat = 13.5,
        baseWeight: Font.Weight = .regular,
        baseDesign: Font.Design = .default,
        underlineLinks: Bool = false
    ) -> AttributedString {
        let nodes = parse(markdown)
        var result = AttributedString()
        let config = RenderConfig(
            accent: accent,
            codeBackground: codeBackground,
            textColor: textColor,
            fontSize: fontSize,
            baseWeight: baseWeight,
            baseDesign: baseDesign,
            underlineLinks: underlineLinks
        )
        let style = StyleState()
        append(nodes: nodes, to: &result, style: style, config: config)
        return result
    }

    // MARK: - Inline Rendering

    private struct RenderConfig {
        let accent: Color
        let codeBackground: Color
        let textColor: Color
        let fontSize: CGFloat
        let baseWeight: Font.Weight
        let baseDesign: Font.Design
        let underlineLinks: Bool
    }

    private struct StyleState {
        var isBold: Bool = false
        var isItalic: Bool = false
        var isStrikethrough: Bool = false
        var linkURL: URL? = nil
    }

    private static func append(
        nodes: [LPMarkdownInlineNode],
        to output: inout AttributedString,
        style: StyleState,
        config: RenderConfig
    ) {
        for node in nodes {
            switch node {
            case .text(let string):
                guard !string.isEmpty else { continue }
                var attrs = AttributeContainer()
                var effectiveWeight = config.baseWeight
                if style.isBold {
                    effectiveWeight = .bold
                }
                var font = Font.system(size: config.fontSize, weight: effectiveWeight, design: config.baseDesign)
                if style.isItalic {
                    font = font.italic()
                }
                attrs[AttributeScopes.SwiftUIAttributes.FontAttribute.self] = font

                if let url = style.linkURL {
                    attrs[AttributeScopes.FoundationAttributes.LinkAttribute.self] = url
                    attrs[AttributeScopes.SwiftUIAttributes.ForegroundColorAttribute.self] = config.accent
                    attrs[AttributeScopes.SwiftUIAttributes.UnderlineStyleAttribute.self] = Text.LineStyle(
                        pattern: .solid,
                        color: config.underlineLinks ? config.accent : config.accent.opacity(0.45)
                    )
                } else if style.isStrikethrough {
                    attrs[AttributeScopes.SwiftUIAttributes.ForegroundColorAttribute.self] = config.textColor.opacity(0.68)
                } else {
                    attrs[AttributeScopes.SwiftUIAttributes.ForegroundColorAttribute.self] = config.textColor
                }

                if style.isStrikethrough {
                    attrs[AttributeScopes.SwiftUIAttributes.StrikethroughStyleAttribute.self] = .single
                }

                var intent: InlinePresentationIntent = []
                if style.isBold { intent.insert(.stronglyEmphasized) }
                if style.isItalic { intent.insert(.emphasized) }
                if style.isStrikethrough { intent.insert(.strikethrough) }
                if !intent.isEmpty {
                    attrs[AttributeScopes.FoundationAttributes.InlinePresentationIntentAttribute.self] = intent
                }

                output.append(AttributedString(string, attributes: attrs))

            case .strong(let children):
                var next = style
                next.isBold = true
                append(nodes: children, to: &output, style: next, config: config)

            case .emphasis(let children):
                var next = style
                next.isItalic = true
                append(nodes: children, to: &output, style: next, config: config)

            case .strikethrough(let children):
                var next = style
                next.isStrikethrough = true
                append(nodes: children, to: &output, style: next, config: config)

            case .code(let code):
                guard !code.isEmpty else { continue }
                var attrs = AttributeContainer()
                let codeSize = max(11, config.fontSize - 1)
                let weight: Font.Weight = style.isBold ? .semibold : .regular
                attrs[AttributeScopes.SwiftUIAttributes.FontAttribute.self] = .system(
                    size: codeSize,
                    weight: weight,
                    design: .monospaced
                )
                attrs[AttributeScopes.SwiftUIAttributes.BackgroundColorAttribute.self] = config.codeBackground
                if let url = style.linkURL {
                    attrs[AttributeScopes.FoundationAttributes.LinkAttribute.self] = url
                    attrs[AttributeScopes.SwiftUIAttributes.ForegroundColorAttribute.self] = config.accent
                    attrs[AttributeScopes.SwiftUIAttributes.UnderlineStyleAttribute.self] = Text.LineStyle(
                        pattern: .solid,
                        color: config.underlineLinks ? config.accent : config.accent.opacity(0.45)
                    )
                } else {
                    attrs[AttributeScopes.SwiftUIAttributes.ForegroundColorAttribute.self] = config.textColor
                }
                if style.isStrikethrough {
                    attrs[AttributeScopes.SwiftUIAttributes.StrikethroughStyleAttribute.self] = .single
                }
                var intent: InlinePresentationIntent = [.code]
                if style.isStrikethrough { intent.insert(.strikethrough) }
                attrs[AttributeScopes.FoundationAttributes.InlinePresentationIntentAttribute.self] = intent
                output.append(AttributedString(code, attributes: attrs))

            case .link(let label, let destination):
                var next = style
                next.linkURL = resolvedSafeURL(from: destination)
                append(nodes: label, to: &output, style: next, config: config)
            }
        }
    }

    private static func extractPlainText(from nodes: [LPMarkdownInlineNode]) -> String {
        var out = ""
        for node in nodes {
            switch node {
            case .text(let s), .code(let s):
                out.append(s)
            case .strong(let c), .emphasis(let c), .strikethrough(let c), .link(let c, _):
                out.append(extractPlainText(from: c))
            }
        }
        return out
    }

    private static func resolvedSafeURL(from raw: String) -> URL? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        let lower = trimmed.lowercased()
        if lower.hasPrefix("javascript:") || lower.hasPrefix("vbscript:") || lower.hasPrefix("data:") {
            return nil
        }
        if let url = URL(string: trimmed) {
            return url
        }
        if let encoded = trimmed.addingPercentEncoding(withAllowedCharacters: .urlFragmentAllowed),
           let url = URL(string: encoded)
        {
            return url
        }
        return nil
    }

    // MARK: - Recursive Descent Inline Scanner

    private static func parseRange(
        _ chars: [Character],
        start: Int,
        end: Int,
        depth: Int
    ) -> [LPMarkdownInlineNode] {
        var nodes: [LPMarkdownInlineNode] = []
        var textBuffer = ""

        func flushText() {
            if !textBuffer.isEmpty {
                nodes.append(.text(textBuffer))
                textBuffer.removeAll(keepingCapacity: true)
            }
        }

        var i = start
        while i < end {
            let ch = chars[i]

            // 1. Backslash escape for ASCII punctuation
            if ch == "\\" && i + 1 < end && isASCIIPunctuation(chars[i + 1]) {
                textBuffer.append(chars[i + 1])
                i += 2
                continue
            }

            // 2. Inline code span (`...` or ``...``)
            if ch == "`" {
                var ticks = 0
                while i + ticks < end && chars[i + ticks] == "`" { ticks += 1 }
                if let close = findClosingBackticks(in: chars, from: i + ticks, end: end, count: ticks) {
                    flushText()
                    var raw = String(chars[(i + ticks)..<close]).replacingOccurrences(of: "\n", with: " ")
                    if raw.count >= 2, raw.first == " ", raw.last == " ", !raw.allSatisfy({ $0 == " " }) {
                        raw = String(raw.dropFirst().dropLast())
                    }
                    nodes.append(.code(raw))
                    i = close + ticks
                    continue
                }
                for _ in 0..<ticks { textBuffer.append("`") }
                i += ticks
                continue
            }

            // 3. Autolink (<https://...>, <http://...>, <mailto:...>)
            if ch == "<", let autolink = matchAutolink(chars, from: i, end: end) {
                flushText()
                let display = autolink.destination.lowercased().hasPrefix("mailto:")
                    ? String(autolink.destination.dropFirst(7))
                    : autolink.destination
                nodes.append(.link(label: [.text(display)], destination: autolink.destination))
                i = autolink.nextIndex
                continue
            }

            // 4. Image ![alt](url) or Link [label](url)
            if (ch == "[" || (ch == "!" && i + 1 < end && chars[i + 1] == "[")),
               depth < maxInlineDepth,
               let parsedLink = matchLink(chars, from: i, end: end, depth: depth)
            {
                flushText()
                nodes.append(parsedLink.node)
                i = parsedLink.nextIndex
                continue
            }

            // 5. Strikethrough ~~...~~
            if ch == "~", depth < maxInlineDepth,
               i + 1 < end && chars[i + 1] == "~",
               !(i + 2 < end && chars[i + 2] == "~")
            {
                let contentStart = i + 2
                if contentStart < end && !chars[contentStart].isWhitespace,
                   let closeIdx = findClosingTildePair(in: chars, from: contentStart, end: end),
                   closeIdx > contentStart
                {
                    flushText()
                    let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
                    nodes.append(.strikethrough(inner))
                    i = closeIdx + 2
                    continue
                }
            }

            // 6. Asterisk emphasis / bold / bold-italic (*, **, ***)
            if ch == "*", depth < maxInlineDepth {
                if let matched = matchAsteriskStyle(chars, from: i, start: start, end: end, depth: depth) {
                    flushText()
                    nodes.append(matched.node)
                    i = matched.nextIndex
                    continue
                }
            }

            // 7. Underscore emphasis / bold / bold-italic (_, __, ___) — preserving snake_case
            if ch == "_", depth < maxInlineDepth {
                if let matched = matchUnderscoreStyle(chars, from: i, start: start, end: end, depth: depth) {
                    flushText()
                    nodes.append(matched.node)
                    i = matched.nextIndex
                    continue
                }
            }

            textBuffer.append(ch)
            i += 1
        }

        flushText()
        return nodes
    }

    // MARK: - Link & Autolink Matching

    private static func matchAutolink(
        _ chars: [Character],
        from i: Int,
        end: Int
    ) -> (destination: String, nextIndex: Int)? {
        var j = i + 1
        while j < end {
            let c = chars[j]
            if c == ">" {
                let candidate = String(chars[(i + 1)..<j])
                let lower = candidate.lowercased()
                if (lower.hasPrefix("https://") && candidate.count > 8)
                    || (lower.hasPrefix("http://") && candidate.count > 7)
                    || (lower.hasPrefix("mailto:") && candidate.count > 7)
                {
                    return (candidate, j + 1)
                }
                return nil
            }
            if c.isWhitespace || c == "<" {
                return nil
            }
            j += 1
        }
        return nil
    }

    private static func matchLink(
        _ chars: [Character],
        from i: Int,
        end: Int,
        depth: Int
    ) -> (node: LPMarkdownInlineNode, nextIndex: Int)? {
        let isImage = chars[i] == "!"
        let openBracket = isImage ? i + 1 : i
        guard openBracket < end && chars[openBracket] == "[" else { return nil }

        // Find matching ']', skipping escapes and inline code spans
        var j = openBracket + 1
        var bracketDepth = 1
        var closeBracket: Int?
        while j < end {
            let c = chars[j]
            if c == "\\" && j + 1 < end {
                j += 2
                continue
            }
            if c == "`" {
                var ticks = 0
                while j + ticks < end && chars[j + ticks] == "`" { ticks += 1 }
                if let codeClose = findClosingBackticks(in: chars, from: j + ticks, end: end, count: ticks) {
                    j = codeClose + ticks
                    continue
                }
                j += ticks
                continue
            }
            if c == "[" {
                bracketDepth += 1
            } else if c == "]" {
                bracketDepth -= 1
                if bracketDepth == 0 {
                    closeBracket = j
                    break
                }
            }
            j += 1
        }

        guard let labelEnd = closeBracket,
              labelEnd + 1 < end,
              chars[labelEnd + 1] == "(" else {
            return nil
        }

        // Parse destination inside (...)
        var p = labelEnd + 2
        while p < end && (chars[p] == " " || chars[p] == "\t") { p += 1 }
        guard p < end else { return nil }

        var destination = ""
        if chars[p] == "<" {
            p += 1
            while p < end && chars[p] != ">" && chars[p] != "\n" {
                if chars[p] == "\\" && p + 1 < end && isASCIIPunctuation(chars[p + 1]) {
                    destination.append(chars[p + 1])
                    p += 2
                } else {
                    destination.append(chars[p])
                    p += 1
                }
            }
            guard p < end && chars[p] == ">" else { return nil }
            p += 1
        } else {
            var parenDepth = 0
            while p < end {
                let c = chars[p]
                if c == "\\" && p + 1 < end && isASCIIPunctuation(chars[p + 1]) {
                    destination.append(chars[p + 1])
                    p += 2
                    continue
                }
                if c == "(" {
                    parenDepth += 1
                    destination.append(c)
                    p += 1
                    continue
                }
                if c == ")" {
                    if parenDepth == 0 { break }
                    parenDepth -= 1
                    destination.append(c)
                    p += 1
                    continue
                }
                if c.isWhitespace {
                    break
                }
                destination.append(c)
                p += 1
            }
        }

        // Skip optional whitespace & optional title ("..." or '...')
        while p < end && chars[p].isWhitespace { p += 1 }
        if p < end && (chars[p] == "\"" || chars[p] == "'") {
            let quote = chars[p]
            p += 1
            while p < end && chars[p] != quote {
                if chars[p] == "\\" && p + 1 < end { p += 2 } else { p += 1 }
            }
            guard p < end && chars[p] == quote else { return nil }
            p += 1
            while p < end && chars[p].isWhitespace { p += 1 }
        }

        guard p < end && chars[p] == ")", !destination.isEmpty else { return nil }

        let labelNodes = parseRange(chars, start: openBracket + 1, end: labelEnd, depth: depth + 1)
        let resolvedLabel = labelNodes.isEmpty ? [.text(destination)] : labelNodes
        return (.link(label: resolvedLabel, destination: destination), p + 1)
    }

    // MARK: - Asterisk & Underscore Delimiter Matching

    private static func matchAsteriskStyle(
        _ chars: [Character],
        from i: Int,
        start: Int,
        end: Int,
        depth: Int
    ) -> (node: LPMarkdownInlineNode, nextIndex: Int)? {
        var runLen = 0
        while i + runLen < end && chars[i + runLen] == "*" { runLen += 1 }

        // 1. Try ***bold italic***
        if runLen >= 3 {
            let contentStart = i + 3
            if contentStart < end && !chars[contentStart].isWhitespace,
               let closeIdx = findClosingAsterisks(in: chars, from: contentStart, end: end, count: 3),
               closeIdx > contentStart
            {
                let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
                return (.strong([.emphasis(inner)]), closeIdx + 3)
            }
        }

        // 2. Try **bold** (including ***italic* and bold**; deferring ***bold** and italic* to step 3)
        if runLen >= 2 {
            let contentStart = i + 2
            if contentStart < end && !chars[contentStart].isWhitespace,
               let closeIdx = findClosingAsterisks(in: chars, from: contentStart, end: end, count: 2),
               closeIdx > contentStart
            {
                let shouldDeferToSingleItalic: Bool
                if runLen == 3 && chars[contentStart] == "*" {
                    // Check if the 3rd '*' closes inside before closeIdx (***italic* and bold**)
                    let hasInnerItalicClose = findClosingAsterisks(in: chars, from: contentStart + 1, end: closeIdx, count: 1) != nil
                    shouldDeferToSingleItalic = !hasInnerItalicClose
                } else {
                    shouldDeferToSingleItalic = false
                }

                if !shouldDeferToSingleItalic {
                    let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
                    return (.strong(inner), closeIdx + 2)
                }
            }
        }

        // 3. Try *italic* (guarding numeric multiplication like 2*3*4)
        let contentStart = i + 1
        if contentStart < end && !chars[contentStart].isWhitespace {
            let isNumericMult = i > start && isASCIIDigit(chars[i - 1]) && isASCIIDigit(chars[contentStart])
            if !isNumericMult,
               let closeIdx = findClosingAsterisks(in: chars, from: contentStart, end: end, count: 1),
               closeIdx > contentStart
            {
                let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
                return (.emphasis(inner), closeIdx + 1)
            }
        }

        return nil
    }

    private static func matchUnderscoreStyle(
        _ chars: [Character],
        from i: Int,
        start: Int,
        end: Int,
        depth: Int
    ) -> (node: LPMarkdownInlineNode, nextIndex: Int)? {
        // Strict snake_case guard: ASCII alphanumeric or '_' before opening '_' blocks opening.
        // CJK characters, CJK punctuation, ASCII punctuation, whitespace, and start-of-string all allow opening.
        if i > start && isASCIIWordChar(chars[i - 1]) {
            return nil
        }

        var runLen = 0
        while i + runLen < end && chars[i + runLen] == "_" { runLen += 1 }

        // 1. Try ___bold italic___
        if runLen >= 3 {
            let contentStart = i + 3
            if contentStart < end && !chars[contentStart].isWhitespace,
               let closeIdx = findClosingUnderscores(in: chars, from: contentStart, end: end, count: 3),
               closeIdx > contentStart
            {
                let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
                return (.strong([.emphasis(inner)]), closeIdx + 3)
            }
        }

        // 2. Try __bold__
        if runLen >= 2 {
            let contentStart = i + 2
            if contentStart < end && !chars[contentStart].isWhitespace,
               let closeIdx = findClosingUnderscores(in: chars, from: contentStart, end: end, count: 2),
               closeIdx > contentStart
            {
                let shouldDefer: Bool
                if runLen == 3 && chars[contentStart] == "_" {
                    let hasInnerClose = findClosingUnderscores(in: chars, from: contentStart + 1, end: closeIdx, count: 1) != nil
                    shouldDefer = !hasInnerClose
                } else {
                    shouldDefer = false
                }
                if !shouldDefer {
                    let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
                    return (.strong(inner), closeIdx + 2)
                }
            }
        }

        // 3. Try _italic_
        let contentStart = i + 1
        if contentStart < end && !chars[contentStart].isWhitespace,
           let closeIdx = findClosingUnderscores(in: chars, from: contentStart, end: end, count: 1),
           closeIdx > contentStart
        {
            let inner = parseRange(chars, start: contentStart, end: closeIdx, depth: depth + 1)
            return (.emphasis(inner), closeIdx + 1)
        }

        return nil
    }

    // MARK: - Closing Delimiter Scanners

    private static func findClosingTildePair(in chars: [Character], from start: Int, end: Int) -> Int? {
        var j = start
        while j + 1 < end {
            if skipEscapedOrCode(in: chars, index: &j, end: end) { continue }
            if chars[j] == "~" {
                var run = 0
                while j + run < end && chars[j + run] == "~" { run += 1 }
                if run == 2, j > start, !chars[j - 1].isWhitespace {
                    return j
                }
                j += run
                continue
            }
            j += 1
        }
        return nil
    }

    private static func findClosingAsterisks(
        in chars: [Character],
        from start: Int,
        end: Int,
        count target: Int
    ) -> Int? {
        var j = start
        var singleAsteriskParity = 0
        var doubleAsteriskParity = 0

        while j < end {
            if skipEscapedOrCode(in: chars, index: &j, end: end) { continue }
            if chars[j] == "*" {
                var run = 0
                while j + run < end && chars[j + run] == "*" { run += 1 }
                let precededByNonSpace = j > start && !chars[j - 1].isWhitespace

                switch target {
                case 3:
                    if run >= 3 && precededByNonSpace {
                        return j + run - 3
                    }
                case 2:
                    if run == 2 && precededByNonSpace {
                        return j
                    }
                    if run >= 3 && precededByNonSpace {
                        // Leave one '*' inside if an inner *italic* is open (e.g. **bold *italic***)
                        if singleAsteriskParity % 2 == 1 {
                            return j + 1
                        }
                        return j
                    }
                    if run == 1 {
                        let surroundedBySpace = j > start && chars[j - 1].isWhitespace && (j + 1 < end && chars[j + 1].isWhitespace)
                        if !surroundedBySpace {
                            singleAsteriskParity += 1
                        }
                    }
                case 1:
                    if run == 1 && precededByNonSpace {
                        // Avoid matching digit*digit multiplication as closing italic
                        let isMult = j + 1 < end && isASCIIDigit(chars[j - 1]) && isASCIIDigit(chars[j + 1])
                        if !isMult && doubleAsteriskParity % 2 == 0 {
                            return j
                        }
                    }
                    if run == 2 {
                        doubleAsteriskParity += 1
                    }
                    if run >= 3 && precededByNonSpace {
                        // e.g. *italic **bold*** -> last '*' closes outer italic if inner ** is open
                        if doubleAsteriskParity % 2 == 1 {
                            return j + run - 1
                        }
                        return j
                    }
                default:
                    break
                }
                j += run
                continue
            }
            j += 1
        }
        return nil
    }

    private static func findClosingUnderscores(
        in chars: [Character],
        from start: Int,
        end: Int,
        count target: Int
    ) -> Int? {
        var j = start
        var singleParity = 0
        var doubleParity = 0

        while j < end {
            if skipEscapedOrCode(in: chars, index: &j, end: end) { continue }
            if chars[j] == "_" {
                var run = 0
                while j + run < end && chars[j + run] == "_" { run += 1 }
                let precededByNonSpace = j > start && !chars[j - 1].isWhitespace
                let followedByASCIIWord = (j + run < end) && isASCIIWordChar(chars[j + run])

                if !followedByASCIIWord && precededByNonSpace {
                    switch target {
                    case 3:
                        if run >= 3 { return j + run - 3 }
                    case 2:
                        if run == 2 { return j }
                        if run >= 3 { return singleParity % 2 == 1 ? j + 1 : j }
                    case 1:
                        if run == 1 && doubleParity % 2 == 0 { return j }
                        if run >= 3 { return doubleParity % 2 == 1 ? j + run - 1 : j }
                    default:
                        break
                    }
                }

                if run == 1 && !followedByASCIIWord { singleParity += 1 }
                if run == 2 { doubleParity += 1 }
                j += run
                continue
            }
            j += 1
        }
        return nil
    }

    private static func skipEscapedOrCode(in chars: [Character], index j: inout Int, end: Int) -> Bool {
        if chars[j] == "\\" && j + 1 < end {
            j += 2
            return true
        }
        if chars[j] == "`" {
            var ticks = 0
            while j + ticks < end && chars[j + ticks] == "`" { ticks += 1 }
            if let close = findClosingBackticks(in: chars, from: j + ticks, end: end, count: ticks) {
                j = close + ticks
            } else {
                j += ticks
            }
            return true
        }
        return false
    }
}

// MARK: - Shared Character Utilities

private func findClosingBackticks(in chars: [Character], from start: Int, end: Int, count: Int) -> Int? {
    var j = start
    while j < end {
        if chars[j] == "`" {
            var run = 0
            while j + run < end && chars[j + run] == "`" { run += 1 }
            if run == count {
                return j
            }
            j += run
        } else {
            j += 1
        }
    }
    return nil
}

private func isASCIIWordChar(_ ch: Character) -> Bool {
    guard ch.isASCII else { return false }
    return ch.isLetter || ch.isNumber || ch == "_"
}

private func isASCIIDigit(_ ch: Character) -> Bool {
    ch.isASCII && ch.isNumber
}

private func isASCIIPunctuation(_ ch: Character) -> Bool {
    guard ch.isASCII, let scalar = ch.unicodeScalars.first, ch.unicodeScalars.count == 1 else {
        return false
    }
    let v = scalar.value
    return (0x21...0x2F).contains(v)
        || (0x3A...0x40).contains(v)
        || (0x5B...0x60).contains(v)
        || (0x7B...0x7E).contains(v)
}

private func isCJKOrFullwidth(_ scalar: UnicodeScalar) -> Bool {
    let v = scalar.value
    return (0x2E80...0x9FFF).contains(v)     // CJK radicals, punctuation, Kana, Unified Ideographs
        || (0xAC00...0xD7AF).contains(v)     // Hangul Syllables
        || (0xF900...0xFAFF).contains(v)     // CJK Compatibility Ideographs
        || (0xFE10...0xFE6F).contains(v)     // CJK Vertical / Compatibility Forms
        || (0xFF00...0xFFEF).contains(v)     // Fullwidth Forms
        || (0x20000...0x2FA1F).contains(v)   // CJK Extensions B–F
}

private func estimatedVisualLength(of text: String) -> Double {
    var units: Double = 0
    for scalar in text.unicodeScalars {
        if isCJKOrFullwidth(scalar) {
            units += 1.85
        } else {
            units += 1.0
        }
    }
    return units
}

// MARK: - LPMarkdownView (LDS 3.0 SwiftUI Renderer)

/// Rich, CJK-safe GFM Markdown view honoring `@LPAmbient` (Light / Dark / OLED / E-Ink & dynamic accent).
///
/// Supports headings (`#`–`######`), soft-wrapped paragraphs, bold/italic/strikethrough/inline code/links,
/// unordered/ordered/checklist/nested lists, nested blockquotes, fenced code blocks with copy button,
/// GFM tables with column alignment & smart responsive width, and horizontal rules.
public struct LPMarkdownView: View {
    public let markdown: String
    public var fontSize: CGFloat
    public var selectable: Bool

    @LPAmbient private var ambient

    public init(
        _ markdown: String,
        fontSize: CGFloat = 13.5,
        selectable: Bool = true
    ) {
        self.markdown = markdown
        self.fontSize = fontSize
        self.selectable = selectable
    }

    public init(
        markdown: String,
        fontSize: CGFloat = 13.5,
        selectable: Bool = true
    ) {
        self.markdown = markdown
        self.fontSize = fontSize
        self.selectable = selectable
    }

    public var body: some View {
        let blocks = LPMarkdownParser.parse(markdown)
        if !blocks.isEmpty {
            LPMarkdownBlocksView(
                blocks: blocks,
                fontSize: fontSize,
                selectable: selectable,
                textColor: .primary,
                quoteDepth: 0
            )
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

// MARK: - Block List Renderer

private struct LPMarkdownBlocksView: View {
    let blocks: [LPMarkdownBlock]
    let fontSize: CGFloat
    let selectable: Bool
    let textColor: Color
    let quoteDepth: Int

    @LPAmbient private var ambient

    private var blockSpacing: CGFloat {
        max(8, fontSize * 0.65)
    }

    private var codeBackground: Color {
        if ambient.eInk { return Color.primary.opacity(0.10) }
        if ambient.oled && ambient.isDark { return Color.white.opacity(0.12) }
        return ambient.isDark ? Color.white.opacity(0.10) : Color.primary.opacity(0.07)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: blockSpacing) {
            ForEach(Array(blocks.enumerated()), id: \.offset) { index, block in
                blockView(block, isFirst: index == 0)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private func blockView(_ block: LPMarkdownBlock, isFirst: Bool) -> some View {
        switch block {
        case .heading(let level, let text):
            headingView(level: level, text: text, isFirst: isFirst)

        case .paragraph(let text):
            Text(
                LPMarkdownInline.attributedString(
                    from: text,
                    accent: ambient.accent,
                    codeBackground: codeBackground,
                    textColor: textColor,
                    fontSize: fontSize,
                    baseWeight: .regular,
                    underlineLinks: ambient.eInk
                )
            )
            .lineSpacing(fontSize * 0.38)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            .lpMarkdownSelectable(selectable)

        case .list(let items):
            LPMarkdownListView(
                items: items,
                fontSize: fontSize,
                selectable: selectable,
                textColor: textColor,
                codeBackground: codeBackground
            )

        case .blockquote(let innerBlocks):
            HStack(alignment: .top, spacing: LPTheme.Space.m) {
                Capsule(style: .continuous)
                    .fill(ambient.eInk ? Color.primary : ambient.accent.opacity(0.55))
                    .frame(width: 3)

                AnyView(
                    LPMarkdownBlocksView(
                        blocks: innerBlocks,
                        fontSize: fontSize,
                        selectable: selectable,
                        textColor: ambient.eInk ? .primary : .secondary,
                        quoteDepth: quoteDepth + 1
                    )
                )
                .padding(.vertical, 2)
            }
            .padding(.horizontal, quoteDepth == 0 ? LPTheme.Space.s : 0)
            .padding(.vertical, quoteDepth == 0 ? LPTheme.Space.xs : 0)
            .background {
                if quoteDepth == 0 && !ambient.eInk {
                    RoundedRectangle(cornerRadius: LPTheme.Radius.chip, style: .continuous)
                        .fill(ambient.surface(.inset).opacity(0.55))
                }
            }
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)

        case .codeBlock(let language, let code):
            LPMarkdownCodeBlockView(
                language: language,
                code: code,
                fontSize: max(11, fontSize - 1.5),
                selectable: selectable
            )

        case .table(let headers, let alignments, let rows):
            LPMarkdownTableView(
                headers: headers,
                alignments: alignments,
                rows: rows,
                fontSize: max(11, fontSize - 0.5),
                selectable: selectable,
                codeBackground: codeBackground
            )

        case .thematicBreak:
            Rectangle()
                .fill(ambient.hairline)
                .frame(height: ambient.hairlineWidth)
                .padding(.vertical, max(4, fontSize * 0.3))
        }
    }

    @ViewBuilder
    private func headingView(level: Int, text: String, isFirst: Bool) -> some View {
        let spec = headingSpec(for: level)
        VStack(alignment: .leading, spacing: level == 1 ? LPTheme.Space.xs + 2 : 0) {
            Text(
                LPMarkdownInline.attributedString(
                    from: text,
                    accent: ambient.accent,
                    codeBackground: codeBackground,
                    textColor: spec.color,
                    fontSize: spec.size,
                    baseWeight: spec.weight,
                    underlineLinks: ambient.eInk
                )
            )
            .tracking(spec.tracking)
            .lineSpacing(spec.size * 0.2)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            .lpMarkdownSelectable(selectable)

            if level == 1 {
                Rectangle()
                    .fill(ambient.hairline)
                    .frame(height: ambient.hairlineWidth)
            }
        }
        .padding(.top, isFirst ? 0 : spec.topPadding)
        .accessibilityAddTraits(.isHeader)
    }

    private func headingSpec(for level: Int) -> (size: CGFloat, weight: Font.Weight, tracking: CGFloat, topPadding: CGFloat, color: Color) {
        switch level {
        case 1:
            return (fontSize * 1.48, .bold, -0.35, fontSize * 0.48, textColor)
        case 2:
            return (fontSize * 1.30, .bold, -0.25, fontSize * 0.42, textColor)
        case 3:
            return (fontSize * 1.15, .semibold, -0.15, fontSize * 0.30, textColor)
        case 4:
            return (fontSize * 1.05, .semibold, 0, fontSize * 0.18, textColor)
        case 5:
            return (fontSize, .semibold, 0, fontSize * 0.12, textColor == .primary ? Color.primary.opacity(0.90) : textColor)
        default:
            return (max(11, fontSize * 0.92), .semibold, 0, fontSize * 0.10, .secondary)
        }
    }
}

// MARK: - List Renderer (Unordered / Ordered / Checklist / Nested)

private struct LPMarkdownListView: View {
    struct FlatRow: Identifiable {
        let id: Int
        let depth: Int
        let kind: LPMarkdownListItem.Kind
        let text: String
    }

    let items: [LPMarkdownListItem]
    let fontSize: CGFloat
    let selectable: Bool
    let textColor: Color
    let codeBackground: Color

    @LPAmbient private var ambient

    private var flattened: [FlatRow] {
        var rows: [FlatRow] = []
        func walk(_ list: [LPMarkdownListItem], depth: Int) {
            for item in list {
                rows.append(FlatRow(id: rows.count, depth: depth, kind: item.kind, text: item.text))
                if !item.children.isEmpty {
                    walk(item.children, depth: depth + 1)
                }
            }
        }
        walk(items, depth: 0)
        return rows
    }

    var body: some View {
        let indentStep = max(16, fontSize * 1.3)
        VStack(alignment: .leading, spacing: max(4, fontSize * 0.34)) {
            ForEach(flattened) { row in
                rowView(row)
                    .padding(.leading, CGFloat(row.depth) * indentStep)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private func rowView(_ row: FlatRow) -> some View {
        switch row.kind {
        case .checklist(let checked):
            HStack(alignment: .top, spacing: 8) {
                Image(systemName: checked ? "checkmark.square.fill" : "square")
                    .font(.system(size: max(12.5, fontSize * 0.96), weight: .medium))
                    .foregroundStyle(checked ? ambient.accent : Color.secondary)
                    .padding(.top, max(1.5, fontSize * 0.12))
                    .frame(width: max(16, fontSize * 1.15), alignment: .center)
                    .accessibilityLabel(checked ? "已完成" : "未完成")

                Text(
                    LPMarkdownInline.attributedString(
                        from: row.text,
                        accent: ambient.accent,
                        codeBackground: codeBackground,
                        textColor: checked && !ambient.eInk ? .secondary : textColor,
                        fontSize: fontSize,
                        baseWeight: .regular,
                        underlineLinks: ambient.eInk
                    )
                )
                .strikethrough(checked && !ambient.eInk, color: .secondary.opacity(0.6))
                .lineSpacing(fontSize * 0.34)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
                .lpMarkdownSelectable(selectable)
            }

        case .ordered(let number):
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text("\(number).")
                    .font(.system(size: fontSize, weight: .medium).monospacedDigit())
                    .foregroundStyle(.secondary)
                    .frame(minWidth: max(20, fontSize * 1.5), alignment: .trailing)

                Text(
                    LPMarkdownInline.attributedString(
                        from: row.text,
                        accent: ambient.accent,
                        codeBackground: codeBackground,
                        textColor: textColor,
                        fontSize: fontSize,
                        baseWeight: .regular,
                        underlineLinks: ambient.eInk
                    )
                )
                .lineSpacing(fontSize * 0.34)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
                .lpMarkdownSelectable(selectable)
            }

        case .unordered:
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                unorderedBullet(depth: row.depth)
                    .frame(minWidth: max(14, fontSize * 1.05), alignment: .trailing)

                Text(
                    LPMarkdownInline.attributedString(
                        from: row.text,
                        accent: ambient.accent,
                        codeBackground: codeBackground,
                        textColor: textColor,
                        fontSize: fontSize,
                        baseWeight: .regular,
                        underlineLinks: ambient.eInk
                    )
                )
                .lineSpacing(fontSize * 0.34)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
                .lpMarkdownSelectable(selectable)
            }
        }
    }

    private func unorderedBullet(depth: Int) -> some View {
        let symbol: String
        let weight: Font.Weight
        let color: Color
        switch depth {
        case 0:
            symbol = "•"
            weight = .bold
            color = ambient.eInk ? .primary : ambient.accent.opacity(0.85)
        case 1:
            symbol = "◦"
            weight = .semibold
            color = .secondary
        default:
            symbol = "▪"
            weight = .regular
            color = .secondary
        }
        return Text(symbol)
            .font(.system(size: depth >= 2 ? max(10, fontSize * 0.82) : fontSize, weight: weight))
            .foregroundStyle(color)
    }
}

// MARK: - Fenced Code Block Card

private struct LPMarkdownCodeBlockView: View {
    let language: String?
    let code: String
    let fontSize: CGFloat
    let selectable: Bool

    @State private var copyToken: UUID?
    @State private var hoveringCopy = false
    @LPAmbient private var ambient

    private var isCopied: Bool { copyToken != nil }

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.control, style: .continuous)
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: LPTheme.Space.s) {
                Image(systemName: "chevron.left.forwardslash.chevron.right")
                    .font(.system(size: 11, weight: .medium))
                    .foregroundStyle(.tertiary)
                    .accessibilityHidden(true)

                Text((language?.isEmpty == false) ? (language ?? "代码") : "代码")
                    .font(.system(size: max(11.5, min(14, fontSize)), weight: .medium, design: .monospaced))
                    .foregroundStyle(.secondary)
                    .lineLimit(1)

                Spacer(minLength: 0)

                Button {
                    let pasteboard = NSPasteboard.general
                    pasteboard.clearContents()
                    pasteboard.setString(code, forType: .string)
                    let token = UUID()
                    copyToken = token
                    Task { @MainActor in
                        try? await Task.sleep(for: .seconds(1.6))
                        if copyToken == token {
                            copyToken = nil
                        }
                    }
                } label: {
                    HStack(spacing: 4) {
                        Image(systemName: isCopied ? "checkmark" : "doc.on.doc")
                            .font(.system(size: 11, weight: .medium))
                        Text(isCopied ? "已复制" : "复制")
                            .font(LPTheme.Typography.micro)
                    }
                    .foregroundStyle(isCopied ? ambient.tint(LPTheme.success) : Color.secondary)
                    .padding(.horizontal, 8)
                    .frame(minHeight: 24)
                    .background(
                        Capsule(style: .continuous)
                            .fill(hoveringCopy && !ambient.eInk ? LPTheme.Surface.hover : Color.clear)
                    )
                    .overlay {
                        if ambient.eInk && hoveringCopy {
                            Capsule(style: .continuous)
                                .strokeBorder(Color.primary, lineWidth: 1)
                        }
                    }
                    .contentShape(Capsule(style: .continuous))
                }
                .buttonStyle(.plain)
                .onHover { hoveringCopy = $0 }
                .lpAnimation(LPTheme.Motion.hover, value: hoveringCopy)
                .help("复制代码")
                .accessibilityLabel(isCopied ? "已复制代码" : "复制代码")
            }
            .padding(.leading, LPTheme.Space.m)
            .padding(.trailing, LPTheme.Space.xs + 2)
            .frame(height: max(32, fontSize + 20))
            .background(ambient.surface(.inset))

            Rectangle()
                .fill(ambient.hairline)
                .frame(height: ambient.hairlineWidth)

            ScrollView(.horizontal, showsIndicators: true) {
                Text(code.isEmpty ? " " : code)
                    .font(.system(size: fontSize, design: .monospaced))
                    .lineSpacing(max(2.5, fontSize * 0.25))
                    .foregroundStyle(.primary)
                    .lpMarkdownSelectable(selectable)
                    .padding(.horizontal, LPTheme.Space.m + 2)
                    .padding(.vertical, LPTheme.Space.m)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .background(shape.fill(ambient.surface(.raised)))
        .clipShape(shape)
        .overlay(shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
    }
}

// MARK: - Responsive GFM Table

private struct LPMarkdownTableView: View {
    let headers: [String]
    let alignments: [LPMarkdownTableAlignment]
    let rows: [[String]]
    let fontSize: CGFloat
    let selectable: Bool
    let codeBackground: Color

    @State private var containerWidth: CGFloat = 0
    @LPAmbient private var ambient

    private var columnCount: Int {
        max(headers.count, rows.map(\.count).max() ?? 1)
    }

    private var hPad: CGFloat { max(10, fontSize * 0.85) }
    private var vPad: CGFloat { max(7, fontSize * 0.56) }

    var body: some View {
        let layout = computeColumnLayout(availableWidth: containerWidth)
        let shape = RoundedRectangle(cornerRadius: LPTheme.Radius.control, style: .continuous)

        VStack(alignment: .leading, spacing: 0) {
            // Zero-height width probe that tracks both window expansion and shrinking accurately
            Color.clear
                .frame(height: 0)
                .onGeometryChange(for: CGFloat.self) { proxy in
                    proxy.size.width
                } action: { newWidth in
                    if abs(newWidth - containerWidth) > 0.5 {
                        containerWidth = newWidth
                    }
                }

            ScrollView(.horizontal, showsIndicators: layout.needsHorizontalScroll) {
                tableContent(widths: layout.widths)
            }
            .scrollDisabled(!layout.needsHorizontalScroll)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(shape.fill(ambient.surface(.raised)))
            .clipShape(shape)
            .overlay(shape.strokeBorder(ambient.hairline, lineWidth: ambient.hairlineWidth))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func tableContent(widths: [CGFloat]) -> some View {
        let headerBg: Color = ambient.eInk
            ? Color.primary.opacity(0.08)
            : ambient.accent.opacity(ambient.isDark ? 0.11 : 0.065)

        return VStack(alignment: .leading, spacing: 0) {
            // Header row
            tableRow(cells: headers, widths: widths, isHeader: true)
                .background(headerBg)

            if !rows.isEmpty {
                Rectangle()
                    .fill(ambient.eInk ? Color.primary.opacity(0.85) : ambient.hairline)
                    .frame(height: ambient.eInk ? 1.25 : 0.75)

                ForEach(Array(rows.enumerated()), id: \.offset) { rowIndex, row in
                    tableRow(cells: row, widths: widths, isHeader: false)
                        .background(
                            !ambient.eInk && !rowIndex.isMultiple(of: 2)
                                ? ambient.surface(.inset).opacity(0.42)
                                : Color.clear
                        )

                    if rowIndex < rows.count - 1 {
                        Rectangle()
                            .fill(ambient.hairline)
                            .frame(height: ambient.hairlineWidth)
                    }
                }
            }
        }
    }

    private func tableRow(cells: [String], widths: [CGFloat], isHeader: Bool) -> some View {
        HStack(alignment: .top, spacing: 0) {
            ForEach(0..<columnCount, id: \.self) { col in
                let raw = col < cells.count ? cells[col] : ""
                let colAlignment = col < alignments.count ? alignments[col] : .leading
                let cellWidth = col < widths.count ? widths[col] : 100

                Text(
                    LPMarkdownInline.attributedString(
                        from: raw,
                        accent: ambient.accent,
                        codeBackground: codeBackground,
                        textColor: .primary,
                        fontSize: fontSize,
                        baseWeight: isHeader ? .semibold : .regular,
                        underlineLinks: ambient.eInk
                    )
                )
                .multilineTextAlignment(textAlignment(for: colAlignment))
                .lineSpacing(fontSize * 0.25)
                .fixedSize(horizontal: false, vertical: true)
                .lpMarkdownSelectable(selectable)
                .padding(.horizontal, hPad)
                .padding(.vertical, vPad)
                .frame(width: cellWidth, alignment: frameAlignment(for: colAlignment))

                if col < columnCount - 1 {
                    Rectangle()
                        .fill(ambient.hairline.opacity(ambient.eInk ? 0.85 : 0.6))
                        .frame(width: ambient.hairlineWidth)
                }
            }
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    private func computeColumnLayout(availableWidth: CGFloat) -> (widths: [CGFloat], needsHorizontalScroll: Bool) {
        let cols = columnCount
        guard cols > 0 else { return ([], false) }

        let dividerWidth = ambient.hairlineWidth * CGFloat(max(0, cols - 1))
        let usableWidth = max(0, availableWidth - dividerWidth)
        let charUnitPx = fontSize * 0.62
        let cellPaddingTotal = hPad * 2 + 4

        var idealWidths: [CGFloat] = []
        var minWidths: [CGFloat] = []
        idealWidths.reserveCapacity(cols)
        minWidths.reserveCapacity(cols)

        for col in 0..<cols {
            var maxUnits = col < headers.count ? estimatedVisualLength(of: LPMarkdownInline.plainText(from: headers[col])) : 2
            for row in rows where col < row.count {
                let units = estimatedVisualLength(of: LPMarkdownInline.plainText(from: row[col]))
                if units > maxUnits { maxUnits = units }
            }
            let ideal = max(64, ceil(CGFloat(maxUnits) * charUnitPx + cellPaddingTotal))
            let comfortableMin = min(ideal, max(76, fontSize * 6.8))
            idealWidths.append(ideal)
            minWidths.append(comfortableMin)
        }

        let totalIdeal = idealWidths.reduce(0, +)
        let totalMin = minWidths.reduce(0, +)

        // Case 1: Narrow table — fits cleanly without wrapping; expand to fill full available width
        if usableWidth > 0 && totalIdeal <= usableWidth {
            let extra = usableWidth - totalIdeal
            // Distribute extra space favoring wider columns so compact columns (e.g. timestamps) stay crisp
            let weights = idealWidths.map { pow($0, 1.35) }
            let weightSum = max(1, weights.reduce(0, +))
            var widths = idealWidths
            var allocated: CGFloat = 0
            for idx in 0..<cols {
                if idx == cols - 1 {
                    widths[idx] = max(idealWidths[idx], usableWidth - allocated)
                } else {
                    let bonus = floor(extra * (weights[idx] / weightSum))
                    widths[idx] = idealWidths[idx] + bonus
                    allocated += widths[idx]
                }
            }
            return (widths, false)
        }

        // Case 2: Medium table — fits full width with natural cell wrapping (no horizontal scroll needed)
        if usableWidth > 0 && totalMin <= usableWidth {
            let remaining = usableWidth - totalMin
            let flexNeeds = zip(idealWidths, minWidths).map { max(0, $0 - $1) }
            let flexSum = flexNeeds.reduce(0, +)
            var widths = minWidths
            var allocated: CGFloat = 0
            for idx in 0..<cols {
                if idx == cols - 1 {
                    widths[idx] = max(minWidths[idx], usableWidth - allocated)
                } else {
                    let share = flexSum > 0 ? floor(remaining * (flexNeeds[idx] / flexSum)) : floor(remaining / CGFloat(cols))
                    widths[idx] = minWidths[idx] + share
                    allocated += widths[idx]
                }
            }
            return (widths, false)
        }

        // Case 3: Wide table — cap individual column widths cleanly and enable horizontal scroll
        let maxScrollColWidth: CGFloat = usableWidth > 0 ? max(220, min(340, usableWidth * 0.56)) : 300
        let scrollWidths = zip(idealWidths, minWidths).map { ideal, minW in
            max(minW, min(ideal, maxScrollColWidth))
        }
        return (scrollWidths, true)
    }

    private func frameAlignment(for alignment: LPMarkdownTableAlignment) -> Alignment {
        switch alignment {
        case .leading:  return .topLeading
        case .center:   return .top
        case .trailing: return .topTrailing
        }
    }

    private func textAlignment(for alignment: LPMarkdownTableAlignment) -> TextAlignment {
        switch alignment {
        case .leading:  return .leading
        case .center:   return .center
        case .trailing: return .trailing
        }
    }
}

// MARK: - Selection Helper

private extension View {
    @ViewBuilder
    func lpMarkdownSelectable(_ enabled: Bool) -> some View {
        if enabled {
            self.textSelection(.enabled)
        } else {
            self.textSelection(.disabled)
        }
    }
}
