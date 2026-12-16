package com.fambokki.lemiespese

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TemaSpese { SchermataSpese() } }
    }
}

// Colori di riserva (Android < 12): palette Material 3 generata da un verde petrolio
private val Chiaro = lightColorScheme(
    primary = Color(0xFF006B57), onPrimary = Color.White,
    primaryContainer = Color(0xFF9FF2D7), onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF4B635A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE8DC), onSecondaryContainer = Color(0xFF072019),
    tertiary = Color(0xFF416277), tertiaryContainer = Color(0xFFC5E7FF),
    background = Color(0xFFF5FBF7), surface = Color(0xFFF5FBF7),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEFF5F1),
    surfaceContainer = Color(0xFFE9EFEB), surfaceContainerHigh = Color(0xFFE4EAE6),
    surfaceContainerHighest = Color(0xFFDEE4E0),
    onSurface = Color(0xFF171D1A), onSurfaceVariant = Color(0xFF3F4945),
    outline = Color(0xFF6F7975), outlineVariant = Color(0xFFBFC9C3),
)
private val Scuro = darkColorScheme(
    primary = Color(0xFF83D5BB), onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF005141), onPrimaryContainer = Color(0xFF9FF2D7),
    secondary = Color(0xFFB2CCC0), onSecondary = Color(0xFF1D352D),
    secondaryContainer = Color(0xFF344C43), onSecondaryContainer = Color(0xFFCDE8DC),
    tertiary = Color(0xFFA9CBE3), tertiaryContainer = Color(0xFF294A5E),
    background = Color(0xFF0F1512), surface = Color(0xFF0F1512),
    surfaceContainerLowest = Color(0xFF0A0F0D), surfaceContainerLow = Color(0xFF171D1A),
    surfaceContainer = Color(0xFF1B211E), surfaceContainerHigh = Color(0xFF252B28),
    surfaceContainerHighest = Color(0xFF303633),
    onSurface = Color(0xFFDEE4E0), onSurfaceVariant = Color(0xFFBFC9C3),
    outline = Color(0xFF89938E), outlineVariant = Color(0xFF3F4945),
)

@Composable
fun TemaSpese(content: @Composable () -> Unit) {
    val scuro = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val schema = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (scuro) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        scuro -> Scuro
        else -> Chiaro
    }
    MaterialTheme(colorScheme = schema, content = content)
}
