package com.google.ai.edge.gallery.ui.common

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.ai.edge.gallery.common.ReportAnswer
import com.google.ai.edge.gallery.common.ReportField
import com.google.ai.edge.gallery.common.ReportSender
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class ReportAnswerDialogTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
  private val target = ReportAnswer("displayed answer", "model", "model.litertlm", "private prompt")

  private fun show(sender: ReportSender) {
    rule.setContent {
      var open by remember { mutableStateOf(true) }
      if (open) ReportAnswerDialog(target, sender) { open = false }
    }
  }

  @Test fun failureKeepsPreviewAndDraftUntilRetrySucceeds() {
    val bodies = CopyOnWriteArrayList<String>()
    show(ReportSender("https://docs.google.com/forms/d/e/test/formResponse",
      ReportField.entries.associateWith { it.ordinal.toString() }) { _, bytes ->
      bodies += bytes.toString(Charsets.UTF_8)
      if (bodies.size == 1) 503 else 200
    })
    rule.onNodeWithText("Send").assertIsNotEnabled()
    rule.onNodeWithText(target.prompt).assertDoesNotExist()
    rule.onNodeWithText("Other").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    val includePrompt = rule.onNodeWithText("Include my prompt")
    includePrompt.performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    includePrompt.assertIsOn()
    rule.onNode(hasSetTextAction()).performScrollTo().performTextInput("draft detail")
    rule.onNodeWithText(target.prompt).assertExists()
    assertEquals(0, bodies.size)
    rule.onNodeWithText("Send").performSemanticsAction(SemanticsActions.OnClick)
    val failure = "Could not send the report. Check the connection and try again."
    rule.waitUntil(10_000) { rule.onAllNodesWithText(failure).fetchSemanticsNodes().isNotEmpty() }
    rule.onNodeWithText(target.prompt).assertExists()
    rule.onNodeWithText("Send").performSemanticsAction(SemanticsActions.OnClick)
    rule.waitUntil(10_000) {
      rule.onAllNodesWithText("Report this answer").fetchSemanticsNodes().isEmpty()
    }
    assertEquals(2, bodies.size)
    assertTrue(bodies.first().contains("entry.1=draft+detail"))
    assertTrue(bodies.first().contains("entry.6=private+prompt"))
    assertEquals(bodies.first(), bodies.last())
    assertEquals("Thanks. The report was sent.", ShadowToast.getTextOfLatestToast())
  }

  @Test fun unconfiguredSendKeepsDialogAndCancelDismissesWithoutPosting() {
    show(ReportSender(url = "REPLACE_WITH_FORM_RESPONSE_URL", transport = { _, _ -> error("unexpected POST") }))
    rule.onNodeWithText("Dangerous or harmful").performClick()
    rule.onNodeWithText("Send").performSemanticsAction(SemanticsActions.OnClick)
    rule.waitUntil(10_000) {
      rule.onAllNodesWithText("Reporting is not set up in this build.").fetchSemanticsNodes().isNotEmpty()
    }
    rule.onNodeWithText("Cancel").performClick()
    rule.onNodeWithText("Report this answer").assertDoesNotExist()
  }
}
