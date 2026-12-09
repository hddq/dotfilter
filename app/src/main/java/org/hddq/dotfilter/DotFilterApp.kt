package org.hddq.dotfilter

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DotFilterApp : Application(), XposedServiceHelper.OnServiceListener {

    override fun onCreate() {
        super.onCreate()
        // Direct Boot safe: only registers the libxposed service listener.
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        _xposedService.value = service
    }

    override fun onServiceDied(service: XposedService) {
        _xposedService.value = null
    }

    companion object {
        private val _xposedService = MutableStateFlow<XposedService?>(null)
        val xposedService: StateFlow<XposedService?> = _xposedService.asStateFlow()
    }
}
