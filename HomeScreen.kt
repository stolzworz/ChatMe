package app.chatme.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.time.LocalTime

/**
 * 首页（B 方案：深色沉浸）。
 *
 * 数据全部来自 ChatState，动作透传到 ChatViewModel。
 */
@Composable
fun ChatMeHome(
    state: ChatState,
    onMenu: () -> Unit,
    onSettings: () -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onPickModel: () -> Unit,
    onQuickAsk: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberLayerBackdrop()
    val conversations = state.conversations.sortedByDescending { it.updatedAt }.take(6)
    val busy = state.loading || state.recovering || state.importing

    GlowBackground(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().layerBackdrop(backdrop),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 86.dp, bottom = 104.dp),
            ) {
                item { Spacer(Modifier.height(10.dp)) }
                item { Greeting() }

                item { Spacer(Modifier.height(18.dp)) }
                item {
                    ModelChip(
                        label = state.model?.displayName ?: "选择模型",
                        hint = state.model?.let { visionLabel(it.vision) },
                        onClick = onPickModel,
                        enabled = !state.loading,
                    )
                }

                if (state.notice.isNotBlank()) {
                    item { Spacer(Modifier.height(12.dp)) }
                    item {
                        Text(
                            state.notice,
                            color = ChatColors.TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item { Spacer(Modifier.height(26.dp)) }
                item { SectionTitle("试试这些") }
                item { Spacer(Modifier.height(12.dp)) }
                item { SuggestionGrid(onQuickAsk) }

                item { Spacer(Modifier.height(24.dp)) }
                item {
                    SectionTitle(
                        title = "最近对话",
                        action = if (conversations.isEmpty()) null else "全部",
                        onAction = onMenu,
                    )
                }
                item { Spacer(Modifier.height(4.dp)) }

                if (conversations.isEmpty()) {
                    item { EmptyHint(state.loading) }
                } else {
                    items(conversations.size) { index ->
                        val conversation = conversations[index]
                        ConversationRow(
                            title = conversation.title.orEmpty().ifBlank { "未命名对话" },
                            subtitle = relativeTime(conversation.updatedAt),
                            onClick = { onOpenConversation(conversation.id) },
                        )
                    }
                }
            }

            // 悬浮顶栏：玻璃材质，内容从它下面滑过
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                GlassBar(backdrop = backdrop, shape = RoundedCornerShape(24.dp), surfaceAlpha = 0.36f) {
                    HomeTopBar(onMenu = onMenu, onSettings = onSettings, onNewChat = onNewChat)
                }
            }

            Composer(
                value = state.draft,
                onValueChange = onDraftChange,
                onSend = onSend,
                onStop = {},
                sending = state.sending,
                onPickImage = {},
                onPickFile = {},
                showAttach = false,
                enabled = !busy,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                placeholder = "输入消息…",
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun HomeTopBar(onMenu: () -> Unit, onSettings: () -> Unit, onNewChat: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMenu, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Menu, contentDescription = "历史", tint = ChatColors.TextPrimary)
        }
        Spacer(Modifier.weight(1f))
        Text("ChatMe", color = ChatColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onSettings, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Settings, contentDescription = "设置", tint = ChatColors.TextSecondary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier.size(38.dp).glass(CircleShape).clickable(onClick = onNewChat),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Add, contentDescription = "快速新建对话", tint = ChatColors.TextPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun Greeting() {
    val hour = LocalTime.now().hour
    val hello = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..18 -> "下午好"
        else -> "晚上好"
    }
    Column {
        Text(hello, color = ChatColors.TextMuted, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "今天想聊点什么？",
            color = ChatColors.TextPrimary,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 34.sp,
        )
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ChatColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                color = ChatColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onAction).padding(4.dp),
            )
        }
    }
}

private data class Suggestion(val glyph: String, val label: String)

@Composable
private fun SuggestionGrid(onQuickAsk: (String) -> Unit) {
    val items = listOf(
        Suggestion("✎", "写一段产品文案"),
        Suggestion("</>", "解释这段代码"),
        Suggestion("文", "翻译并润色"),
        Suggestion("◎", "一起头脑风暴"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { item ->
                    SuggestionCard(item, Modifier.weight(1f)) { onQuickAsk(item.label) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SuggestionCard(item: Suggestion, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(64.dp)
            .glass(RoundedCornerShape(16.dp), strength = 0.85f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(item.glyph, color = ChatColors.AccentSoft, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Text(
            item.label,
            color = ChatColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConversationRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = ChatColors.TextPrimary,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = ChatColors.TextFaint, fontSize = 12.sp)
            }
            Text("›", color = ChatColors.TextFaint, fontSize = 20.sp)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(ChatColors.BorderSoft))
    }
}

@Composable
private fun EmptyHint(loading: Boolean) {
    Text(
        if (loading) "正在读取历史…" else "还没有对话，从上面挑一个开始吧。",
        color = ChatColors.TextFaint,
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 24.dp),
    )
}
