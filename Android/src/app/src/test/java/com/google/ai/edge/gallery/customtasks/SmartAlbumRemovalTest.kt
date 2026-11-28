package com.google.ai.edge.gallery.customtasks

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class SmartAlbumRemovalTest {
  @Test fun manifestDoesNotRequestPhotoLibraryOrStorageAccess() {
    val blocked = setOf("READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_VISUAL_USER_SELECTED",
      "ACCESS_MEDIA_LOCATION", "READ_EXTERNAL_STORAGE")
    val xml = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
      .newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
    val nodes = xml.getElementsByTagName("*")
    val requested = (0 until nodes.length).map { nodes.item(it) as Element }
      .filter { it.tagName.startsWith("uses-permission") }
      .filter { it.getAttributeNS("http://schemas.android.com/tools", "node") != "remove" }
      .map { it.getAttributeNS("http://schemas.android.com/apk/res/android", "name").substringAfterLast('.') }
    assertTrue(requested.intersect(blocked).isEmpty())
  }

  @Test fun smartAlbumIsAbsentFromTaskBindingsAndHomeHighlights() {
    val root = File("src/main/java/com/google/ai/edge/gallery")
    val providers = root.walkTopDown().filter { it.isFile && it.extension == "kt" }
      .filter {
        val source = it.readText()
        Regex("""@(IntoSet|ElementsIntoSet)\b""").containsMatchIn(source) &&
          Regex("""\bSmartAlbumTask\b""").containsMatchIn(source)
      }.toList()
    assertTrue("Task bindings: $providers", providers.isEmpty())
    assertTrue("Home highlight still references Smart Album",
      "BuiltInTaskId.SMART_ALBUM" !in File(root, "ui/home/HomeScreen.kt").readText())
  }
}
