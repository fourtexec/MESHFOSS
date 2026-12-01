package ru.mesh.foss

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.mesh.foss.core.MeshCore
import ru.mesh.foss.core.Words
import ru.mesh.foss.data.MeshClient
import ru.mesh.foss.data.PreviewMockInterceptor
import ru.mesh.foss.data.SessionStore
import ru.mesh.foss.feature.marks.MarksScreen

@RunWith(AndroidJUnit4::class)
class MarksPeriodFlowTest {
    @get:Rule val ui = createComposeRule()

    @Test fun averageExplanationAndFoldedDayUseTheRealMarksScreen() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = SessionStore(context, "marks_flow_test")
        store.diary.clear()
        val student = PreviewMockInterceptor.PREVIEW_STUDENT_ID
        val client = MeshClient(token = PreviewMockInterceptor.PREVIEW_TOKEN, profileId = student, previewMode = true)
        ui.setContent { MaterialTheme { MarksScreen(store, client, student, PreviewMockInterceptor.PREVIEW_PERSON_ID) } }
        val method = hasTestTag("marks-average-method")
        ui.waitUntil(15_000) { ui.onAllNodes(method).fetchSemanticsNodes().isNotEmpty() }
        ui.onNode(method).performClick()
        ui.onNode(isDialog()).assertIsDisplayed()
        ui.onNodeWithText(Words.Close.text).performClick()
        val day = hasTestTag("marks-day-${MeshCore.today()}")
        val project = hasText("Проект", substring = true)
        val list = ui.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
        list.performScrollToNode(project)
        ui.onNode(project).assertIsDisplayed()
        list.performScrollToNode(day)
        ui.onNode(day).performClick()
        ui.onNode(project).assertDoesNotExist()
        ui.onNode(day).performClick()
        list.performScrollToNode(project)
        ui.onNode(project).assertIsDisplayed()
    }
}
