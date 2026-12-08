package com.laplace.ui.patterns

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaPlaceMarkdownTest {

    @Test
    fun parsesScheduleSummaryWithCjkBoldAndGfmTable() {
        val sample = """
            ## 当前日历 | 2026 年 12 月

            今天是 **12 月 6 日，星期日**。当前有 **3 个可见日历本**：默认日历、公共节假日·法定调休、团队里程碑·周会。

            ### 默认日历：每日计划

            以下 4 项日程自 12 月 1 日起每天重复，今天也适用。

            | 时间 | 日程 |
            |---|---|
            | 09:00-09:30 | 晨间整理、阅读、早餐 |
            | 09:30-10:00 | 通勤准备、出发 |
            | 10:00-11:30 | 晨间慢跑 |
            | 14:00-16:00 | 方案评审（可与文档互换） |
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(sample)
        assertEquals(5, blocks.size)

        val h2 = blocks[0] as LaPlaceMarkdownBlock.Heading
        assertEquals(2, h2.level)
        assertEquals("当前日历 | 2026 年 12 月", h2.text)

        val p1 = blocks[1] as LaPlaceMarkdownBlock.Paragraph
        assertEquals(
            listOf(
                LaPlaceInlineSpan.Text("今天是 "),
                LaPlaceInlineSpan.Bold(listOf(LaPlaceInlineSpan.Text("12 月 6 日，星期日"))),
                LaPlaceInlineSpan.Text("。当前有 "),
                LaPlaceInlineSpan.Bold(listOf(LaPlaceInlineSpan.Text("3 个可见日历本"))),
                LaPlaceInlineSpan.Text("：默认日历、公共节假日·法定调休、团队里程碑·周会。")
            ),
            p1.spans
        )
        assertFalse(p1.spans.toPlainText().contains("*"))

        val h3 = blocks[2] as LaPlaceMarkdownBlock.Heading
        assertEquals(3, h3.level)
        assertEquals("默认日历：每日计划", h3.text)

        val p2 = blocks[3] as LaPlaceMarkdownBlock.Paragraph
        assertEquals("以下 4 项日程自 12 月 1 日起每天重复，今天也适用。", p2.text)

        val table = blocks[4] as LaPlaceMarkdownBlock.Table
        assertEquals(listOf("时间", "日程"), table.headers)
        assertEquals(listOf(LaPlaceMarkdownAlignment.START, LaPlaceMarkdownAlignment.START), table.alignments)
        assertEquals(4, table.rows.size)
        assertEquals(listOf("09:00-09:30", "晨间整理、阅读、早餐"), table.rows[0])
        assertEquals(listOf("14:00-16:00", "方案评审（可与文档互换）"), table.rows[3])
    }

    @Test
    fun parsesCjkPunctuationDirectlyAdjacentToBoldWithoutLeftoverAsterisks() {
        val cases = listOf(
            "今天**「重要」**提示" to "今天「重要」提示",
            "**重要！**接下来" to "重要！接下来",
            "（**加粗内容**）" to "（加粗内容）",
            "第**1**条、第**2**条" to "第1条、第2条",
            "这是__重点__。" to "这是重点。"
        )

        for ((raw, expectedPlain) in cases) {
            val spans = parseLaPlaceInlineMarkdown(raw)
            assertEquals("Failed for input: $raw", expectedPlain, spans.toPlainText())
            assertTrue("Expected at least one Bold span for: $raw", spans.any { it is LaPlaceInlineSpan.Bold })
        }
    }

    @Test
    fun preservesSnakeCaseIdentifiersWhileParsingBoundaryUnderscores() {
        assertEquals(
            listOf(LaPlaceInlineSpan.Text("call foo_bar_baz and manage_calendar_v2 or foo__bar__baz")),
            parseLaPlaceInlineMarkdown("call foo_bar_baz and manage_calendar_v2 or foo__bar__baz")
        )

        assertEquals(
            listOf(
                LaPlaceInlineSpan.Text("hello "),
                LaPlaceInlineSpan.Italic(listOf(LaPlaceInlineSpan.Text("world"))),
                LaPlaceInlineSpan.Text(" and "),
                LaPlaceInlineSpan.Bold(listOf(LaPlaceInlineSpan.Text("strong"))),
                LaPlaceInlineSpan.Text("!")
            ),
            parseLaPlaceInlineMarkdown("hello _world_ and __strong__!")
        )

        assertEquals(
            listOf(LaPlaceInlineSpan.Italic(listOf(LaPlaceInlineSpan.Text("foo_bar")))),
            parseLaPlaceInlineMarkdown("_foo_bar_")
        )
    }

    @Test
    fun parsesNestedInlineStylesCodeLinksAndEscapes() {
        // Bold italic
        assertEquals(
            listOf(LaPlaceInlineSpan.BoldItalic(listOf(LaPlaceInlineSpan.Text("重点")))),
            parseLaPlaceInlineMarkdown("***重点***")
        )

        // Bold containing italic at end (***)
        assertEquals(
            listOf(
                LaPlaceInlineSpan.Bold(
                    listOf(
                        LaPlaceInlineSpan.Text("bold and "),
                        LaPlaceInlineSpan.Italic(listOf(LaPlaceInlineSpan.Text("italic")))
                    )
                )
            ),
            parseLaPlaceInlineMarkdown("**bold and *italic***")
        )

        // Italic containing bold at end (***)
        assertEquals(
            listOf(
                LaPlaceInlineSpan.Italic(
                    listOf(
                        LaPlaceInlineSpan.Text("italic and "),
                        LaPlaceInlineSpan.Bold(listOf(LaPlaceInlineSpan.Text("bold")))
                    )
                )
            ),
            parseLaPlaceInlineMarkdown("*italic and **bold***")
        )

        // Bold containing inline code with asterisks inside code
        assertEquals(
            listOf(
                LaPlaceInlineSpan.Bold(
                    listOf(
                        LaPlaceInlineSpan.Text("run "),
                        LaPlaceInlineSpan.Code("a**b"),
                        LaPlaceInlineSpan.Text(" now")
                    )
                )
            ),
            parseLaPlaceInlineMarkdown("**run `a**b` now**")
        )

        // Strikethrough + Link with balanced parens + nested bold label
        assertEquals(
            listOf(
                LaPlaceInlineSpan.Strikethrough(listOf(LaPlaceInlineSpan.Text("旧方案"))),
                LaPlaceInlineSpan.Text(" "),
                LaPlaceInlineSpan.Link(
                    label = listOf(LaPlaceInlineSpan.Bold(listOf(LaPlaceInlineSpan.Text("文档")))),
                    url = "https://en.wikipedia.org/wiki/Markdown_(markup)"
                )
            ),
            parseLaPlaceInlineMarkdown("~~旧方案~~ [**文档**](https://en.wikipedia.org/wiki/Markdown_(markup) \"title\")")
        )

        // Math spaces & backslash escapes do not trigger emphasis
        assertEquals(
            listOf(LaPlaceInlineSpan.Text("2 * 3 * 4 = 24 and *literal*")),
            parseLaPlaceInlineMarkdown("""2 * 3 * 4 = 24 and \*literal\*""")
        )

        // Bare URL stops before CJK punctuation
        assertEquals(
            listOf(
                LaPlaceInlineSpan.Text("详见（"),
                LaPlaceInlineSpan.Link(
                    label = listOf(LaPlaceInlineSpan.Text("https://example.com/a_b")),
                    url = "https://example.com/a_b"
                ),
                LaPlaceInlineSpan.Text("）。")
            ),
            parseLaPlaceInlineMarkdown("详见（https://example.com/a_b）。")
        )
    }

    @Test
    fun parsesAllHeadingLevelsAndDoesNotBreakHashtagParagraphs() {
        val md = """
            # H1
            ## C#
            ### H3 ###
            ###### H6

            #hashtag is not a heading
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(md)
        assertEquals(5, blocks.size)
        assertEquals(1, (blocks[0] as LaPlaceMarkdownBlock.Heading).level)
        assertEquals("C#", (blocks[1] as LaPlaceMarkdownBlock.Heading).text)
        assertEquals("H3", (blocks[2] as LaPlaceMarkdownBlock.Heading).text)
        assertEquals(6, (blocks[3] as LaPlaceMarkdownBlock.Heading).level)
        assertEquals("#hashtag is not a heading", (blocks[4] as LaPlaceMarkdownBlock.Paragraph).text)
    }

    @Test
    fun mergesSoftWrappedParagraphsAndPreservesHardBreaks() {
        val md = """
            First line
            second line

            中文第一行
            中文第二行

            Hard break  
            next line\
            third line
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(md)
        assertEquals(3, blocks.size)
        assertEquals("First line second line", (blocks[0] as LaPlaceMarkdownBlock.Paragraph).text)
        assertEquals("中文第一行中文第二行", (blocks[1] as LaPlaceMarkdownBlock.Paragraph).text)
        assertEquals("Hard break\nnext line\nthird line", (blocks[2] as LaPlaceMarkdownBlock.Paragraph).text)
    }

    @Test
    fun parsesUnorderedOrderedChecklistAndNestedLists() {
        val md = """
            - Parent item
              - Child 1
                - Grandchild
              - Child 2
            - [ ] Unchecked task
            - [x] Checked **task**
            1. First ordered
               continuation line
            2) Second ordered
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(md)
        assertEquals(1, blocks.size)
        val list = blocks[0] as LaPlaceMarkdownBlock.ListBlock
        assertEquals(8, list.items.size)

        assertEquals(0, list.items[0].indentLevel)
        assertEquals(1, list.items[1].indentLevel)
        assertEquals(2, list.items[2].indentLevel)
        assertEquals(1, list.items[3].indentLevel)

        assertEquals(false, list.items[4].checked)
        assertEquals("Unchecked task", list.items[4].text)

        assertEquals(true, list.items[5].checked)
        assertEquals("Checked task", list.items[5].spans.toPlainText())

        assertTrue(list.items[6].ordered)
        assertEquals("1.", list.items[6].marker)
        assertEquals("First ordered continuation line", list.items[6].text)

        assertTrue(list.items[7].ordered)
        assertEquals("2)", list.items[7].marker)
        assertNull(list.items[7].checked)
    }

    @Test
    fun parsesBlockquotesCodeFencesAndHorizontalRules() {
        val md = """
            > First quote paragraph
            >
            > - Quoted item

            ---

            * * *

            ```kotlin
            val x = 1
            ```

            ````markdown
            ```
            nested
            ```
            ````
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(md)
        assertEquals(5, blocks.size)

        val quote = blocks[0] as LaPlaceMarkdownBlock.Blockquote
        assertEquals(2, quote.blocks.size)
        assertTrue(quote.blocks[0] is LaPlaceMarkdownBlock.Paragraph)
        assertTrue(quote.blocks[1] is LaPlaceMarkdownBlock.ListBlock)

        assertEquals(LaPlaceMarkdownBlock.HorizontalRule, blocks[1])
        assertEquals(LaPlaceMarkdownBlock.HorizontalRule, blocks[2])

        val ktCode = blocks[3] as LaPlaceMarkdownBlock.CodeBlock
        assertEquals("kotlin", ktCode.language)
        assertEquals("val x = 1", ktCode.code)

        val mdCode = blocks[4] as LaPlaceMarkdownBlock.CodeBlock
        assertEquals("markdown", mdCode.language)
        assertEquals("```\nnested\n```", mdCode.code)
    }

    @Test
    fun parsesTablesWithoutOuterPipesWithAlignmentsInlineSpansAndEscapedPipes() {
        val md = """
            **名称** | 说明 | 数量
            :--- | :---: | ---:
            `a | b` | 包含 \| 管道与 **粗体** | 42
            缺少最后一列 | 仅两列
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(md)
        assertEquals(1, blocks.size)
        val table = blocks[0] as LaPlaceMarkdownBlock.Table
        assertEquals(
            listOf(
                LaPlaceMarkdownAlignment.START,
                LaPlaceMarkdownAlignment.CENTER,
                LaPlaceMarkdownAlignment.END
            ),
            table.alignments
        )
        assertTrue(table.headerSpans[0].first() is LaPlaceInlineSpan.Bold)
        assertEquals("名称", table.headerSpans[0].toPlainText())

        assertEquals(2, table.rows.size)
        assertEquals(listOf("`a | b`", "包含 | 管道与 **粗体**", "42"), table.rows[0])
        assertTrue(table.rowSpans[0][0].first() is LaPlaceInlineSpan.Code)
        assertEquals("a | b", table.rowSpans[0][0].toPlainText())
        assertEquals("包含 | 管道与 粗体", table.rowSpans[0][1].toPlainText())

        // Short row padded to column count
        assertEquals(listOf("缺少最后一列", "仅两列", ""), table.rows[1])
    }

    @Test
    fun tableColumnLayoutFitsNarrowTablesAndScrollsWideTables() {
        val narrow = parseLaPlaceMarkdown(
            """
            | 时间 | 日程 |
            |---|---|
            | 09:00-09:30 | 晨间整理、阅读、早餐 |
            """.trimIndent()
        ).first() as LaPlaceMarkdownBlock.Table

        val narrowLayout = computeLaPlaceTableColumnLayout(
            headerSpans = narrow.headerSpans,
            rowSpans = narrow.rowSpans,
            availableWidthDp = 340f
        )
        assertFalse(narrowLayout.needsHorizontalScroll)
        assertEquals(340f, narrowLayout.totalWidthDp, 0.5f)
        assertTrue("Time column should fit 09:00-09:30 on one line", narrowLayout.columnWidthsDp[0] >= 100f)
        assertTrue("Schedule column should take majority of card width", narrowLayout.columnWidthsDp[1] > narrowLayout.columnWidthsDp[0])

        val wide = parseLaPlaceMarkdown(
            """
            | 日期 | 时间 | 日历 | 标题 | 地点 | 备注 |
            |---|---|---|---|---|---|
            | 2026-12-06 | 09:00-09:30 | 默认日历 | 项目周会与复盘 | 会议室 | 每周重复 |
            """.trimIndent()
        ).first() as LaPlaceMarkdownBlock.Table

        val widePhoneLayout = computeLaPlaceTableColumnLayout(
            headerSpans = wide.headerSpans,
            rowSpans = wide.rowSpans,
            availableWidthDp = 340f
        )
        assertTrue(widePhoneLayout.needsHorizontalScroll)
        assertTrue(widePhoneLayout.totalWidthDp > 340f)
        assertEquals(6, widePhoneLayout.columnWidthsDp.size)

        val wideTabletLayout = computeLaPlaceTableColumnLayout(
            headerSpans = wide.headerSpans,
            rowSpans = wide.rowSpans,
            availableWidthDp = 900f
        )
        assertFalse(wideTabletLayout.needsHorizontalScroll)
        assertEquals(900f, wideTabletLayout.totalWidthDp, 0.5f)
    }

    @Test
    fun handlesStreamingUnclosedFenceAndUnclosedDelimitersGracefully() {
        val partial = """
            正在生成 **未闭合加粗 与 `未闭合代码

            ```python
            def greet():
                return "hi"
        """.trimIndent()

        val blocks = parseLaPlaceMarkdown(partial)
        assertEquals(2, blocks.size)
        val p = blocks[0] as LaPlaceMarkdownBlock.Paragraph
        assertEquals("正在生成 **未闭合加粗 与 `未闭合代码", p.spans.toPlainText())

        val code = blocks[1] as LaPlaceMarkdownBlock.CodeBlock
        assertEquals("python", code.language)
        assertEquals("def greet():\n    return \"hi\"", code.code)
    }
}
