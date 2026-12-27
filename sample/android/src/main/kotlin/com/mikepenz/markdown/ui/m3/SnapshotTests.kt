package com.mikepenz.markdown.ui.m3

import android.content.res.Configuration
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mikepenz.markdown.ui.m3.util.TestMarkdown
import com.mikepenz.markdown.ui.m3.util.TestMarkdownCodeBlock
import com.mikepenz.markdown.ui.m3.util.TestMarkdownTableColumnWidths
import com.mikepenz.markdown.ui.m3.util.TestMarkdownTableInline

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 1750)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 1750, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun DefaultTest() = TestMarkdown(MARKDOWN_DEFAULT)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 1000)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 1000, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun RandomTest() = TestMarkdown(MARKDOWN_RANDOM)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 380)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ListCodeBlockTest() = TestMarkdown(MARKDOWN_LIST_CODE_BLOCK)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 1250)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 1250, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ListTest() = TestMarkdown(MARKDOWN_LIST)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 1500)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun TableTest() = TestMarkdown(MARKDOWN_TABLE)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 1500)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun InlineCodeTest() = TestMarkdown(MARKDOWN_INLINE_CODE)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 800)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun TableInlineContentTest() = TestMarkdown(MARKDOWN_TABLE_INLINE)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 400)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 400, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun TableInlinePlaceholderTest() = TestMarkdownTableInline(MARKDOWN_TABLE_PLACEHOLDER)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 2500)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 2500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun TableColumnWidthTest() = TestMarkdownTableColumnWidths(MARKDOWN_TABLE_COLUMN_WIDTHS)

@Preview(showBackground = true, backgroundColor = Color.WHITE.toLong(), heightDp = 1500)
@Preview(showBackground = true, backgroundColor = Color.BLACK.toLong(), heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun HighlightedCodeTest() = TestMarkdownCodeBlock(MARKDOWN_CODE_BLOCK_TO_HIGHLIGHT)


private val MARKDOWN_DEFAULT = """
# Markdown Playground

---

# This is an H1

## This is an H2

### This is an H3

#### This is an H4

##### This is an H5

###### This is an H6

This is a paragraph with some *italic* and **bold** text\.

This is a paragraph with some `inline code`\.

This is a paragraph with a [link](https://www.jetbrains.com/)\.

This is a code block:
```kotlin
fun main() {
println("Hello, world!")
}
```

> This is a block quote.

This is a divider

---

The above was supposed to be a divider.

~~This is strikethrough with two tildes~~

~This is strikethrough~

This is an ordered list:
1. Item 1
2. Item 2
3. Item 3

This is an unordered list with dashes:
- Item 1
- Item 2
- Item 3

This is an unordered list with asterisks:
* Item 1
* Item 2
* Item 3
""".trimIndent()

private val MARKDOWN_RANDOM = """
# Random

### Getting Started
                
For multiplatform projects specify this single dependency:

```
dependencies {
    implementation("com.mikepenz:multiplatform-markdown-renderer:{version}")
}
```

You can find more information on [GitHub](https://github.com/mikepenz/multiplatform-markdown-renderer). More Text after this.

![Image](https://avatars.githubusercontent.com/u/1476232?v=4)

There are many more things which can be experimented with like, inline `code`. 

Title 1
======

Title 2
------
              
[https://mikepenz.dev](https://mikepenz.dev)  
[https://github.com/mikepenz](https://github.com/mikepenz)  
[Mike Penz's Blog](https://blog.mikepenz.dev/)  
<https://blog.mikepenz.dev/>  
""".trimIndent()


private val MARKDOWN_LIST_CODE_BLOCK = """
- Main item
  - Subitem 1
  - Subitem 2
    - Sub-subitem 1
    ```
    Some code
    
    
    And some more
    ```
    - Sub-subitem 2
  - Subitem 3
""".trimIndent()

private val MARKDOWN_TABLE = """
// simple table
    
| First Header  | Second Header |
| ------------- | ------------- |
| Content Cell  | Content Cell  |
| Content Cell  | Content Cell  |

// simple table with long rows

| Command | Description |
| --- | --- |
| git status | List all new or modified files |
| git diff | Show file differences that haven't been staged |

//  formatting table content

| Command | Description |
| --- | --- |
| `git status` | List all *new or modified* files |
| `git diff` | Show file differences that **haven't been** staged |

// alignment - not supported as of yet

| Left-aligned | Center-aligned | Right-aligned |
| :---         |     :---:      |          ---: |
| git status   | git status     | git status    |
| git diff     | git diff       | git diff      |

// special content

| Name     | Character |
| ---      | ---       |
| Backtick | `         |
| Pipe     | \|        |

// incorrect columns

| abc | def |
| --- | --- |
| bar |
| bar | baz | boo |

// different cell lengths

| Header 1 | Header 2 |
|----------|----------|
| Longer text | Ab  |
| Lorem   | CD 45   |
| Ipsum dd   | EF 67   |

""".trimIndent()

private val MARKDOWN_TABLE_COLUMN_WIDTHS = """
| Card | Points | When drawn |
|------|--------|------------|
| Joker | — | 0 |
| 7–8 | Check your state | Face value |
| Jack / Queen | Swap one card unseen | 10 |
| Black King | Look at 1 of yours + 1 of theirs, then swap 1 card | 10 |
""".trimIndent()

private val MARKDOWN_TABLE_INLINE = """
// inline content support inside table cells (GFM spec)

| Feature | Example |
| --- | --- |
| bold | **bold** text |
| italic (asterisk) | *italic* text |
| italic (underscore) | _italic_ text |
| strikethrough | ~~strike~~ here |
| inline code | `val x = 1` |
| inline link | [JetBrains](https://www.jetbrains.com/) |
| autolink | <https://mikepenz.dev> |
| GFM autolink | https://github.com |
| escaped pipe | a \| b |
| mixed | **bold** and `code` and [link](https://x) |

""".trimIndent()

private val MARKDOWN_TABLE_PLACEHOLDER = """
// inline-content placeholder inside table cells (issue #511)

Outside table: ⦃check⦄ Complete

| Feature | Status |
| --- | --- |
| **Headers** | ⦃check⦄ Complete |
| **Links** | ⦃check⦄ Complete |
| **Bold/Italic** | ⦃check⦄ Complete |
| **Tables** | ⦃check⦄ Complete |

""".trimIndent()

private val MARKDOWN_LIST = """
// unordered list

- George Washington
- John Adams
- Thomas Jefferson

// mixed unordered list (not properly supported by markdown lib)

- George Washington
* John Adams
+ Thomas Jefferson

// ordered list

1. James Madison
2. James Monroe
3. John Quincy Adams

// nested list

1. First list item
   - First nested list item
     - Second nested list item

// deep nested un-ordered list

* 1
* **Bold**: 2
  * 3
  * **Bold**: 4
      * 5
      * **Bold**: 6
      * 7
  * 8
* **Bold**: 9
""".trimIndent()

private val MARKDOWN_INLINE_CODE = """
* Emphasis (`*`, `_`)
* It will be displayed as: Emphasis ( * , * )

* Strong emphasis (`**`, `__`)

It will be displayed as: Strong emphasis ( ** , ** )

* Strike-through (`~~`)
""".trimIndent()

private val MARKDOWN_CODE_BLOCK_TO_HIGHLIGHT = $$"""
```kotlin
fun greet(name: String): String {
    return "Hello, $name"
}
```
"""