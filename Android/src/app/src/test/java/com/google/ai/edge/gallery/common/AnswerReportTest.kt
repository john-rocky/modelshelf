package com.google.ai.edge.gallery.common

import com.google.ai.edge.gallery.proto.ChatMessageProto
import com.google.ai.edge.gallery.proto.ChatSideProto
import com.google.ai.edge.gallery.proto.answerSource
import com.google.ai.edge.gallery.reporting.ReportConfiguration
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageMapper
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageText
import com.google.ai.edge.gallery.ui.common.chat.ChatSide
import java.io.File
import java.io.IOException
import java.net.URLDecoder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class AnswerReportTest {
  private val endpoint = "https://docs.google.com/forms/d/e/example/formResponse"
  private val ids = ReportField.entries.associateWith { (100 + it.ordinal).toString() }
  private val answer = ReportAnswer("答え & = +", "Model A", "/private/import/model.litertlm", "my prompt")
  private val configFile = File("src/main/java/com/google/ai/edge/gallery/common/ReportFormConfig.kt")

  @Test fun encodedBodyContainsExactlyTheSixPreviewedFieldsByDefault() {
    val fields = answer.fields("Other", "line 1\nline 2", "1.0.23.1")
    var calls = 0
    val sender = ReportSender(endpoint, ids) { url, bytes ->
      calls++
      assertEquals(endpoint, url)
      val body = bytes.toString(Charsets.UTF_8)
      assertEquals(
        "entry.100=Other&entry.101=line+1%0Aline+2&entry.102=%E7%AD%94%E3%81%88+%26+%3D+%2B" +
          "&entry.103=Model+A&entry.104=model.litertlm&entry.105=1.0.23.1", body,
      )
      val decoded = body.split("&").associate {
        it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), "UTF-8")
      }
      assertEquals(fields.mapKeys { "entry." + ids[it.key] }, decoded)
      200
    }
    assertEquals(ReportResult.SENT, sender.send(fields))
    assertEquals(1, calls)
  }

  @Test fun promptOptInAddsExactlyOneEntry() {
    val fields = answer.fields("Other", "", "53", includePrompt = true)
    val sender = ReportSender(endpoint, ids) { _, bytes ->
      assertEquals("entry.106=my+prompt", bytes.toString(Charsets.UTF_8).substringAfterLast("&"))
      assertEquals(7, bytes.toString(Charsets.UTF_8).split("&").size)
      200
    }
    assertEquals(ReportResult.SENT, sender.send(fields))
  }

  @Test fun identifierAndStoragePathAreAbsent() {
    val fields = answer.fields("Other", "", "53")
    assertEquals(setOf("REASON", "COMMENT", "ANSWER", "MODEL", "FILE", "VERSION"), fields.keys.map { it.name }.toSet())
    assertEquals("model.litertlm", fields[ReportField.FILE])
    assertFalse(fields.containsValue(answer.prompt))
  }

  @Test fun answerAndCommentLimitsKeepWholeUnicodeCharacters() {
    val keptAnswer = "A".repeat(3999) + "🐾"
    val keptComment = "B".repeat(499) + "🦊"
    val fields = answer.copy(answer = keptAnswer + "x").fields("Other", keptComment + "y", "53")
    assertEquals(keptAnswer, fields[ReportField.ANSWER])
    assertEquals(keptComment, fields[ReportField.COMMENT])
  }

  @Test fun placeholderEndpointOrOnePlaceholderFieldPreventsTransport() {
    val fields = answer.fields("Other", "", "53")
    for (sender in listOf(
      ReportSender("REPLACE_WITH_FORM_RESPONSE_URL", ids) { _, _ -> error("unexpected POST") },
      ReportSender(endpoint, ids + (ReportField.FILE to "REPLACE_WITH_FILE")) { _, _ -> error("unexpected POST") },
    )) {
      assertEquals(ReportResult.UNCONFIGURED, sender.send(fields))
    }
  }

  @Test fun redirectAndServerErrorLeaveReportAvailableForRetry() {
    val statuses = listOf(302, 503, 200).iterator()
    val bodies = mutableListOf<String>()
    val sender = ReportSender(endpoint, ids) { _, bytes ->
      bodies += bytes.toString(Charsets.UTF_8)
      statuses.next()
    }
    val fields = answer.fields("Other", "keep this", "53", true)
    assertEquals(ReportResult.FAILED, sender.send(fields))
    assertEquals(ReportResult.FAILED, sender.send(fields))
    assertEquals(ReportResult.SENT, sender.send(fields))
    assertEquals(1, bodies.distinct().size)
  }

  @Test fun connectionFailureReturnsFailureAfterOnePost() {
    var attempts = 0
    val sender = ReportSender(endpoint, ids) { _, _ -> attempts++; throw IOException("offline") }
    assertEquals(ReportResult.FAILED, sender.send(answer.fields("Other", "", "53")))
    assertEquals(1, attempts)
  }

  @Test fun releaseGuardRejectsPlaceholdersAllowsExplicitOverrideAndAcceptsCompletedForm() {
    // A fixture keeps this test valid after the owner fills in the real endpoint.
    val source = "const val URL = \"$endpoint\"\n" +
      ids.entries.joinToString("\n") { (field, id) -> "const val ${field.name} = \"$id\"" }
    val incomplete = source.replace("\"102\"", "\"REPLACE_WITH_ANSWER_ID\"")
    assertEquals("Configure the answer reporting form before building a release.",
      assertThrows(IllegalStateException::class.java) { ReportConfiguration.checkRelease(incomplete, false) }.message)
    ReportConfiguration.checkRelease(incomplete, true)
    ReportConfiguration.checkRelease(source, false)
    val runtimeReady = ReportConfiguration.configured(ReportFormConfig.URL, ReportField.entries.map { it.entry })
    assertEquals(runtimeReady, runCatching { ReportConfiguration.checkRelease(configFile.readText(), false) }.isSuccess)
  }

  @Test fun savedAnswerRetainsGeneratingModelAndPromptAfterSwitch() = runBlocking {
    val source = answerSource { model = "original"; file = "first.litertlm"; prompt = "first question" }
    val message = ChatMessageText(content = "answer", side = ChatSide.AGENT, answerSource = source)
    val saved = requireNotNull(ChatMessageMapper.serializeMessage(message, "session"))
    val restored = ChatMessageMapper.deserializeProtoMessages(listOf(saved), legacyModel = "another").single() as ChatMessageText
    assertEquals(source, restored.answerSource)
  }

  @Test fun legacySessionUsesItsOriginalModelAndNeverBorrowsPromptFromEarlierImageOnlyTurn() = runBlocking {
    fun message(side: ChatSideProto, content: String) = ChatMessageProto.newBuilder()
      .setMessageType("TEXT").setContent(content).setSide(side).build()
    val user = ChatSideProto.CHAT_SIDE_USER
    val agent = ChatSideProto.CHAT_SIDE_MODEL
    val file = ChatMessageProto.newBuilder().setMessageType("FILE").setFileName("image").setSide(user).build()
    val saved = listOf(message(user, "first"), message(agent, "one"), file, message(agent, "two"))
    val messages = ChatMessageMapper.deserializeProtoMessages(saved, legacyModel = "original")
    val last = requireNotNull((messages.last() as ChatMessageText).answerSource)
    assertEquals("original", last.model)
    assertEquals("", last.file)
    assertEquals("", last.prompt)
  }
}
