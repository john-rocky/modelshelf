package com.google.ai.edge.gallery

import com.google.ai.edge.gallery.common.ProjectConfig
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPathFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyAndSkillsTest {
  private val main = File("src/main")

  @Test fun privacyPolicyHasTheRepositoryPagesUrl() {
    assertEquals("https://john-rocky.github.io/modelshelf/privacy.html", ProjectConfig.privacyPolicyUrl)
  }

  @Test fun settingsOffersThePrivacyLinkBetweenAppAndGemmaTerms() {
    val settings = main.resolve("java/com/google/ai/edge/gallery/ui/home/SettingsDialog.kt").readText()
    val appTerms = settings.indexOf("R.string.settings_dialog_view_app_terms_of_service")
    val gemmaTerms = settings.indexOf("https://ai.google.dev/gemma/terms")
    assertTrue(appTerms >= 0 && gemmaTerms > appTerms)
    val link = Regex(
      """ClickableLink\(\s*url = ProjectConfig\.privacyPolicyUrl,\s*linkText = stringResource\(R\.string\.settings_dialog_privacy_policy\)"""
    )
    assertTrue(link.containsMatchIn(settings.substring(appTerms, gemmaTerms)))
  }

  @Test fun privacyLinkLabelReadsPrivacyPolicy() {
    val strings = DocumentBuilderFactory.newInstance().newDocumentBuilder()
      .parse(main.resolve("res/values/strings.xml"))
    val label = XPathFactory.newInstance().newXPath()
      .evaluate("/resources/string[@name='settings_dialog_privacy_policy']", strings)
    assertEquals("Privacy policy", label)
  }

  @Test fun builtInMoodTrackerAndChipAreAbsent() {
    assertFalse(main.resolve("assets/skills/mood-tracker").exists())
    for (file in main.walkTopDown().filter { it.isFile }) {
      val contents = file.readText(Charsets.ISO_8859_1)
      assertFalse(file.path, "mood-tracker" in contents)
      assertFalse(file.path, "skill_chip_track_mood_label" in contents)
    }
  }
}
