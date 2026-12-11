package com.autowelcome.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autowelcome.data.AppPreferences
import com.autowelcome.service.AutoWelcomeService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = AppPreferences(appContext).settingsFlow.first()
                if (settings.monitoringEnabled && settings.autoStartOnBoot) {
                    try {
                        AutoWelcomeService.start(appContext)
                    } catch (_: Exception) {
                        // Android 15+ may block FGS from BOOT_COMPLETED if battery optimization is active.
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
