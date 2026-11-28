package com.google.ai.edge.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class BuildSettingsTest {
  @Test fun packagedAbisMatchTheLiteRtLmRuntime() {
    assertEquals("arm64-v8a,x86_64", System.getProperty("modelshelf.packagedAbis"))
  }
}
