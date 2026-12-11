package app.chatme.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/* ---------------------------------------------------------------- 配色 */

object ChatColors {
    val Background = Color(0xFF08080C)
    val Surface = Color(0xFF12121A)
    val SurfaceHigh = Color(0xFF16161E)
    val Border = Color(0xFF242433)
    val BorderSoft = Color(0xFF1C1C26)

    val Accent = Color(0xFF7C6CFF)
    val AccentDeep = Color(0xFF6C5CE7)
    val AccentSoft = Color(0xFFB9AEFF)

    val GlowViolet = Color(0xFF6C5CE7)
    val GlowCyan = Color(0xFF00BEDC)

    val TextPrimary = Color(0xFFF2F2F8)
    val TextSecondary = Color(0xFFB9B9C9)
    val TextMuted = Color(0xFF8C8C9E)
    val TextFaint = Color(0xFF6B6B7C)

    val Danger = Color(0xFFFF6B6B)
    val BubbleIn = Color(0xFF16161E)
    val BubbleOut = Color(0xFF7C6CFF)
}

/** 模型看图能力 -> 文案（与 ChatViewModel 里的取值一致）。 */
internal fun visionLabel(vision: String?): String = when (vision) {
    "YES" -> "可看图"
    "NO" -> "仅文字"
    else -> "看图未确认"
}

/* ---------------------------------------------------------------- 背景 */

/** 深色底 + 紫/青辉光，给任意容器当背景用（对话页也用这个）。 */
fun Modifier.chatGlow(): Modifier = this
    .background(ChatColors.Background)
    .drawBehind {
        drawRect(
            Brush.radialGradient(
                colors = listOf(ChatColors.GlowViolet.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(size.width * 0.92f, size.height * 0.06f),
                radius = size.width * 0.85f,
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(ChatColors.GlowCyan.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.05f, size.height * 0.42f),
                radius = size.width * 0.6f,
            )
        )
    }

@Composable
fun GlowBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.chatGlow()) {
        content()
    }
}

/* ---------------------------------------------------------------- 头像 */

@Composable
fun Avatar(label: String, size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(Brush.linearGradient(listOf(ChatColors.Accent, ChatColors.AccentDeep)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label.take(1).lowercase(),
            color = Color.White,
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/* ---------------------------------------------------------------- 圆形按钮 */

@Composable
fun RoundButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = if (filled) ChatColors.Accent else ChatColors.SurfaceHigh,
        contentColor = if (filled) Color.White else ChatColors.TextSecondary,
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/* ---------------------------------------------------------------- 已读双勾 */

@Composable
fun Ticks(color: Color = ChatColors.AccentSoft, modifier: Modifier = Modifier) {
    Canvas(modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.04f, h * 0.52f)
                lineTo(w * 0.30f, h * 0.80f)
                lineTo(w * 0.62f, h * 0.24f)
            },
            color = color,
            style = stroke,
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.40f, h * 0.52f)
                lineTo(w * 0.66f, h * 0.80f)
                lineTo(w * 0.98f, h * 0.24f)
            },
            color = color,
            style = stroke,
        )
    }
}

/* ---------------------------------------------------------------- 模型胶囊 */

