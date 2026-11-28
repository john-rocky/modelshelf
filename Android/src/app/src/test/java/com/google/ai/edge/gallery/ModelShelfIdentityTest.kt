package com.google.ai.edge.gallery

import com.google.ai.edge.gallery.huggingface.USER_AGENT
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPathFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xml.sax.InputSource

class ModelShelfIdentityTest {
  private val main = File("src/main")
  private val skill = main.resolve("assets/skills/learn-something-new")

  @Test fun bothThirdPartyDisclaimersNameModelShelf() {
    val xml = main.resolve("res/values/strings.xml").readText()
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(InputSource(xml.reader()))
    val xpath = XPathFactory.newInstance().newXPath()
    for (name in listOf("disclaimer_dialog_content", "mcp_disclaimer_dialog_content")) {
      val text = xpath.evaluate("/resources/string[@name='$name']", document)
      assertTrue(name, text.contains("endorsed by Model Shelf. Model Shelf is not responsible"))
      assertFalse(name, text.contains("endorsed by Google"))
      assertFalse(name, text.contains("Google is not responsible"))
    }
  }

  @Test fun huggingFaceUserAgentIncludesTheModelShelfVersion() {
    assertEquals("ModelShelf/${BuildConfig.VERSION_NAME} (Android)", USER_AGENT)
  }

  @Test fun videoMomentFinderExportsToTheModelShelfFolder() {
    val source = main.resolve("java/com/google/ai/edge/gallery/customtasks/videomomentfinder/Common.kt").readText()
    assertTrue(source.contains("""put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/ModelShelf")"""))
  }

  @Test fun shareCardNamesModelShelfAndLinksToItsRepository() {
    val html = skill.resolve("scripts/index.html").readText()
    assertTrue(html.contains("""ctx.fillText("Model Shelf","""))
    assertTrue(html.contains("""ctx.fillText("Scan to see Model Shelf on GitHub", 200, footerY + 40)"""))
    assertFalse(html.contains("Scan to download the app"))
    assertTrue(html.contains("../assets/modelShelfLogo.svg"))
    assertTrue(html.contains("""text: "https://github.com/john-rocky/modelshelf""""))
    for (old in listOf("Google AI Edge Gallery", "galleryLogo", "apps.apple.com", "play.google.com")) {
      assertFalse(old, html.contains(old))
    }
  }

  @Test fun shareCardLogoIsAnSvgDocument() {
    val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
    val root = factory.newDocumentBuilder().parse(skill.resolve("assets/modelShelfLogo.svg")).documentElement
    assertEquals("svg", root.localName)
    assertEquals("http://www.w3.org/2000/svg", root.namespaceURI)
  }
}
