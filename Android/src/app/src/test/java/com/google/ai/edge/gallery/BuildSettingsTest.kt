package com.google.ai.edge.gallery

import com.google.ai.edge.gallery.data.GOOGLE_MODEL_ALLOWLIST_URL
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BuildSettingsTest {
  @Test fun packagedAbisMatchTheLiteRtLmRuntime() {
    assertEquals("arm64-v8a,x86_64", System.getProperty("modelshelf.packagedAbis"))
  }
  @Test fun appReportsTheV53Version() {
    assertEquals(53, BuildConfig.VERSION_CODE)
    assertEquals("1.0.23.1", BuildConfig.VERSION_NAME)
  }

  @Test fun googleModelAllowlistUsesTheUpstreamBaseVersion() {
    assertEquals(
      "https://raw.githubusercontent.com/google-ai-edge/gallery/refs/heads/main/model_allowlists/1_0_23.json",
      GOOGLE_MODEL_ALLOWLIST_URL,
    )
  }

  @Test fun signingInstructionsAvoidPasswordValueLabels() {
    val buildScript = File("build.gradle.kts").readText()
    assertFalse(Regex("""(keyPassword|storePassword)\s*:""").containsMatchIn(buildScript))
  }
}
