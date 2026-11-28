package com.google.ai.edge.gallery.common

import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportPromptTest {
  private fun sentPrompt(prompt: String, includePrompt: Boolean): String? {
    val fields = ReportAnswer("answer", "model", "file", prompt)
      .fields("Other", "", "1.0.23.1", includePrompt)
    val ids = ReportField.entries.associateWith { it.ordinal.toString() }
    lateinit var body: String
    val sender = ReportSender("https://docs.google.com/forms/d/e/test/formResponse", ids) { _, bytes ->
      body = bytes.toString(Charsets.UTF_8)
      200
    }
    assertEquals(ReportResult.SENT, sender.send(fields))
    val entry = "entry." + ids.getValue(ReportField.PROMPT)
    val sent = body.split('&').singleOrNull { it.substringBefore('=') == entry }
    return sent?.let { URLDecoder.decode(it.substringAfter('='), "UTF-8") }
  }

  @Test fun includedPromptSendsOnlyTheFirst4000CodePoints() {
    val prefix = "a".repeat(4000)
    assertEquals(prefix, sentPrompt(prefix + "z", includePrompt = true))
  }

  @Test fun excludedLongPromptHasNoFormEntry() {
    assertNull(sentPrompt("a".repeat(4001), includePrompt = false))
  }

  @Test fun supplementaryCodePointAtTheLimitIsSentWhole() {
    val prefix = "a".repeat(3999) + "🐾"
    assertEquals(prefix, sentPrompt(prefix + "z", includePrompt = true))
  }
}
