package com.google.ai.edge.gallery.common

import com.google.ai.edge.gallery.reporting.ReportConfiguration
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

data class ReportAnswer(val answer: String, val model: String, val file: String, val prompt: String = "")

enum class ReportField(val entry: String) {
  REASON(ReportFormConfig.REASON),
  COMMENT(ReportFormConfig.COMMENT),
  ANSWER(ReportFormConfig.ANSWER),
  MODEL(ReportFormConfig.MODEL),
  FILE(ReportFormConfig.FILE),
  VERSION(ReportFormConfig.VERSION),
  PROMPT(ReportFormConfig.PROMPT),
}

internal fun String.limitCodePoints(limit: Int): String {
  if (length <= limit) return this
  val count = codePointCount(0, length)
  return if (count <= limit) this else substring(0, offsetByCodePoints(0, limit))
}

internal fun ReportAnswer.fields(
  reason: String, comment: String, version: String, includePrompt: Boolean = false,
): Map<ReportField, String> = buildMap {
  put(ReportField.REASON, reason)
  put(ReportField.COMMENT, comment.limitCodePoints(500))
  put(ReportField.ANSWER, answer.limitCodePoints(4000))
  put(ReportField.MODEL, model)
  put(ReportField.FILE, file.substringAfterLast('/').substringAfterLast('\\'))
  put(ReportField.VERSION, version)
  if (includePrompt) put(ReportField.PROMPT, prompt.limitCodePoints(4000))
}

internal enum class ReportResult { SENT, FAILED, UNCONFIGURED }

internal class ReportSender(
  private val url: String = ReportFormConfig.URL,
  private val ids: Map<ReportField, String> = ReportField.entries.associateWith { it.entry },
  private val transport: (String, ByteArray) -> Int = ::postReport,
) {
  fun send(fields: Map<ReportField, String>): ReportResult {
    if (ids.keys != ReportField.entries.toSet() || !ReportConfiguration.configured(url, ids.values)) {
      return ReportResult.UNCONFIGURED
    }
    val body = fields.entries.joinToString("&") { (field, value) ->
      "entry.${ids.getValue(field)}=" + URLEncoder.encode(value, "UTF-8")
    }
    return try {
      if (transport(url, body.toByteArray(Charsets.UTF_8)) == 200) ReportResult.SENT else ReportResult.FAILED
    } catch (_: IOException) {
      ReportResult.FAILED
    } catch (_: SecurityException) {
      ReportResult.FAILED
    }
  }
}

private fun postReport(url: String, body: ByteArray): Int {
  val connection = URL(url).openConnection() as HttpsURLConnection
  return try {
    connection.requestMethod = "POST"
    connection.instanceFollowRedirects = false
    connection.doOutput = true
    connection.useCaches = false
    connection.connectTimeout = 15_000
    connection.readTimeout = 15_000
    connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
    connection.setRequestProperty("User-Agent", "Model Shelf")
    connection.setFixedLengthStreamingMode(body.size)
    connection.outputStream.use { it.write(body) }
    connection.responseCode
  } finally {
    connection.disconnect()
  }
}
