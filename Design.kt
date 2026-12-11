package app.chatme.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/* ---------------------------------------------------------------- 配色 */

/**
 * 是否启用 com.kyant.backdrop 的真实背景折射。
 * 该库依赖 GraphicsLayer 录制 + RenderEffect/RuntimeShader，在部分设备上 drawBackdrop
 * 会静默不绘制（真机实测出现过），导致面板"消失"。关闭后走自绘玻璃，表现一致。
 */
const val USE_REAL_BACKDROP = true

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


/* ---------------------------------------------------------------- 自绘液态玻璃 */

/**
 * 不依赖 com.kyant.backdrop 的折射实现：
 * 把背景内容录进一个 GraphicsLayer，在面板里放大 1.06 倍绘制 —— 边缘产生真实的位移（鼓包），
 * 再叠一层底色和描边就是"玻璃"。放大倍率越高，折射越夸张。
 */
@Stable
class LiquidGlassState internal constructor(val layer: androidx.compose.ui.graphics.layer.GraphicsLayer) {
    internal var panelTop: Float = 0f
}

@Composable
fun rememberLiquidGlass(): LiquidGlassState {
    val layer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    return remember(layer) { LiquidGlassState(layer) }
}

/** 记录背景：加在内容容器上（对话页的列表）。 */
fun Modifier.recordBackdrop(state: LiquidGlassState): Modifier = this.drawWithContent {
    val w = drawContext.size.width.toInt()
    val h = drawContext.size.height.toInt()
    if (w > 0 && h > 0) {
        state.layer.record(
            density = drawContext.density,
            layoutDirection = drawContext.layoutDirection,
            size = IntSize(w, h),
        ) {
            this@drawWithContent.drawContent()
        }
    }
    drawLayer(state.layer)
}

/** 玻璃面：放大绘制录好的背景 + 底色 + 描边。 */
fun Modifier.liquidGlass(
    state: LiquidGlassState,
    shape: Shape,
    tintAlpha: Float = 0.46f,
    magnification: Float = 1.06f,
    borderAlpha: Float = 0.34f,
): Modifier = this
    .clip(shape)
    .onGloballyPositioned { coords ->
        state.panelTop = coords.positionInRoot().y
    }
    .drawBehind {
        val offsetY = state.panelTop
        val cx = size.width / 2f
        val cy = size.height / 2f
        withTransform({
            translate(0f, -offsetY)
        }) {
            scale(
                scaleX = magnification,
                scaleY = magnification,
                pivot = androidx.compose.ui.geometry.Offset(cx, cy + offsetY),
            ) {
                drawLayer(state.layer)
            }
        }
        drawRect(ChatColors.Background.copy(alpha = tintAlpha))
    }
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = borderAlpha), Color.White.copy(alpha = 0.06f))
        ),
        shape = shape,
    )

/* ---------------------------------------------------------------- 玻璃拟态 */

/**
 * 半透明玻璃表面：竖向白色渐变 + 高光描边 + 圆角。
 *
 * Android 没有"模糊背后内容"的公开 API（Modifier.blur 模糊的是自己），
 * 所以在深色辉光背景上用透明度 + 高光模拟玻璃质感，性能开销可以忽略。
 */
fun Modifier.glass(
    shape: Shape,
    strength: Float = 1f,
    tint: Color = Color.White,
    borderAlpha: Float = 0.55f,
    sheen: Boolean = true,
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                tint.copy(alpha = 0.115f * strength),
                tint.copy(alpha = 0.048f * strength),
            )
        )
    )
    .drawBehind {
        if (sheen) {
            // 顶部液态高光：模拟光线在弧面顶端的反射带
            drawRect(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to tint.copy(alpha = 0.07f * strength),
                        0.5f to tint.copy(alpha = 0.015f * strength),
                        1f to Color.Transparent,
                    ),
                    endY = size.height * 0.55f,
                )
            )
        }
    }
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(tint.copy(alpha = borderAlpha * strength), tint.copy(alpha = 0.07f * strength))
        ),
        shape = shape,
    )

/** 深色玻璃：深色底 + 白色描边，适合深色主题下的悬浮面板。 */
fun Modifier.darkGlass(shape: Shape, alpha: Float = 0.80f): Modifier = this
    .clip(shape)
    .background(ChatColors.Surface.copy(alpha = alpha))
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.06f))
        ),
        shape = shape,
    )

