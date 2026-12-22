package com.ltandev.chiakhoan

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF20776C), onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EDE5), onPrimaryContainer = Color(0xFF173C35),
    secondary = Color(0xFF6B5E30), secondaryContainer = Color(0xFFF4E9B7),
    background = Color(0xFFF6F7F2), surface = Color(0xFFF6F7F2),
    surfaceVariant = Color(0xFFE7ECE6), onSurface = Color(0xFF182C3D),
    onSurfaceVariant = Color(0xFF53656B), outline = Color(0xFF758783),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF91CFB7), onPrimary = Color(0xFF11392F),
    primaryContainer = Color(0xFF234C41), onPrimaryContainer = Color(0xFFD8EEE3),
    secondary = Color(0xFFE8CF69), secondaryContainer = Color(0xFF4D4526),
    background = Color(0xFF12212B), surface = Color(0xFF12212B),
    surfaceVariant = Color(0xFF263A43), onSurface = Color(0xFFE7EFEF),
    onSurfaceVariant = Color(0xFFB6C6CA), outline = Color(0xFF8C9C9B),
)
@Composable fun ChiaKhoanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
