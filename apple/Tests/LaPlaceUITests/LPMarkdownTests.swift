import Foundation
import SwiftUI
import Testing
@testable import LaPlaceUI

@Suite("LPMarkdown Parser & Inline Renderer")
struct LPMarkdownTests {

    @Test("Parses AI calendar summary response (headings, CJK bold, GFM schedule table)")
    func parsesCalendarSummaryMarkdown() {
        let md = """
        ## 当前日历 | 2026 年 12 月

        今天是 **12 月 6 日，星期日**。当前有 **3 个可见日历本**：默认日历、中国节假日·传统节日·二十四节气、团队排期·例会日历。

        ### 默认日历：每日安排

        以下 4 项日程自 12 月 2 日起每天重复，今天也适用。

        | 时间 | 日程 |
        |---|---|
        | 07:30-08:10 | 晨间整理、阅读、早餐 |
        | 08:10-08:40 | 通勤准备、出发 |
        | 08:40-10:40 | 晨间慢跑 |
        | 13:00-15:00 | 方案评审（可与文档互换） |
        """

        let blocks = LPMarkdownParser.parse(md)
        #expect(blocks.count == 5)
        #expect(blocks[0] == .heading(level: 2, text: "当前日历 | 2026 年 12 月"))
        #expect(blocks[1] == .paragraph(text: "今天是 **12 月 6 日，星期日**。当前有 **3 个可见日历本**：默认日历、中国节假日·传统节日·二十四节气、团队排期·例会日历。"))
        #expect(blocks[2] == .heading(level: 3, text: "默认日历：每日安排"))
        #expect(blocks[3] == .paragraph(text: "以下 4 项日程自 12 月 2 日起每天重复，今天也适用。"))

        guard case .table(let headers, let alignments, let rows) = blocks[4] else {
            Issue.record("Expected table block at index 4")
            return
        }
        #expect(headers == ["时间", "日程"])
        #expect(alignments == [.leading, .leading])
        #expect(rows.count == 4)
        #expect(rows[0] == ["07:30-08:10", "晨间整理、阅读、早餐"])
        #expect(rows[3] == ["13:00-15:00", "方案评审（可与文档互换）"])

        // Verify inline bold runs adjacent to CJK punctuation (`。` and `：`)
        let inlineNodes = LPMarkdownInline.parse(
            "今天是 **12 月 6 日，星期日**。当前有 **3 个可见日历本**：默认日历"
        )
        #expect(inlineNodes == [
            .text("今天是 "),
            .strong([.text("12 月 6 日，星期日")]),
            .text("。当前有 "),
            .strong([.text("3 个可见日历本")]),
            .text("：默认日历")
        ])

        let attr = LPMarkdownInline.attributedString(
            from: "今天是 **12 月 6 日，星期日**。当前有 **3 个可见日历本**：",
            accent: LPTheme.brand,
            codeBackground: Color.primary.opacity(0.08),
            textColor: .primary
        )
        let boldRuns = attr.runs.filter { $0.inlinePresentationIntent?.contains(.stronglyEmphasized) == true }
        let boldTexts = boldRuns.map { String(attr[$0.range].characters) }
        #expect(boldTexts == ["12 月 6 日，星期日", "3 个可见日历本"])
    }

    @Test("Handles tricky CJK punctuation directly flanking bold, italic, and strikethrough")
    func handlesCJKFlankingPunctuation() {
        // CommonMark fails on `这是**「重点内容」**，请注意。` and `（**提示：**先完成）`
        let n1 = LPMarkdownInline.parse("这是**「重点内容」**，请注意。")
        #expect(n1 == [
            .text("这是"),
            .strong([.text("「重点内容」")]),
            .text("，请注意。")
        ])

        let n2 = LPMarkdownInline.parse("（**提示：**先阅读*《指南》*）")
        #expect(n2 == [
            .text("（"),
            .strong([.text("提示：")]),
            .text("先阅读"),
            .emphasis([.text("《指南》")]),
            .text("）")
        ])

        let n3 = LPMarkdownInline.parse("价格从~~￥99~~降至**￥49**！")
        #expect(n3 == [
            .text("价格从"),
            .strikethrough([.text("￥99")]),
            .text("降至"),
            .strong([.text("￥49")]),
            .text("！")
        ])

        let n4 = LPMarkdownInline.parse("这是__双下划线加粗__。以及_中文斜体_！")
        #expect(n4 == [
            .text("这是"),
            .strong([.text("双下划线加粗")]),
            .text("。以及"),
            .emphasis([.text("中文斜体")]),
            .text("！")
        ])
    }

    @Test("Preserves snake_case identifiers while still supporting valid underscore emphasis")
    func preservesSnakeCase() {
        let n1 = LPMarkdownInline.parse("Use snake_case_var and is_all_day with foo__bar__baz.")
        #expect(n1 == [.text("Use snake_case_var and is_all_day with foo__bar__baz.")])

        let n2 = LPMarkdownInline.parse("Check _italic_ and __bold__ next to my_var_name!")
        #expect(n2 == [
            .text("Check "),
            .emphasis([.text("italic")]),
            .text(" and "),
            .strong([.text("bold")]),
            .text(" next to my_var_name!")
        ])

        let n3 = LPMarkdownInline.parse("2*3*4 equals 24, while *word* is italic")
        #expect(n3 == [
            .text("2*3*4 equals 24, while "),
            .emphasis([.text("word")]),
            .text(" is italic")
        ])
    }

    @Test("Supports nested bold/italic, inline code precedence, escapes, and clickable links")
    func handlesNestedInlineAndLinks() {
        let n1 = LPMarkdownInline.parse("***bold italic***")
        #expect(n1 == [.strong([.emphasis([.text("bold italic")])])])

        let n2 = LPMarkdownInline.parse("**bold *and italic***")
        #expect(n2 == [.strong([.text("bold "), .emphasis([.text("and italic")])])])

        let n3 = LPMarkdownInline.parse("***italic* and bold**")
        #expect(n3 == [.strong([.emphasis([.text("italic")]), .text(" and bold")])])

        let n4 = LPMarkdownInline.parse("***bold** and italic*")
        #expect(n4 == [.emphasis([.strong([.text("bold")]), .text(" and italic")])])

        let n5 = LPMarkdownInline.parse("`**not bold**` and ``code with `tick` inside``")
        #expect(n5 == [
            .code("**not bold**"),
            .text(" and "),
            .code("code with `tick` inside")
        ])

        let n6 = LPMarkdownInline.parse("详见 [**LaPlace** 文档](https://example.com/wiki/Swift_(lang))。")
        #expect(n6 == [
            .text("详见 "),
            .link(
                label: [.strong([.text("LaPlace")]), .text(" 文档")],
                destination: "https://example.com/wiki/Swift_(lang)"
            ),
            .text("。")
        ])

        let attr = LPMarkdownInline.attributedString(
            from: "打开 [官网](https://laplace.app) 或 `git status`",
            accent: LPTheme.brand,
            codeBackground: Color.primary.opacity(0.08),
            textColor: .primary
        )
        let linkRun = attr.runs.first { $0.link != nil }
        #expect(linkRun?.link == URL(string: "https://laplace.app"))
        let codeRun = attr.runs.first { $0.inlinePresentationIntent?.contains(.code) == true }
        #expect(codeRun.map { String(attr[$0.range].characters) } == "git status")

        // Backslash escapes
        let escaped = LPMarkdownInline.parse(#"\*literal\* and \_not italic\_"#)
        #expect(escaped == [.text("*literal* and _not italic_")])

        // Unsafe javascript: links do not attach clickable URL
        let unsafeAttr = LPMarkdownInline.attributedString(from: "[click](javascript:alert(1))")
        #expect(unsafeAttr.runs.allSatisfy { $0.link == nil })
    }

    @Test("Parses headings H1-H6, soft-wrap paragraphs, hard breaks, and horizontal rules")
    func parsesHeadingsParagraphsAndRules() {
        let md = """
        # H1 Heading ##
        ###### H6 Heading

        English soft-wrapped
        paragraph line two.

        第一行中文段落，
        第二行无缝衔接。

        Hard break line  
        after two spaces.

        ---
        * * *
        ___
        """

        let blocks = LPMarkdownParser.parse(md)
        #expect(blocks == [
            .heading(level: 1, text: "H1 Heading"),
            .heading(level: 6, text: "H6 Heading"),
            .paragraph(text: "English soft-wrapped paragraph line two."),
            .paragraph(text: "第一行中文段落，第二行无缝衔接。"),
            .paragraph(text: "Hard break line\nafter two spaces."),
            .thematicBreak,
            .thematicBreak,
            .thematicBreak
        ])
    }

    @Test("Parses unordered, ordered, checklist, and nested lists")
    func parsesListsAndChecklists() {
        let md = """
        - Top bullet
          - Nested bullet
            - Deep bullet
          - [x] Done subtask
          - [ ] Open subtask
        1. First ordered
           2. Nested ordered
        3、中文序号列表
        """

        let blocks = LPMarkdownParser.parse(md)
        #expect(blocks.count == 1)
        guard case .list(let items) = blocks[0] else {
            Issue.record("Expected single list block")
            return
        }
        #expect(items.count == 3)
        #expect(items[0].kind == .unordered)
        #expect(items[0].text == "Top bullet")
        #expect(items[0].children.count == 3)
        #expect(items[0].children[0].children.first?.text == "Deep bullet")
        #expect(items[0].children[1].kind == .checklist(checked: true))
        #expect(items[0].children[1].text == "Done subtask")
        #expect(items[0].children[2].kind == .checklist(checked: false))
        #expect(items[0].children[2].text == "Open subtask")
        #expect(items[1].kind == .ordered(1))
        #expect(items[1].children.first?.kind == .ordered(2))
        #expect(items[2].kind == .ordered(3))
        #expect(items[2].text == "中文序号列表")
    }

    @Test("Parses blockquotes (including nested) and fenced code blocks (including streaming unclosed)")
    func parsesBlockquotesAndCodeBlocks() {
        let md = """
        > Outer quote with **bold**
        > > Nested quote
        > - Quoted list item

        ```swift
        let x = 42
        print(x)
        ```

        ```json
        {"streaming": true
        """

        let blocks = LPMarkdownParser.parse(md)
        #expect(blocks.count == 3)

        guard case .blockquote(let inner) = blocks[0] else {
            Issue.record("Expected blockquote")
            return
        }
        #expect(inner.count == 3)
        #expect(inner[0] == .paragraph(text: "Outer quote with **bold**"))
        #expect(inner[1] == .blockquote(blocks: [.paragraph(text: "Nested quote")]))
        #expect(inner[2] == .list(items: [LPMarkdownListItem(kind: .unordered, text: "Quoted list item")]))

        #expect(blocks[1] == .codeBlock(language: "swift", code: "let x = 42\nprint(x)"))
        #expect(blocks[2] == .codeBlock(language: "json", code: "{\"streaming\": true"))
    }

    @Test("Parses GFM tables with alignments, escaped pipes, inline code pipes, and no outer pipes")
    func parsesComplexTables() {
        let md = """
        | 项目 | 对齐 | 数值 |
        |:---|:---:|---:|
        | `a | b` | **居中** | 100 |
        | Escaped \\| Pipe | [文档](https://example.com) | 200 |

        Name | Score
        ---|---:
        Alice | 98
        """

        let blocks = LPMarkdownParser.parse(md)
        #expect(blocks.count == 2)

        guard case .table(let h1, let a1, let r1) = blocks[0] else {
            Issue.record("Expected first table")
            return
        }
        #expect(h1 == ["项目", "对齐", "数值"])
        #expect(a1 == [.leading, .center, .trailing])
        #expect(r1[0] == ["`a | b`", "**居中**", "100"])
        #expect(r1[1] == ["Escaped | Pipe", "[文档](https://example.com)", "200"])

        guard case .table(let h2, let a2, let r2) = blocks[1] else {
            Issue.record("Expected second table without outer pipes")
            return
        }
        #expect(h2 == ["Name", "Score"])
        #expect(a2 == [.leading, .trailing])
        #expect(r2 == [["Alice", "98"]])
    }

    @Test("Handles CRLF line endings and unclosed inline delimiters gracefully during streaming")
    func handlesCRLFAndStreamingEdgeCases() {
        let crlf = "## 标题\r\n\r\n| A | B |\r\n|---|---|\r\n| 1 | 2 |\r\n"
        let blocks = LPMarkdownParser.parse(crlf)
        #expect(blocks.count == 2)
        #expect(blocks[0] == .heading(level: 2, text: "标题"))
        if case .table(let headers, _, let rows) = blocks[1] {
            #expect(headers == ["A", "B"])
            #expect(rows == [["1", "2"]])
        } else {
            Issue.record("Expected table under CRLF")
        }

        // Unclosed markers should never drop text or crash
        let unclosed = LPMarkdownInline.plainText(from: "Streaming **unclosed bold and `unclosed code and [link](https://ex")
        #expect(unclosed == "Streaming **unclosed bold and `unclosed code and [link](https://ex")
    }

    @Test("Respects CommonMark ordered-list interruption rule and CJK URLs / autolinks")
    func handlesParagraphInterruptionAndUnicodeURLs() {
        let wrappedYear = """
        The event starts in
        2026. Details are below.
        """
        #expect(LPMarkdownParser.parse(wrappedYear) == [
            .paragraph(text: "The event starts in 2026. Details are below.")
        ])

        let interruptWithOne = """
        步骤如下：
        1. 打开设置
        2. 保存配置
        """
        let blocks = LPMarkdownParser.parse(interruptWithOne)
        #expect(blocks.count == 2)
        #expect(blocks[0] == .paragraph(text: "步骤如下："))
        if case .list(let items) = blocks[1] {
            #expect(items.count == 2)
            #expect(items[0].kind == .ordered(1))
            #expect(items[1].kind == .ordered(2))
        } else {
            Issue.record("Expected list after paragraph")
        }

        let cjkLinkAttr = LPMarkdownInline.attributedString(
            from: "参考 [拉普拉斯](https://zh.wikipedia.org/wiki/拉普拉斯) 和 <https://laplace.app>",
            accent: LPTheme.brand,
            codeBackground: Color.primary.opacity(0.08),
            textColor: .primary
        )
        let urls = cjkLinkAttr.runs.compactMap(\.link)
        #expect(urls.count == 2)
        #expect(urls[1] == URL(string: "https://laplace.app"))
    }

    @Test("Public SwiftUI view initializers compile cleanly")
    @MainActor
    func verifiesPublicViewInitializers() {
        let v1 = LPMarkdownView("## Hello")
        let v2 = LPMarkdownView(markdown: "**Bold**", fontSize: 16, selectable: false)
        let v3 = LPMarkdownView("Plain", fontSize: 13.5, selectable: true)
        #expect(v1.markdown == "## Hello")
        #expect(v1.fontSize == 13.5)
        #expect(v1.selectable == true)
        #expect(v2.fontSize == 16)
        #expect(v2.selectable == false)
        #expect(v3.markdown == "Plain")
    }
}
