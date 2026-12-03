package com.phantomvk.identifier.provider

import android.net.Uri
import com.phantomvk.identifier.model.ProviderConfig

internal class ZuoyebangProvider(config: ProviderConfig) : AbstractProvider(config) {

  override fun run() {
    if (!isContentProviderExisted("com.zuoyebang.iot.oaid")) {
      getConsumer().onError(NOT_SUPPORTED)
      return
    }

    val uri = Uri.parse("content://com.zuoyebang.iot.oaid/data")
    val cursor = try {
      config.context.contentResolver.query(uri, null, null, null, null)
    } catch (t: Throwable) {
      getConsumer().onError(EXCEPTION_THROWN, t)
      return
    }

    if (cursor == null) {
      getConsumer().onError(QUERY_CURSOR_IS_NULL)
      return
    }

    try {
      if (!cursor.moveToFirst()) {
        getConsumer().onError(FAILED_TO_MOVE_CURSOR)
        return
      }

      val enableIndex = cursor.getColumnIndex("oaid_enable")
      if (enableIndex >= 0) {
        val enabled = cursor.getString(enableIndex)
        if (!"true".equals(enabled, true)) {
          getConsumer().onError(LIMIT_AD_TRACKING_IS_ENABLED)
          return
        }
      }

      val valueIndex = cursor.getColumnIndex("oaid_value")
      if (valueIndex == -1) {
        getConsumer().onError(NO_AVAILABLE_COLUMN_INDEX)
        return
      }

      checkId(cursor.getString(valueIndex), getConsumer())
    } catch (t: Throwable) {
      getConsumer().onError(EXCEPTION_THROWN, t)
    } finally {
      try { cursor.close() } catch (_: Throwable) { }
    }
  }
}
