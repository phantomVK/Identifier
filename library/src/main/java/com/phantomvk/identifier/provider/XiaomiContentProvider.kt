package com.phantomvk.identifier.provider

import android.net.Uri
import com.phantomvk.identifier.model.IdentifierResult
import com.phantomvk.identifier.model.ProviderConfig


internal class XiaomiContentProvider(config: ProviderConfig) : AbstractProvider(config) {

  override fun run() {
    when (val r = getId("oaid")) {
      is Failed -> getConsumer().onError(r.msg, r.throwable)
      is Success -> {
        val aaid = if (config.idConfig.isAaidEnabled) getId("aaid").id else null
        val vaid = if (config.idConfig.isVaidEnabled) getId("vaid").id else null
        getConsumer().onSuccess(IdentifierResult(r.id, aaid, vaid))
      }
    }
  }

  private fun getId(key: String): BinderResult {
    val uri = Uri.parse("content://com.miui.idprovider/$key")
    val cursor = try {
      config.context.contentResolver.query(uri, null, null, null, null)
    } catch (_: Throwable) {
      null
    }

    if (cursor == null) {
      return Failed(QUERY_CURSOR_IS_NULL)
    }

    try {
      if (!cursor.moveToFirst()) {
        return Failed(FAILED_TO_MOVE_CURSOR)
      }

      val index = cursor.getColumnIndex("uniform_id")
      if (index == -1) {
        return Failed(NO_AVAILABLE_COLUMN_INDEX)
      }

      return checkId(cursor.getString(index))
    } catch (t: Throwable) {
      return Failed(EXCEPTION_THROWN, t)
    } finally {
      try { cursor.close() } catch (_: Throwable) { }
    }
  }
}
