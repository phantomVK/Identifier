package com.phantomvk.identifier.internal

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.phantomvk.identifier.functions.Consumer
import com.phantomvk.identifier.model.IdentifierResult
import com.phantomvk.identifier.model.ProviderConfig
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.Executor

@RunWith(AndroidJUnit4::class)
class SerialRunnableTest {
  private val requests = ArrayList<SerialRunnable>()
  private val tasks = ArrayList<Runnable>()
  private val result = IdentifierResult("test-oaid")

  private class Callback : Consumer {
    var result: IdentifierResult? = null
    var error: String? = null
    var calls = 0

    override fun onSuccess(result: IdentifierResult) {
      this.result = result
      calls++
    }

    override fun onError(msg: String, throwable: Throwable?) {
      error = msg
      calls++
    }
  }

  private fun config(callback: Callback): ProviderConfig {
    return ProviderConfig(InstrumentationRegistry.getInstrumentation().targetContext).apply {
      isMergeRequests = true
      isAsyncCallback = true
      executor = Executor { tasks.add(it) }
      consumer = callback
    }
  }

  private fun start(config: ProviderConfig): SerialRunnable {
    return SerialRunnable(config).also {
      requests.add(it)
      it.run()
    }
  }

  @After
  fun cleanUp() {
    requests.forEach { it.dispose() }
  }

  @Test
  fun cancelOwnerKeepsQueryForOtherSubscribers() {
    val ownerCallback = Callback()
    val ownerConfig = config(ownerCallback)
    val owner = start(ownerConfig)
    val followerCallback = Callback()
    val follower = start(config(followerCallback))

    owner.dispose()

    assertTrue(owner.isDisposed())
    assertFalse(ownerConfig.isDisposed.get())
    assertEquals(1, tasks.size)
    owner.onSuccess(result)
    assertEquals(0, ownerCallback.calls)
    assertEquals(result, followerCallback.result)
    assertEquals(1, followerCallback.calls)
    assertTrue(follower.isDisposed())
    assertTrue(ownerConfig.isDisposed.get())
  }

  @Test
  fun cancelFollowerKeepsOwnerQuery() {
    val ownerCallback = Callback()
    val ownerConfig = config(ownerCallback)
    val owner = start(ownerConfig)
    val followerCallback = Callback()
    val follower = start(config(followerCallback))

    follower.dispose()
    assertFalse(ownerConfig.isDisposed.get())
    owner.onError("query failed", null)

    assertEquals("query failed", ownerCallback.error)
    assertEquals(1, ownerCallback.calls)
    assertEquals(0, followerCallback.calls)
    assertTrue(ownerConfig.isDisposed.get())
  }

  @Test
  fun cancelLastSubscriberAllowsNewQuery() {
    val ownerConfig = config(Callback())
    val owner = start(ownerConfig)
    val follower = start(config(Callback()))

    owner.dispose()
    follower.dispose()
    assertTrue(ownerConfig.isDisposed.get())

    val nextCallback = Callback()
    val next = start(config(nextCallback))
    assertEquals(2, tasks.size)
    next.onSuccess(result)
    assertEquals(result, nextCallback.result)
  }

  @Test
  fun cancelOnlySubscriberAllowsNewQuery() {
    val ownerConfig = config(Callback())
    start(ownerConfig).dispose()
    assertTrue(ownerConfig.isDisposed.get())

    val next = start(config(Callback()))
    assertEquals(2, tasks.size)
    next.onSuccess(result)
  }

  @Test
  fun lateResultsCannotCompleteReplacementQuery() {
    val oldOwner = start(config(Callback()))
    oldOwner.dispose()
    val nextCallback = Callback()
    val nextConfig = config(nextCallback)
    val next = start(nextConfig)

    oldOwner.onSuccess(result)
    oldOwner.onError("late failure", null)
    assertEquals(0, nextCallback.calls)
    assertFalse(nextConfig.isDisposed.get())

    next.onSuccess(result)
    assertEquals(result, nextCallback.result)
    assertEquals(1, nextCallback.calls)
  }
}
