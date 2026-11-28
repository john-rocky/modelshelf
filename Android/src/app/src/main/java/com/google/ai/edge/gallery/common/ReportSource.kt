package com.google.ai.edge.gallery.common

import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.proto.AnswerSource
import com.google.ai.edge.gallery.proto.answerSource
import com.google.ai.edge.gallery.ui.llmchat.LlmModelInstance
import java.io.File

/** Keep the actual loaded filename and the user's text when a turn is created. */
internal fun Model.reportSource(prompt: String): AnswerSource = answerSource {
  model = this@reportSource.name
  val path = (instance as? LlmModelInstance)?.reload?.path
    ?: downloadInfo.localModelFilePathOverride.ifBlank { downloadInfo.downloadFileName }
  file = File(path).name
  this.prompt = prompt
}

internal fun AnswerSource.withAnswer(text: String) = ReportAnswer(text, model, file, prompt)