/** 顶部高光：模拟光线打在弧面上的亮边。 */
fun Modifier.specular(shape: Shape, alpha: Float = 0.16f): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = alpha),
                0.45f to Color.White.copy(alpha = 0f),
            )
        )
    )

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
    val shape = CircleShape
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .then(
                if (filled) {
                    Modifier
                        .clip(shape)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF8E7DFF), ChatColors.AccentDeep)),
                            shape,
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f)),
                            ),
                            shape,
                        )
                        .specular(shape, 0.22f)
                } else {
                    Modifier
                        .shadow(10.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                        .glass(shape)
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (filled) Color.White else ChatColors.TextSecondary,
        ) {
            content()
        }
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
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .glass(shape, strength = 0.9f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(start = 12.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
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

/* ---------------------------------------------------------------- 输入栏 */

/**
 * 全局统一的玻璃高光：1.4dp 线宽、8dp 模糊、45° 入射角、falloff 1.2。
 * 顶栏岛、底栏共用，保证同一块玻璃的观感。
 */
private val GlassHighlight: Highlight = Highlight(
    width = 1.4.dp,
    blurRadius = 8.dp,
    alpha = 1f,
    style = HighlightStyle.Default(angle = 45f, falloff = 1.2f),
)

/**
 * 液态玻璃面板：有 backdrop 走真实折射，没有时退回半透明仿真。
 * 顶栏、底栏、悬浮按钮组共用，保证材质一致。
 */
@Composable
fun GlassBar(
    backdrop: Backdrop? = null,
    liquid: LiquidGlassState? = null,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    surfaceAlpha: Float = 0.30f,
    magnification: Float = 1.06f,
    refraction: Float = 76f,
    refractionBandFrac: Float = 34f,
    blurRadius: Float = 8f,      // px
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            // 兜底底色：即使 drawBackdrop 在某些设备上没画出来，面板也不会"消失"
            .drawBehind {
                drawRoundRect(
                    color = ChatColors.Background.copy(alpha = surfaceAlpha * 0.85f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = 26.dp.toPx(),
                        y = 26.dp.toPx(),
                    ),
                )
            }
            .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .then(
            if (backdrop != null && USE_REAL_BACKDROP) {
                Modifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        // 上一版（厚玻璃）：vibrancy + 像素制 8 / 34·76
                        vibrancy()
                        blur(radius = blurRadius)
                        lens(
                            refractionHeight = refractionBandFrac,
                            refractionAmount = refraction,
                            depthEffect = true,
                            chromaticAberration = true,
                        )
                    },
                    highlight = { GlassHighlight },
                    shadow = { Shadow.Default },
                    innerShadow = { InnerShadow.Default },
                    onDrawSurface = {
                        drawRect(ChatColors.Background.copy(alpha = surfaceAlpha))
                    },
                )
            } else {
                Modifier
                    .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .darkGlass(shape, alpha = 0.84f)
            }
        ),
    ) {
        content()
    }
}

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
    backdrop: Backdrop? = null,
    liquid: LiquidGlassState? = null,
    magnification: Float = 1.06f,
) {
    val barShape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .drawBehind {
                drawRoundRect(
                    color = ChatColors.Background.copy(alpha = 0.34f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = 28.dp.toPx(),
                        y = 28.dp.toPx(),
                    ),
                )
            }
            .then(
                if (backdrop != null && USE_REAL_BACKDROP) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { barShape },
                        effects = {
                            vibrancy()
                            blur(radius = 8f)
                            lens(
                                refractionHeight = 34f,
                                refractionAmount = 76f,
                                depthEffect = true,
                                chromaticAberration = true,
                            )
                        },
                        highlight = { GlassHighlight },
                        shadow = { Shadow.Default },
                        innerShadow = { InnerShadow.Default },
                        onDrawSurface = {
                            drawRect(ChatColors.Background.copy(alpha = 0.30f))
                        },
                    )
                } else {
                    Modifier
                        .shadow(16.dp, barShape, ambientColor = Color.Black, spotColor = Color.Black)
                        .darkGlass(barShape, alpha = 0.80f)
                }
            ),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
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
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(max = 120.dp)
                        .glass(RoundedCornerShape(22.dp), strength = 1.15f),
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
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .glass(shape, strength = 1.1f)
            .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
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
