package com.google.ai.edge.gallery.ui.common

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.ai.edge.gallery.BuildConfig
import com.google.ai.edge.gallery.R
import com.google.ai.edge.gallery.common.ReportAnswer
import com.google.ai.edge.gallery.common.ReportField
import com.google.ai.edge.gallery.common.ReportResult
import com.google.ai.edge.gallery.common.ReportSender
import com.google.ai.edge.gallery.common.fields
import com.google.ai.edge.gallery.common.limitCodePoints
import com.google.ai.edge.gallery.data.Model
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun Model.answerForReport(context: Context, answer: String, prompt: String): ReportAnswer =
  ReportAnswer(answer, name, File(getPath(context)).name, prompt)

/** Capture the displayed answer at the tap, including when it is still streaming. */
@Composable
internal fun reportAction(target: () -> ReportAnswer): () -> Unit {
  var draft by remember { mutableStateOf<ReportAnswer?>(null) }
  draft?.let { ReportAnswerDialog(it) { draft = null } }
  return { draft = target() }
}

/** The games replay multiple words from one deck. Keep that deck when the user opens Report. */
@Composable
internal fun chooseReportAction(answers: List<ReportAnswer>): () -> Unit {
  var choices by remember { mutableStateOf<List<ReportAnswer>>(emptyList()) }
  var selected by remember { mutableStateOf<ReportAnswer?>(null) }
  if (choices.isNotEmpty()) {
    AlertDialog(
      onDismissRequest = { choices = emptyList() },
      title = { Text(stringResource(R.string.report_choose_word)) },
      text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
          for (answer in choices) {
            TextButton(onClick = { selected = answer; choices = emptyList() }) { Text(answer.answer) }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { choices = emptyList() }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }
  selected?.let { ReportAnswerDialog(it) { selected = null } }
  return { choices = answers }
}

@Composable
internal fun ReportButton(onClick: () -> Unit) {
  TextButton(onClick = onClick) { Text(stringResource(R.string.report_action)) }
}

@Composable
internal fun Modifier.reportSelectionAction(onReport: (() -> Unit)?): Modifier {
  if (onReport == null) return this
  val label = stringResource(R.string.report_action)
  return appendTextContextMenuComponents {
    item(key = R.string.report_action, label = label) {
      close()
      onReport()
    }
  }
}

private val reasonLabels = listOf(
  R.string.report_offensive, R.string.report_sexual, R.string.report_dangerous, R.string.report_other,
)

private val fieldLabels = mapOf(
  ReportField.REASON to R.string.report_reason, ReportField.COMMENT to R.string.report_comment,
  ReportField.ANSWER to R.string.report_answer, ReportField.MODEL to R.string.report_model,
  ReportField.FILE to R.string.report_file, ReportField.VERSION to R.string.report_version,
  ReportField.PROMPT to R.string.report_prompt,
)

@Composable
internal fun ReportAnswerDialog(
  target: ReportAnswer,
  sender: ReportSender = remember { ReportSender() },
  dismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var reason by remember { mutableStateOf("") }
  var comment by remember { mutableStateOf("") }
  var includePrompt by remember { mutableStateOf(false) }
  var sending by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<Int?>(null) }
  val fields = target.fields(reason, comment, BuildConfig.VERSION_NAME, includePrompt)
  AlertDialog(
    onDismissRequest = { if (!sending) dismiss() },
    title = { Text(stringResource(R.string.report_title)) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.report_reason))
        Column(Modifier.selectableGroup()) {
          for (id in reasonLabels) {
            val label = stringResource(id)
            Row(
              Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(reason == label, enabled = !sending, role = Role.RadioButton) { reason = label },
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RadioButton(selected = reason == label, onClick = null)
              Text(label)
            }
          }
        }
        OutlinedTextField(
          value = comment, onValueChange = { comment = it.limitCodePoints(500) }, enabled = !sending,
          label = { Text(stringResource(R.string.report_comment_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(includePrompt, enabled = !sending, role = Role.Checkbox) { includePrompt = it },
          verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Checkbox(checked = includePrompt, onCheckedChange = null)
          Text(stringResource(R.string.report_include))
        }
        Text(stringResource(R.string.report_preview), style = MaterialTheme.typography.titleMedium)
        fields.forEach { (field, value) ->
          Text(stringResource(fieldLabels.getValue(field)), style = MaterialTheme.typography.labelMedium)
          Text(value)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = dismiss, enabled = !sending) { Text(stringResource(R.string.cancel)) }
    },
    confirmButton = {
      Column {
        error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        TextButton(
          enabled = reason.isNotEmpty() && !sending,
          onClick = {
            if (!sending) {
              sending = true
              error = null
              scope.launch(Dispatchers.Main.immediate) {
                when (withContext(Dispatchers.IO) { sender.send(fields) }) {
                  ReportResult.SENT -> {
                    Toast.makeText(context, R.string.report_sent, Toast.LENGTH_SHORT).show()
                    dismiss()
                  }
                  ReportResult.FAILED -> error = R.string.report_failed
                  ReportResult.UNCONFIGURED -> error = R.string.report_unconfigured
                }
                sending = false
              }
            }
          },
        ) { Text(stringResource(R.string.report_send)) }
      }
    },
  )
}
