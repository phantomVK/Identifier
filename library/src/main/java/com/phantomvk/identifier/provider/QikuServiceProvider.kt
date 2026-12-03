package com.phantomvk.identifier.provider

import android.content.Intent
import android.os.IBinder
import com.phantomvk.identifier.model.ProviderConfig

internal class QikuServiceProvider(config: ProviderConfig) : AbstractProvider(config) {

  override fun getInterfaceName(): String {
    return "com.qiku.id.IOAIDInterface"
  }

  override fun run() {
    if (!isPackageInfoExisted("com.qiku.id")) {
      getConsumer().onError(NOT_SUPPORTED)
      return
    }

    val intent = Intent("qiku.service.action.id").setPackage("com.qiku.id")
    bindService(intent)
  }

  override fun call(binder: IBinder): BinderResult {
    if (!readBoolean(binder, 1, true)) {
      return Failed(NOT_SUPPORTED)
    }

    return when (val o = getId(binder, 3)) {
      is Failed -> o
      is Success -> {
        val vaid = if (config.idConfig.isVaidEnabled) getId(binder, 4).id else null
        val aaid = if (config.idConfig.isAaidEnabled) getId(binder, 5).id else null
        Success(o.id, vaid, aaid)
      }
    }
  }
}
