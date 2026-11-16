package com.phantomvk.identifier.internal

import android.os.Handler
import android.os.Looper
import com.phantomvk.identifier.model.IdentifierResult
import com.phantomvk.identifier.model.ProviderConfig
import java.util.concurrent.ConcurrentHashMap

internal object CacheCenter {

  val mainHandler = Handler(Looper.getMainLooper())

  private val map = ConcurrentHashMap<String, IdentifierResult>()

  private class RequestGroup(val owner: SerialRunnable) {
    val subscribers = HashSet<SerialRunnable>()
  }

  private val runnableMap = HashMap<String, RequestGroup>()

  internal fun get(config: ProviderConfig): IdentifierResult? {
    return if (config.memoryConfig.isEnabled) {
      map[config.getCacheKey()]
    } else {
      null
    }
  }

  internal fun put(config: ProviderConfig, result: IdentifierResult) {
    if (config.memoryConfig.isEnabled) {
      val cacheKey = config.getCacheKey()
      map.put(cacheKey, result)
    }
  }

  fun clear() {
    map.clear()
  }

  /**
   * Join an existing query, or become the owner of a new query.
   *
   * @return true if no new query should be started.
   */
  internal fun putRunnable(cacheKey: String, runnable: SerialRunnable): Boolean {
    synchronized(runnableMap) {
      if (runnable.isDisposed) {
        return true
      }

      val group = runnableMap[cacheKey]
      if (group != null) {
        group.subscribers.add(runnable)
        return true
      }

      runnableMap[cacheKey] = RequestGroup(runnable).apply {
        subscribers.add(runnable)
      }
      return false
    }
  }

  /**
   * Remove a subscriber and return the query owner if nobody is waiting anymore.
   */
  internal fun removeRunnable(cacheKey: String, runnable: SerialRunnable): SerialRunnable? {
    synchronized(runnableMap) {
      val group = runnableMap[cacheKey] ?: return null
      if (!group.subscribers.remove(runnable) || group.subscribers.isNotEmpty()) {
        return null
      }

      runnableMap.remove(cacheKey)
      return group.owner
    }
  }

  /**
   * Complete only the group belonging to this query, ignoring results from older queries.
   */
  internal fun removeRunnableSet(cacheKey: String, owner: SerialRunnable): Set<SerialRunnable>? {
    synchronized(runnableMap) {
      val group = runnableMap[cacheKey] ?: return null
      if (group.owner !== owner) {
        return null
      }

      runnableMap.remove(cacheKey)
      return group.subscribers
    }
  }
}
