package com.ilian.lockscreen34

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GreenIos = Color(0xFF34C759)

@Composable
fun IosLockScreen(onUnlock: () -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) { now = LocalDateTime.now(); delay(1000) }
    }
    var unlocked by remember { mutableStateOf(false) }

    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B2A4A), Color(0xFF3A2C5C), Color(0xFF0E0E1A))
                )
            )
    ) {
        // Haut : cadenas, date, heure (disposition iOS)
        Column(
            Modifier.fillMaxWidth().padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                if (unlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                now.format(dateFmt).replaceFirstChar { it.uppercase() },
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                now.format(timeFmt),
                color = Color.White,
                fontSize = 96.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-2).sp
            )
        }

        // Bas : faux scanner d'empreinte
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FakeFingerprintScanner(
                unlocked = unlocked,
                onScanned = { unlocked = true },
                onUnlock = onUnlock
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (unlocked) "Déverrouillé" else "Posez votre doigt",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 15.sp
            )
        }
    }
}

@Composable
fun FakeFingerprintScanner(
    unlocked: Boolean,
    onScanned: () -> Unit,
    onUnlock: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentUnlocked by rememberUpdatedState(unlocked)

    Box(
        Modifier
            .size(96.dp)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    if (currentUnlocked) return@detectTapGestures
                    val scan = scope.launch {
                        progress.animateTo(1f, tween(900, easing = LinearEasing))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onScanned()
                        delay(350)
                        onUnlock()
                    }
                    tryAwaitRelease()
                    // Doigt levé trop tôt : on annule et l'anneau redescend
                    if (progress.value < 1f) {
                        scan.cancel()
                        scope.launch { progress.animateTo(0f, tween(250)) }
                    }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        val ringColor = lerp(Color.White, GreenIos, progress.value)
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.15f), style = Stroke(3.dp.toPx()))
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.value,
                useCenter = false,
                style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Icon(
            if (unlocked) Icons.Filled.Check else Icons.Filled.Fingerprint,
            contentDescription = "Scanner d'empreinte",
            tint = ringColor,
            modifier = Modifier.size(52.dp)
        )
    }
}
