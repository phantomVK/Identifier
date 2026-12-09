package com.phantomvk.identifier.provider

import android.app.KeyguardManager
import android.content.Context.KEYGUARD_SERVICE
import com.phantomvk.identifier.model.IdentifierResult
import com.phantomvk.identifier.model.ProviderConfig

internal class CooseaProvider(config: ProviderConfig) : AbstractProvider(config) {

  override fun run() {
    val manager = config.context.getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
    if (manager == null) {
      getConsumer().onError(NOT_SUPPORTED)
      return
    }

    val isSupported = manager::class.java.getDeclaredMethod("isSupported")
    if ((isSupported.invoke(manager) as? Boolean) != true) {
      getConsumer().onError(NOT_SUPPORTED)
      return
    }

    when (val r = checkId(invokeString(manager, "obtainOaid"))) {
      is Failed -> getConsumer().onError(r.msg, r.throwable)
      is Success -> {
        val aaid = if (config.idConfig.isAaidEnabled) invokeString(manager, "obtainAaid") else null
        val vaid = if (config.idConfig.isVaidEnabled) invokeString(manager, "obtainVaid") else null
        getConsumer().onSuccess(IdentifierResult(r.id, aaid, vaid))
      }
    }
  }

  private fun invokeString(manager: KeyguardManager, name: String): String? {
    return try {
      manager::class.java.getDeclaredMethod(name).invoke(manager) as? String
    } catch (_: Throwable) {
      null
    }
  }
}