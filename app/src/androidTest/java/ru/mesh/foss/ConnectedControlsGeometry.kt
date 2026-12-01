package ru.mesh.foss

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import kotlin.math.abs

/** Uses the laid-out lines of the actual label, including text that wraps on a narrow phone. */
internal fun ComposeContentTestRule.assertConnectedControls(
    screen: String,
    rows: List<List<Pair<String, String>>>,
    expectMultiline: Boolean = false
) {
    val viewport = onNodeWithTag("screen-$screen").fetchSemanticsNode().boundsInRoot
    val minimum = with(density) { 48.dp.toPx() }
    val gap = with(density) { 2.dp.toPx() }
    val centerTolerance = with(density) { 2.dp.toPx() }
    val bounds = rows.map { row ->
        row.map { (tag, label) ->
            val button = onNodeWithTag(tag).assertIsDisplayed().assertHasClickAction().fetchSemanticsNode()
            val box = button.boundsInRoot
            assertTrue("$tag has a clipped or undersized button: $box", box.width >= minimum - 1 &&
                box.height >= minimum - 1 && abs(box.width - button.size.width) <= 1 &&
                abs(box.height - button.size.height) <= 1 && box.left >= viewport.left - 1 &&
                box.right <= viewport.right + 1 && box.top >= viewport.top - 1 && box.bottom <= viewport.bottom + 1)

            val text = onNode(hasText(label) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            val origin = text.fetchSemanticsNode().boundsInRoot
            val layouts = mutableListOf<TextLayoutResult>()
            text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }
            val layout = layouts.single()
            assertTrue("$tag truncates its label: box=$box, text=$origin, measured=${layout.size}, " +
                "paragraphHeight=${layout.multiParagraph.height}, widthOverflow=${layout.didOverflowWidth}, " +
                "heightOverflow=${layout.didOverflowHeight}, lines=${layout.lineCount}",
                !layout.hasVisualOverflow && layout.lineCount > 0)
            if (expectMultiline) assertTrue("$tag did not wrap at double font scale", layout.lineCount > 1)
            for (line in 0 until layout.lineCount) {
                val left = origin.left + layout.getLineLeft(line)
                val right = origin.left + layout.getLineRight(line)
                assertTrue("$tag clips line $line", !layout.isLineEllipsized(line) &&
                    left >= box.left - 1 && right <= box.right + 1)
                assertTrue("$tag line $line is off centre", abs((left + right) / 2 - box.center.x) <= centerTolerance)
            }
            val top = origin.top + layout.getLineTop(0)
            val bottom = origin.top + layout.getLineBottom(layout.lineCount - 1)
            assertTrue("$tag label does not fit vertically: box=$box, text=$origin, top=$top, bottom=$bottom",
                top >= box.top - 1 && bottom <= box.bottom + 1)
            assertTrue("$tag label is off centre vertically", abs((top + bottom) / 2 - box.center.y) <= centerTolerance)
            box
        }
    }

    for (row in bounds) {
        row.zipWithNext().forEach { (left, right) ->
            assertTrue("Unexpected adjacent button bounds: $left, $right",
                abs(right.left - left.right - gap) <= 1 && abs(left.center.y - right.center.y) <= 1 &&
                    abs(left.width - right.width) <= 1 && abs(left.height - right.height) <= 1)
        }
    }
    bounds.zipWithNext().forEach { (upper, lower) ->
        upper.zip(lower).forEach { (a, b) ->
            assertTrue("Overlapping or misaligned rows: $a, $b",
                b.top >= a.bottom && abs(a.left - b.left) <= 1 && abs(a.right - b.right) <= 1)
        }
    }
}
