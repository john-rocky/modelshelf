package com.google.ai.edge.gallery.worker

import androidx.work.ListenableWorker
import com.google.ai.edge.gallery.data.KEY_MODEL_DOWNLOAD_ERROR_MESSAGE
import com.google.ai.edge.gallery.huggingface.LiveListClient
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadIntegrityTest {
  @get:Rule val dir = TemporaryFolder()
  private val tmp get() = File(dir.root, "abc.gallerytmp")
  private val finalFile get() = File(dir.root, "abc")
  private val logs = mutableListOf<String>()
  private val progress = mutableListOf<Int>()
  // Published SHA-256 test vector for the three ASCII bytes "abc".
  private val sha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

  private fun finish(size: Long?, hash: String?) = runBlocking {
    finishDownload(tmp, finalFile, size, hash, { logs.add(it) }, { progress.add(it) })
  }

  @Test fun matchPromotesAndReportsVerificationProgress() {
    tmp.writeText("abc")
    finish(3L, sha.uppercase())
    assertEquals("abc", finalFile.readText())
    assertFalse(tmp.exists())
    assertEquals(listOf(0, 100), progress)
  }

  @Test fun sizeMismatchDeletesOnlyTheRejectedDownload() {
    finalFile.writeText("earlier")
    tmp.writeText("abc")
    assertThrows(DownloadIntegrityException::class.java) { finish(4L, null) }
    assertFalse(tmp.exists())
    assertEquals("earlier", finalFile.readText())
    assertTrue(progress.isEmpty())
  }

  @Test fun digestMismatchFailsWithTheWorkersUserVisibleMessage() {
    tmp.writeText("xbc")
    val error = assertThrows(DownloadIntegrityException::class.java) { finish(3L, sha) }
    assertFalse(tmp.exists())
    assertFalse(finalFile.exists())
    val failure = DownloadWorker.exceptionResult(error) as ListenableWorker.Result.Failure
    assertEquals("The downloaded file did not match the published file and was removed.",
      failure.outputData.getString(KEY_MODEL_DOWNLOAD_ERROR_MESSAGE))
  }

  @Test fun resumedFileChecksBytesFromBothWrites() {
    tmp.writeText("ab")
    tmp.appendText("c")
    finish(null, sha)
    assertEquals("abc", finalFile.readText())
  }

  @Test fun noExpectationPromotesAndLogsOnceWithoutHashing() {
    tmp.writeText("unlisted")
    finish(null, null)
    assertEquals("unlisted", finalFile.readText())
    assertEquals(1, logs.size)
    assertTrue(progress.isEmpty())
  }

  private fun cachedEntry(manifestHash: String, revision: String?) = runBlocking {
    val cache = dir.newFolder("shelf")
    File(cache, "list.json").writeText("""[{"id":"example","sha":"abc","siblings":[
      {"rfilename":"a.litertlm"},{"rfilename":"litertlm_manifest.json"}]}]""")
    val repo = File(cache, "repo").apply { mkdir() }
    File(repo, "example@abc.manifest.json").writeText("""{"variants":[
      {"file":"a.litertlm","size_bytes":5,"sha256":"$manifestHash"}]}""")
    if (revision != null) File(repo, "example@abc.blobs.json").writeText(revision)
    LiveListClient(cache).load(networkAllowed = false).models.single().toModel()!!.downloadInfo
  }

  @Test fun revisionLfsVerifiesTheDownloadedBytesEvenWhenManifestIsStale() {
    val info = cachedEntry("0".repeat(64), """{"siblings":[
      {"rfilename":"a.litertlm","lfs":{"size":3,"sha256":"$sha"}}]}""")
    assertEquals(5L, info.sizeInBytes)
    val expected = info.publishedFile!!
    tmp.writeText("abc")
    finish(expected.size, expected.sha256)
    assertEquals("abc", finalFile.readText())
  }

  @Test fun manifestSuppliesExpectationsWhenRevisionHasNoLfsValues() {
    val info = cachedEntry(sha, """{"siblings":[{"rfilename":"a.litertlm","size":20}]}""")
    assertEquals(5L, info.publishedFile!!.size)
    assertEquals(sha, info.publishedFile.sha256)
  }
}
