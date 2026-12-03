package com.phantomvk.identifier.provider

import android.net.Uri
import android.os.SystemProperties
import com.phantomvk.identifier.model.IdentifierResult
import com.phantomvk.identifier.model.ProviderConfig

internal class VivoProvider(config: ProviderConfig) : AbstractProvider(config) {

  override fun run() {
    if (!isContentProviderExisted("com.vivo.vms.IdProvider")) {
      getConsumer().onError(NOT_SUPPORTED)
      return
    }

    if (config.isVerifyLimitAdTracking) {
      val status = getId("OAIDSTATUS") // OAIDSTATE is unavailable.
      if (status is Failed || status.id == "0") {
        getConsumer().onError(LIMIT_AD_TRACKING_IS_ENABLED)
        return
      }

      val isSupported = SystemProperties.get("persist.sys.identifierid.supported", "0")
      val isSupportedLegacy = SystemProperties.get("persist.sys.identifierid", "0")
      if (isSupported != "1" && isSupportedLegacy != "1") {
        getConsumer().onError(LIMIT_AD_TRACKING_IS_ENABLED)
        return
      }
    }

    when (val r = getId("OAID")) { // or OAID_outer
      is Failed -> return getConsumer().onError(r.msg, r.throwable)
      is Success -> {
        val aaid = if (config.idConfig.isAaidEnabled) getId("AAID").id else null
        val vaid = if (config.idConfig.isVaidEnabled) getId("VAID").id else null
        getConsumer().onSuccess(IdentifierResult(r.id, aaid, vaid))
      }
    }
  }

  private fun getId(code: String): BinderResult {
    val prefix = "content://com.vivo.vms.IdProvider/IdentifierId/${code}_"
    val uri = Uri.parse(prefix + config.context.packageName)
    val c = config.context.contentResolver.query(uri, null, null, null, null)
    if (c == null) {
      return Failed(QUERY_CURSOR_IS_NULL)
    }

    try {
      if (!c.moveToFirst()) {
        return Failed(FAILED_TO_MOVE_CURSOR)
      }

      val index = c.getColumnIndex("value")
      if (index == -1) {
        return Failed(NO_AVAILABLE_COLUMN_INDEX)
      }

      return if (code == "OAIDSTATUS" || code == "OAIDSTATE") {
        Success(c.getString(index) ?: "0", null, null)
      } else {
        checkId(c.getString(index))
      }
    } catch (t: Throwable) {
      return Failed(EXCEPTION_THROWN, t)
    } finally {
      try { c.close() } catch (_: Throwable) { }
    }
  }
}