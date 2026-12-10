package com.ilian.lockscreen34

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Relance l'écran de verrouillage après un redémarrage du téléphone. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            .getBoolean("enabled", false)
        if (enabled && Settings.canDrawOverlays(context)) {
            ContextCompat.startForegroundService(context, Intent(context, LockService::class.java))
        }
    }
}
