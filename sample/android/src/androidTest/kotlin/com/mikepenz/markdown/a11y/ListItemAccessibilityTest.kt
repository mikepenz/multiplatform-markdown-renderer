package com.mikepenz.markdown.a11y

import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsNode
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mikepenz.markdown.m3.Markdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented accessibility tests for list items (#668).
 *
 * The JVM tests in `MarkdownA11yTest` assert on Compose's semantics tree. TalkBack never sees that tree: it reads the
 * [AccessibilityNodeInfo]s Compose derives from it. These tests ask the host view's `AccessibilityNodeProvider` for
 * exactly those nodes, so they check what a screen reader is actually handed: the stop's text, its link spans, its
 * collection info and its checkable state.
 */
@RunWith(AndroidJUnit4::class)
class ListItemAccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(markdown: String) {
        // Accessibility Test Framework checks (labels, touch targets, contrast, ...) run before each UI action.
        rule.enableAccessibilityChecks()
        rule.setContent { MaterialTheme { Surface { Column { Markdown(markdown) } } } }
        rule.waitForIdle()
    }

    /** Runs the Accessibility Test Framework checks over everything shown. They otherwise only run before actions. */
    private fun runAccessibilityChecks(awaitText: String) {
        awaitText(awaitText)
        rule.onRoot().tryPerformAccessibilityChecks()
    }

    /**
     * One screen-reader stop as TalkBack sees it. Compose does not put a merged item's text on the item itself: the
     * item is a focusable container and its non-focusable descendants carry the text, the link spans and the state.
     * TalkBack speaks that container by reading those descendants, so [spoken], [links] and [descendants] aggregate
     * them the same way. A focusable descendant is a stop of its own and is not part of this one.
     */
    private class Stop(
        val info: AccessibilityNodeInfo,
        val spoken: String,
        val links: List<String>,
        val descendants: List<AccessibilityNodeInfo>,
    ) {
        val all: List<AccessibilityNodeInfo> get() = listOf(info) + descendants
    }

    private fun stopWith(needle: String): Stop {
        awaitText(needle)
        return stopFor(rule.onNodeWithText(needle, substring = true).fetchSemanticsNode())
    }

    private fun stopFor(merged: SemanticsNode): Stop {
        val unmerged = findById(rule.onRoot(useUnmergedTree = true).fetchSemanticsNode(), merged.id) ?: merged
        val info = infoFor(unmerged)
        val parts = mutableListOf<String>()
        val links = mutableListOf<String>()
        val descendants = mutableListOf<AccessibilityNodeInfo>()

        fun read(i: AccessibilityNodeInfo) {
            (i.text ?: i.contentDescription)?.toString()?.takeIf { it.isNotBlank() }?.let { parts += it }
            i.stateDescription?.toString()?.takeIf { it.isNotBlank() }?.let { parts += it }
            links += i.linkTexts()
        }
        read(info)
        fun walkDown(n: SemanticsNode) {
            n.children.forEach { c ->
                val ci = infoFor(c)
                if (ci.isScreenReaderFocusable) return@forEach // a stop of its own, e.g. a nested list's item
                descendants += ci
                read(ci)
                walkDown(c)
            }
        }
        walkDown(unmerged)
        return Stop(info, parts.joinToString(" "), links, descendants)
    }

    private fun findById(n: SemanticsNode, id: Int): SemanticsNode? =
        if (n.id == id) n else n.children.firstNotNullOfOrNull { findById(it, id) }

    /** Every stop of the merged tree. */
    private fun allStops(): List<Stop> {
        val out = mutableListOf<Stop>()
        fun walk(n: SemanticsNode) {
            runCatching { stopFor(n) }.getOrNull()?.let { out += it }
            n.children.forEach { walk(it) }
        }
        walk(rule.onRoot().fetchSemanticsNode())
        return out
    }

    /** Waits for the content: `Markdown` parses off the main thread, which the test clock does not track. */
    private fun awaitText(needle: String) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodes(hasText(needle, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** The provider must be called on the main thread, like TalkBack does. */
    private fun infoFor(node: SemanticsNode): AccessibilityNodeInfo {
        var info: AccessibilityNodeInfo? = null
        rule.runOnUiThread {
            val provider = composeView().accessibilityNodeProvider
                ?: error("The Compose host view exposes no AccessibilityNodeProvider")
            info = provider.createAccessibilityNodeInfo(node.id)
        }
        return info ?: error("No AccessibilityNodeInfo for semantics node ${node.id}")
    }

    private fun composeView(): View {
        fun find(v: View): View? {
            if (v.javaClass.name.endsWith("AndroidComposeView")) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
            return null
        }
        return find(rule.activity.window.decorView) ?: error("No AndroidComposeView in the view hierarchy")
    }

    /**
     * The text of every link TalkBack can activate on this node. Compose exposes a `LinkAnnotation` as an
     * accessibility `ClickableSpan` over the link's text (not a `URLSpan`), which is what lists it in TalkBack's links.
     */
    private fun AccessibilityNodeInfo.linkTexts(): List<String> {
        val text = text as? Spanned ?: return emptyList()
        return text.getSpans(0, text.length, ClickableSpan::class.java)
            .map { text.subSequence(text.getSpanStart(it), text.getSpanEnd(it)).toString() }
    }

    @Test
    fun bullet_item_is_one_stop_read_with_its_bullet() {
        show("- Dogs on leash\n- Pack out what you pack in")
        val stop = stopWith("Dogs on leash")

        assertTrue("The bullet must be read with the item, was '${stop.spoken}'", stop.spoken.contains("•"))
        assertTrue(
            "No stop may hold the bullet alone",
            allStops().none { it.spoken.trim() == "•" }
        )
    }

    @Test
    fun ordered_item_is_read_with_its_number() {
        show("3. Third\n4. Fourth")
        assertTrue(stopWith("Third").spoken.contains("3."))
    }

    @Test
    fun linked_item_keeps_its_link_as_a_clickable_span() {
        show("- See [the trail map](https://example.com/map) first")
        val stop = stopWith("the trail map")

        assertTrue("The bullet must be read with the item", stop.spoken.contains("•"))
        assertEquals(
            "The link must stay reachable for TalkBack (#487) — a ClickableSpan on the item's text",
            listOf("the trail map"), stop.links
        )
    }

    @Test
    fun items_report_collection_item_info_and_list_reports_collection_info() {
        show("- One\n- Two\n- Three")
        val second = stopWith("Two")

        val itemInfo = second.info.collectionItemInfo
        assertNotNull("The item must report its position", itemInfo)
        assertEquals(1, itemInfo!!.rowIndex)
        assertTrue(
            "Some node must report the list's item count",
            allStops().any { it.all.any { i -> i.collectionInfo?.rowCount == 3 } }
        )
    }

    @Test
    fun nested_parent_item_does_not_report_the_nested_lists_collection_info() {
        show("- Parent\n    - Child")
        val parent = stopWith("Parent")

        assertNotNull("The parent still reports its own position", parent.info.collectionItemInfo)
        assertNull("The nested list's CollectionInfo must not leak into the parent's stop", parent.info.collectionInfo)
        assertTrue("The child is its own stop", !stopWith("Child").spoken.contains("Parent"))
        assertTrue("The parent must not read its nested list", !parent.spoken.contains("Child"))
    }

    @Test
    fun task_item_reads_its_checkbox_state() {
        show("- [ ] Pack water\n- [x] Charge phone")

        val open = stopWith("Pack water")
        val done = stopWith("Charge phone")
        assertTrue("Open task must read its state, was '${open.spoken}'", open.spoken.contains("Unchecked"))
        assertTrue("Done task must read its state, was '${done.spoken}'", done.spoken.contains("Checked"))
        assertTrue(
            "The task must still be announced as a checkbox",
            open.all.any { it.isCheckable || it.className == "android.widget.CheckBox" }
        )
    }

    @Test
    fun task_item_with_a_link_keeps_state_and_link() {
        show("- [ ] Read [the docs](https://example.com/docs)")
        val stop = stopWith("the docs")

        assertTrue("State must be read, was '${stop.spoken}'", stop.spoken.contains("Unchecked"))
        assertEquals(listOf("the docs"), stop.links)
    }

    @Test
    fun link_in_a_blockquote_inside_an_item_stays_reachable() {
        show("- Rules\n\n  > Read [the policy](https://example.com/policy) first")
        assertEquals(listOf("the policy"), stopWith("the policy").links)
    }

    @Test
    fun links_in_a_table_inside_an_item_stay_reachable() {
        show(
            """
            - Contacts

              | Name | Site |
              |------|------|
              | Park | [Park](https://example.com/park) |
              | Trail | [Trail](https://example.com/trail) |
            """.trimIndent()
        )
        awaitText("Trail")
        val links = allStops().flatMap { it.links }.toSet()
        assertEquals(setOf("Park", "Trail"), links)
    }

    /**
     * Accessibility Test Framework over a document with every list shape. It checks each element on its own (labels,
     * touch targets, contrast, duplicate clickable bounds), so it cannot see a split stop; it is a safety net.
     */
    @Test
    fun accessibility_checks_pass_for_every_list_shape() {
        show(
            """
            - One
            - See [the trail map](https://example.com/map) first
            - [ ] Pack water
            - [x] Charge phone

            3. Third
            4. Fourth

            - Parent
                - Child
            """.trimIndent()
        )
        runAccessibilityChecks(awaitText = "Child")
    }

    /** Proves the checks are live: a clickable box with nothing to read must fail them, or a pass above means nothing. */
    @Test
    fun accessibility_checks_are_live() {
        rule.enableAccessibilityChecks()
        rule.setContent {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier
                    .size(48.dp)
                    .clickable { }
            )
        }
        val failed = runCatching { rule.onRoot().tryPerformAccessibilityChecks() }.isFailure
        assertTrue("A clickable element with no label must fail the accessibility checks", failed)
    }
}
