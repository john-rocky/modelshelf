package com.google.ai.edge.gallery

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

  @Test fun signingInstructionsAvoidPasswordValueLabels() {
    val buildScript = File("build.gradle.kts").readText()
    assertFalse(Regex("""(keyPassword|storePassword)\s*:""").containsMatchIn(buildScript))
  }
}
