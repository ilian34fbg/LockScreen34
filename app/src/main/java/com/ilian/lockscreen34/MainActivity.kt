package com.ilian.lockscreen34

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

/** Petit écran de réglages : autoriser, activer, tester. */
class MainActivity : ComponentActivity() {

    private var canOverlay by mutableStateOf(false)
    private var enabled by mutableStateOf(false)

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enabled = prefs().getBoolean("enabled", false)
        setContent {
            SettingsScreen(
                canOverlay = canOverlay,
                enabled = enabled,
                onAskOverlay = {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    )
                },
                onToggle = { toggleLock(it) },
                onTest = {
                    ContextCompat.startForegroundService(
                        this, Intent(this, LockService::class.java).setAction(LockService.ACTION_SHOW)
                    )
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        canOverlay = Settings.canDrawOverlays(this)
        if (enabled && canOverlay) startLockService()
    }

    private fun prefs() = getSharedPreferences("prefs", MODE_PRIVATE)

    private fun toggleLock(on: Boolean) {
        enabled = on
        prefs().edit().putBoolean("enabled", on).apply()
        if (on) {
            if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
            startLockService()
        } else {
            stopService(Intent(this, LockService::class.java))
        }
    }

    private fun startLockService() {
        ContextCompat.startForegroundService(this, Intent(this, LockService::class.java))
    }
}

@Composable
private fun SettingsScreen(
    canOverlay: Boolean,
    enabled: Boolean,
    onAskOverlay: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onTest: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2A4A), Color(0xFF0E0E1A))))
            .padding(horizontal = 24.dp, vertical = 56.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("LockScreen34", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(
            "Écran de verrouillage style iOS avec faux scanner d'empreinte.",
            color = Color.White.copy(alpha = 0.7f)
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "1. Affichage par-dessus les autres applis",
                        color = Color.White, modifier = Modifier.weight(1f)
                    )
                    if (canOverlay) Text("✅", fontSize = 20.sp)
                }
                if (!canOverlay) {
                    Button(onClick = onAskOverlay, modifier = Modifier.fillMaxWidth()) {
                        Text("Autoriser")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("2. Activer l'écran de verrouillage", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = onToggle, enabled = canOverlay)
                }

                Button(
                    onClick = onTest,
                    enabled = canOverlay && enabled,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("3. Tester maintenant") }
            }
        }

        Text(
            "Astuce : dans les réglages du téléphone, mets le verrouillage sur « Aucun » " +
                "pour ne pas avoir deux écrans de verrouillage.",
            color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp
        )
    }
}
