package com.iroka.scan.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val PREFERENCES_NAME = "iroka_scan_preferences"
private const val WELCOME_KEY = "welcome_completed"

@Composable
fun IrokaScanRoot() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    var welcomeCompleted by remember {
        mutableStateOf(preferences.getBoolean(WELCOME_KEY, false))
    }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1_100)
        showSplash = false
    }

    when {
        showSplash -> BrandSplashScreen()
        !welcomeCompleted -> WelcomeScreen(
            onContinue = {
                preferences.edit().putBoolean(WELCOME_KEY, true).apply()
                welcomeCompleted = true
            },
        )
        else -> IrokaScanApp()
    }
}

@Composable
private fun BrandSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BrandMark(Modifier.size(116.dp))
            Text(
                "IROKA SCAN",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "Your documents, in focus.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "OFFLINE-FIRST DOCUMENT WORKSPACE",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BrandMark(Modifier.size(104.dp))
            Spacer(Modifier.height(22.dp))
            Text(
                "Welcome to IROKA SCAN",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "A focused workspace for capturing, organizing, and understanding your documents — with privacy and offline use at its core.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            WelcomeFeature(
                icon = { Icon(Icons.Outlined.OfflineBolt, contentDescription = null) },
                title = "Offline-first by design",
                description = "Core document workflows are designed to work on your device.",
            )
            WelcomeFeature(
                icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                title = "Your files stay under your control",
                description = "No document upload or remote AI processing is active in this build.",
            )
            WelcomeFeature(
                icon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                title = "One clear document workspace",
                description = "Scanning, library, tools, and secure storage are introduced in stages.",
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        "English interface is active. Amharic-first localization is planned; this welcome screen does not claim it is already available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("Enter my workspace", fontWeight = FontWeight.SemiBold)
        }
        Text(
            "You can change the appearance later in Settings.",
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WelcomeFeature(
    icon: @Composable () -> Unit,
    title: String,
    description: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        icon()
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.075f
        val corner = size.minDimension * 0.2f
        val inset = size.minDimension * 0.12f
        val frameSize = Size(size.width - inset * 2, size.height - inset * 2)
        val gradient = Brush.linearGradient(
            colors = listOf(Color(0xFF7C6BFA), Color(0xFF25B9B1)),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
        )
        drawRoundRect(
            brush = gradient,
            topLeft = Offset(inset, inset),
            size = frameSize,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner),
            style = Stroke(width = strokeWidth),
        )
        val document = Path().apply {
            moveTo(size.width * 0.36f, size.height * 0.27f)
            lineTo(size.width * 0.56f, size.height * 0.27f)
            lineTo(size.width * 0.68f, size.height * 0.39f)
            lineTo(size.width * 0.68f, size.height * 0.73f)
            lineTo(size.width * 0.36f, size.height * 0.73f)
            close()
        }
        drawPath(document, brush = gradient, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
        drawLine(
            brush = gradient,
            start = Offset(size.width * 0.43f, size.height * 0.48f),
            end = Offset(size.width * 0.60f, size.height * 0.48f),
            strokeWidth = strokeWidth * 0.72f,
            cap = StrokeCap.Round,
        )
        drawLine(
            brush = gradient,
            start = Offset(size.width * 0.43f, size.height * 0.58f),
            end = Offset(size.width * 0.60f, size.height * 0.58f),
            strokeWidth = strokeWidth * 0.72f,
            cap = StrokeCap.Round,
        )
    }
}