@Composable
fun ModelChip(
    label: String,
    hint: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        modifier = modifier.minimumInteractiveComponentSize().clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = ChatColors.SurfaceHigh,
        border = BorderStroke(1.dp, ChatColors.Border),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(9.dp).background(ChatColors.Accent, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = ChatColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!hint.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(hint, color = ChatColors.TextMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = ChatColors.TextMuted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/* ---------------------------------------------------------------- 输入栏 */

/**
 * Telegram 式输入栏：左侧附件（图片 / 文件），中间输入框，右侧发送或停止。
 * 待发送的附件以小卡片形式显示在输入框上方。
 */
@Composable
fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    sending: Boolean,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "消息",
    pending: List<PendingFile> = emptyList(),
    onRemovePending: (String) -> Unit = {},
    onPreviewPending: (PendingFile) -> Unit = {},
    hint: String? = null,
    showAttach: Boolean = true,
) {
    Surface(color = ChatColors.Background, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (pending.isNotEmpty() || !hint.isNullOrBlank()) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    pending.forEach { file ->
                        PendingChip(file, onRemove = { onRemovePending(file.path) }, onPreview = { onPreviewPending(file) })
                    }
                    if (!hint.isNullOrBlank()) {
                        Text(
                            hint,
                            color = ChatColors.TextFaint,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                if (showAttach) {
                    RoundButton(onClick = onPickImage, enabled = enabled) {
                        Icon(Icons.Filled.Image, contentDescription = "加载图片", modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    RoundButton(onClick = onPickFile, enabled = enabled) {
                        Icon(Icons.Filled.Add, contentDescription = "加载文件", modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Surface(
                    modifier = Modifier.weight(1f).heightIn(max = 120.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = ChatColors.SurfaceHigh,
                    border = BorderStroke(1.dp, ChatColors.BorderSoft),
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        textStyle = TextStyle(color = ChatColors.TextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(ChatColors.Accent),
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (value.isNotBlank()) onSend() }),
                        decorationBox = { inner ->
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                if (value.isEmpty()) {
                                    Text(placeholder, color = ChatColors.TextFaint, fontSize = 14.sp)
                                }
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.width(8.dp))
                RoundButton(
                    onClick = if (sending) onStop else onSend,
                    filled = true,
                    enabled = sending || (enabled && value.isNotBlank()),
                ) {
                    if (sending) StopGlyph() else SendGlyph()
                }
            }
        }
    }
}

@Composable
private fun PendingChip(file: PendingFile, onRemove: () -> Unit, onPreview: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ChatColors.SurfaceHigh,
        border = BorderStroke(1.dp, ChatColors.Border),
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                file.name,
                color = ChatColors.TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(96.dp).clickable(onClick = onPreview),
            )
            Icon(
                Icons.Filled.Close,
                contentDescription = "移除附件",
                tint = ChatColors.TextMuted,
                modifier = Modifier.size(14.dp).clickable(onClick = onRemove),
            )
        }
    }
}

@Composable
private fun SendGlyph() {
    Canvas(Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        drawLine(Color.White, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.84f), w * 0.11f, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.16f, h * 0.5f), Offset(w * 0.5f, h * 0.16f), w * 0.11f, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.84f, h * 0.5f), Offset(w * 0.5f, h * 0.16f), w * 0.11f, StrokeCap.Round)
    }
}

@Composable
private fun StopGlyph() {
    Box(Modifier.size(12.dp).background(Color.White, RoundedCornerShape(3.dp)))
}

/* ---------------------------------------------------------------- 时间 */

private val clockFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val monthDayFormatter = DateTimeFormatter.ofPattern("M月d日")
private val weekdayFormatter = DateTimeFormatter.ofPattern("EEEE")

internal fun formatClock(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(clockFormatter)

internal fun dayLabel(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = java.time.LocalDate.now(zone)
    return when {
        date == today -> "今天"
        date == today.minusDays(1) -> "昨天"
        date.isAfter(today.minusDays(7)) -> date.format(weekdayFormatter)
        else -> date.format(monthDayFormatter)
    }
}

internal fun sameDay(a: Long, b: Long): Boolean {
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(a).atZone(zone).toLocalDate() == Instant.ofEpochMilli(b).atZone(zone).toLocalDate()
}

internal fun relativeTime(millis: Long): String {
    val diff = System.currentTimeMillis() - millis
    val minute = 60_000L
    return when {
        diff < minute -> "刚刚"
        diff < 60 * minute -> "${diff / minute} 分钟前"
        diff < 24 * 60 * minute -> "${diff / (60 * minute)} 小时前"
        diff < 7 * 24 * 60 * minute -> "${diff / (24 * 60 * minute)} 天前"
        else -> Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(monthDayFormatter)
    }
}
