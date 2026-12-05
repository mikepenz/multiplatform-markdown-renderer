package com.mikepenz.markdown.a11y

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.UiAutomation
import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mikepenz.markdown.m3.Markdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Counts the screen-reader stops of rendered markdown, the thing #668 is about ("Bullet", then the item, on the next
 * swipe).
 *
 * Unlike `ListItemAccessibilityTest`, which asks the Compose view for its nodes, this reads the window through
 * [UiAutomation], the accessibility-service connection a screen reader uses. It then lists the nodes in traversal order
 * that a screen reader would focus, and moves accessibility focus onto each with `ACTION_ACCESSIBILITY_FOCUS`.
 *
 * Which nodes are stops follows TalkBack's rule of thumb, not its code: a node flagged screen-reader focusable is a
 * stop; otherwise a node with text is a stop unless a focusable ancestor already covers it. Treat the stop list as an
 * approximation of a swipe-through, and confirm the wording with TalkBack itself.
 */
@RunWith(AndroidJUnit4::class)
class ListItemFocusTraversalTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /**
     * Android only grants accessibility focus while touch exploration is on, which is what TalkBack switches on. Ask
     * for it on the automation connection so `ACTION_ACCESSIBILITY_FOCUS` behaves as it does with TalkBack running.
     */
    private val automation: UiAutomation by lazy {
        InstrumentationRegistry.getInstrumentation().uiAutomation.also { ui ->
            ui.serviceInfo = ui.serviceInfo.apply {
                flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE
            }
        }
    }

    private class FocusStop(val node: AccessibilityNodeInfo, val spoken: String, val links: List<String>) {
        override fun toString() = "'$spoken'"
    }

    private fun show(markdown: String, awaitText: String) {
        rule.setContent { MaterialTheme { Surface { Column { Markdown(markdown) } } } }
        rule.waitUntil(timeoutMillis = 10_000) { stops().any { it.spoken.contains(awaitText) } }
    }

    /** The stops of the active window, in the order a screen reader swipes through them. */
    private fun stops(): List<FocusStop> {
        val root = automation.rootInActiveWindow ?: return emptyList()
        val out = mutableListOf<FocusStop>()

        fun spokenOf(n: AccessibilityNodeInfo, links: MutableList<String>): String {
            val parts = mutableListOf<String>()
            (n.text ?: n.contentDescription)?.let { t ->
                if (t.isNotBlank()) parts += t.toString()
                (t as? Spanned)?.let { sp ->
                    sp.getSpans(0, sp.length, ClickableSpan::class.java)
                        .forEach { links += sp.subSequence(sp.getSpanStart(it), sp.getSpanEnd(it)).toString() }
                }
            }
            n.stateDescription?.takeIf { it.isNotBlank() }?.let { parts += it.toString() }
            for (i in 0 until n.childCount) {
                val c = n.getChild(i) ?: continue
                if (!c.isScreenReaderFocusable) parts += spokenOf(c, links)
            }
            return parts.filter { it.isNotBlank() }.joinToString(" ")
        }

        fun visit(n: AccessibilityNodeInfo, coveredByFocusableAncestor: Boolean) {
            if (!n.isVisibleToUser) return
            val links = mutableListOf<String>()
            val hasOwnText = !n.text.isNullOrBlank() || !n.contentDescription.isNullOrBlank()
            val isStop = n.isScreenReaderFocusable || (hasOwnText && !coveredByFocusableAncestor)
            if (isStop) {
                val spoken = spokenOf(n, links)
                if (spoken.isNotBlank()) out += FocusStop(n, spoken, links)
            }
            val covered = coveredByFocusableAncestor || n.isScreenReaderFocusable
            for (i in 0 until n.childCount) n.getChild(i)?.let { visit(it, covered) }
        }
        visit(root, false)
        return out
    }

    /** Every stop must take accessibility focus, as it does when TalkBack lands on it. */
    private fun assertEachStopTakesFocus(stops: List<FocusStop>) {
        val results = stops.map { it.spoken to it.node.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS) }
        assertTrue("A screen reader must be able to focus every stop: $results", results.all { it.second })
    }

    @Test
    fun each_bullet_item_takes_exactly_one_swipe() {
        show("Intro\n\n- One\n- Two\n- Three", awaitText = "Three")
        val stops = stops()

        assertEquals("One swipe for the paragraph and one per item: $stops", 4, stops.size)
        assertTrue(stops[0].spoken.startsWith("Intro"))
        listOf("One", "Two", "Three").forEachIndexed { i, text ->
            val spoken = stops[i + 1].spoken
            assertTrue("Item ${i + 1} must read its bullet and its text in one stop, was '$spoken'", spoken.contains("•") && spoken.contains(text))
        }
        assertEachStopTakesFocus(stops)
    }

    @Test
    fun ordered_list_takes_one_swipe_per_item_with_its_number() {
        show("3. Third\n4. Fourth", awaitText = "Fourth")
        val stops = stops()

        assertEquals(stops.toString(), 2, stops.size)
        assertTrue(stops[0].spoken.contains("3.") && stops[0].spoken.contains("Third"))
        assertTrue(stops[1].spoken.contains("4.") && stops[1].spoken.contains("Fourth"))
    }

    @Test
    fun item_with_a_link_is_one_swipe_and_keeps_the_link() {
        show("- See [the trail map](https://example.com/map) first\n- Plain", awaitText = "Plain")
        val stops = stops()

        assertEquals(stops.toString(), 2, stops.size)
        assertTrue(stops[0].spoken.contains("•") && stops[0].spoken.contains("the trail map"))
        assertEquals(listOf("the trail map"), stops[0].links)
    }

    @Test
    fun nested_list_adds_one_swipe_per_nested_item() {
        show("- Parent\n    - Child\n- Sibling", awaitText = "Sibling")
        val stops = stops()

        assertEquals("Parent, Child and Sibling, one swipe each: $stops", 3, stops.size)
        assertTrue("The parent must not read its nested list", !stops[0].spoken.contains("Child"))
        assertTrue(stops[1].spoken.contains("Child"))
    }

    @Test
    fun task_list_takes_one_swipe_per_task_and_reads_its_state() {
        show("- [ ] Pack water\n- [x] Charge phone", awaitText = "Charge phone")
        val stops = stops()

        assertEquals(stops.toString(), 2, stops.size)
        assertTrue(stops[0].spoken.contains("Pack water") && stops[0].spoken.contains("Unchecked"))
        assertTrue(stops[1].spoken.contains("Charge phone") && stops[1].spoken.contains("Checked"))
    }
}
