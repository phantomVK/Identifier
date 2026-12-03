package com.phantomvk.identifier.provider

import android.content.Intent
import android.os.IBinder
import com.phantomvk.identifier.model.ProviderConfig

internal class LeidianProvider(config: ProviderConfig) : AbstractProvider(config) {

  override fun getInterfaceName(): String {
    return "com.android.flysilkworm.ldoaid"
  }

  override fun run() {
    val intent = Intent().setClassName(
      "com.android.flysilkworm",
      "com.android.flysilkworm.service.LDOaidService"
    )
    bindService(intent)
  }

  override fun call(binder: IBinder): BinderResult {
    return getId(binder, 3)
  }
}
