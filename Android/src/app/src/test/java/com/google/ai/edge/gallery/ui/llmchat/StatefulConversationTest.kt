package com.google.ai.edge.gallery.ui.llmchat

import com.google.ai.edge.gallery.data.LlmProfile
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.markInitialized
import com.google.ai.edge.gallery.huggingface.FoldReason
import com.google.ai.edge.gallery.huggingface.LiveListClient
import com.google.ai.edge.gallery.server.ChatEngineSlot
import com.google.ai.edge.gallery.server.EngineOwnership
import com.google.ai.edge.gallery.server.makeForChat
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StatefulConversationTest {
  @get:Rule val folder = TemporaryFolder()
  private class FakeEngine(var conversations: Int = 1, var answering: Boolean = false)
  private val events = mutableListOf<String>()
  private val name = "model-${System.nanoTime()}"
  private val path = "/models/$name"
  private val slot = ChatEngineSlot<Model, FakeEngine>(
    isAnswering = { it.answering },
    closeEngine = { owner, _ ->
      events.add("close")
      EngineOwnership.releaseForChat(owner.name)
    },
  )

  private fun open(): FakeEngine {
    events.add("initialize")
    return FakeEngine()
  }

  private fun loaded(stateful: Boolean = true): Model {
    val model = Model(name = name, llmProfile = LlmProfile(stateful = stateful))
    slot.makeForChat(model, name, path, ::open, publish = { model.markInitialized(it) })
    return model
  }

  private fun reset(model: Model, stop: () -> Boolean = { true }, create: () -> FakeEngine = ::open) {
    val current = model.instance as FakeEngine
    slot.resetChatConversation(model, path, current,
      reuse = { current.conversations++ }, stopAnswer = stop, create = create)
  }

  @Test fun statefulResetClosesTheOldEngineBeforeInitializingItsReplacement() {
    val model = loaded()
    val first = model.instance
    reset(model)
    assertNotSame(first, model.instance)
    assertEquals(listOf("initialize", "close", "initialize"), events)
    slot.close(model.instance as FakeEngine)
  }

  @Test fun nonStatefulResetKeepsTheInitializedEngine() {
    val model = loaded(false)
    val first = model.instance as FakeEngine
    reset(model)
    assertSame(first, model.instance)
    assertEquals(2, first.conversations)
    assertEquals(listOf("initialize"), events)
    slot.close(first)
  }

  @Test fun failedReplacementReturnsWithAnErrorAndNoEngine() {
    val model = loaded()
    reset(model, create = { throw IllegalStateException("native initialization failed") })
    assertNull(model.instance)
    val status = model.initStatusFlow.value as Model.InitializationStatus.Failed
    assertEquals("The model could not start a new conversation.", status.error.message)
    assertEquals(0, slot.liveCount)
    assertFalse(EngineOwnership.chatHolds(path))
  }

  @Test fun reloadStaysInitializingAndADirectLoadJoinsIt() {
    val model = loaded()
    var received: String? = null
    reset(model, create = {
      assertTrue(model.initializing)
      assertNull(model.instance)
      assertTrue(model.joinConversationReload(CoroutineScope(Dispatchers.Unconfined)) { received = it })
      assertNull(received)
      open()
    })
    assertEquals("", received)
    assertEquals(listOf("initialize", "close", "initialize"), events)
    slot.close(model.instance as FakeEngine)
  }

  @Test fun activeAnswerEndsBeforeTheOldEngineCloses() {
    val model = loaded()
    val first = model.instance as FakeEngine
    first.answering = true
    reset(model, stop = {
      events.add("stop")
      first.answering = false
      true
    })
    assertEquals(listOf("initialize", "stop", "close", "initialize"), events)
    slot.close(model.instance as FakeEngine)
  }

  @Test fun timedOutAnswerKeepsItsReservationAndCannotStartANewConversation() {
    val model = loaded()
    val first = model.instance as FakeEngine
    first.answering = true
    reset(model, stop = { false })
    assertTrue(model.initStatusFlow.value is Model.InitializationStatus.Failed)
    assertNull(model.instance)
    assertTrue(EngineOwnership.chatHolds(path))
    assertEquals(1, first.conversations)
    assertEquals(listOf("initialize"), events)
    first.answering = false
    slot.close(first)
  }

  @Test fun screenGoneDuringReplacementReturnsNormallyWithFailedState() {
    val model = loaded()
    reset(model, create = {
      slot.screensGone { it === model }
      open()
    })
    assertTrue(model.initStatusFlow.value is Model.InitializationStatus.Failed)
    assertNull(model.instance)
    assertFalse(EngineOwnership.chatHolds(path))
  }

  @Test fun statefulOneOffIsRejectedBeforeUsingTheModelsEngine() {
    val model = Model(name = name, llmProfile = LlmProfile(stateful = true))
    val used = FakeEngine()
    model.markInitialized(used)
    var error: String? = null
    LlmChatModelHelper.runInference(model = model, input = "one-off", resultListener = { _, _, _ -> fail() },
      cleanUpListener = {}, onError = { error = it }, extraContext = mapOf("aicore_ephemeral_inference" to "true"))
    assertEquals("This model needs a separate engine for a one-off conversation.", error)
    assertSame(used, model.instance)
    assertEquals(1, used.conversations)
  }

  @Test fun checkedStatefulFileAppearsOnShelfAndUncheckedFileIsFolded() = runBlocking {
    val cache = folder.newFolder("shelf")
    File(cache, "list.json").writeText("""
      [{"id":"test/state","sha":"abc","siblings":[{"rfilename":"a.litertlm"},{"rfilename":"b.litertlm"},
       {"rfilename":"litertlm_manifest.json"}]}]
    """.trimIndent())
    File(cache, "repo").mkdir()
    File(cache, "repo/test_state@abc.manifest.json").writeText("""
      {"model":{"stateful":true,"session_defaults":{"top_k":24,"top_p":0.8,"temperature":0.4}},
       "variants":[{"file":"a.litertlm","size_bytes":10,"checked":[
         {"os":"android","runs":3,"top_k":24,"top_p":0.8,"temperature":0.4}]},
         {"file":"b.litertlm","size_bytes":20}]}
    """.trimIndent())
    val shelf = LiveListClient(cache).load(networkAllowed = false)
    val checked = shelf.models.single { it.modelFile == "a.litertlm" }
    val unchecked = shelf.models.single { it.modelFile == "b.litertlm" }
    assertTrue(checked.toModel()!!.llmProfile!!.stateful)
    assertNull(shelf.folded[checked.name])
    assertEquals(FoldReason.NOT_CHECKED, shelf.folded[unchecked.name])
    assertEquals(10L, checked.toModel()!!.downloadInfo.publishedFile!!.size)
  }
}
