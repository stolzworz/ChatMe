package app.chatme.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * B 方案（深色沉浸）。
 *
 * 整套界面固定使用深色，避免浅色模式下新气泡/辉光背景失效。
 * 需要浅色主题时，把 colorScheme 换成 lightColorScheme 的对应色值即可，
 * 但 ChatColors.* 是硬编码的，还需要一并调整。
 */
private val scheme = darkColorScheme(
    primary = ChatColors.Accent,
    onPrimary = Color.White,
    primaryContainer = ChatColors.SurfaceHigh,
    onPrimaryContainer = ChatColors.TextPrimary,
    secondary = ChatColors.AccentSoft,
    background = ChatColors.Background,
    onBackground = ChatColors.TextPrimary,
    surface = ChatColors.Surface,
    onSurface = ChatColors.TextPrimary,
    surfaceVariant = ChatColors.SurfaceHigh,
    onSurfaceVariant = ChatColors.TextSecondary,
    outline = ChatColors.Border,
    outlineVariant = ChatColors.Border,
    error = ChatColors.Danger,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 27.sp, fontWeight = FontWeight.Bold, color = ChatColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ChatColors.TextPrimary),
    bodyLarge = TextStyle(fontSize = 14.sp, color = ChatColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 13.5.sp, color = ChatColors.TextPrimary),
    labelSmall = TextStyle(fontSize = 11.sp, color = ChatColors.TextFaint),
)

@Composable
fun ChatMeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        shapes = shapes,
        typography = typography,
        content = content,
    )
}
