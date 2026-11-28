package com.google.ai.edge.gallery.worker

import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class DownloadIntegrityException(message: String) : IOException(message)

/** Verify the bytes on disk, including any prefix written by an earlier worker, before promotion. */
internal suspend fun finishDownload(
  tmp: File,
  destination: File,
  expectedSize: Long?,
  expectedSha256: String?,
  log: (String) -> Unit,
  onVerificationProgress: suspend (Int) -> Unit,
) {
  val size = tmp.length()
  fun mismatch(): Nothing {
    if (!tmp.delete()) {
      throw DownloadIntegrityException("The downloaded file did not match and could not be removed.")
    }
    throw DownloadIntegrityException("The downloaded file did not match the published file and was removed.")
  }

  if (expectedSize != null && size != expectedSize) mismatch()
  if (expectedSha256 != null) {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(256 * 1024)
    var checked = 0L
    var lastPercent = 0
    onVerificationProgress(0)
    tmp.inputStream().use { input ->
      while (true) {
        currentCoroutineContext().ensureActive()
        val count = input.read(buffer)
        if (count < 0) break
        digest.update(buffer, 0, count)
        checked += count
        val percent = DownloadWorker.progressPercent(checked, size)
        if (percent != lastPercent) {
          onVerificationProgress(percent)
          lastPercent = percent
        }
      }
    }
    val actual = digest.digest().joinToString("") { "%02x".format(it) }
    if (!actual.equals(expectedSha256, ignoreCase = true)) mismatch()
  } else if (expectedSize == null) {
    log("No published size or SHA-256 for ${destination.name}.")
  }

  // On Android rename atomically replaces an existing file on the same filesystem.
  if (!tmp.renameTo(destination)) throw IOException("Failed to rename '${tmp.name}' to '${destination.name}'")
}
