package app.chatme.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import app.chatme.data.AttachmentEntity
import app.chatme.data.BranchInfo
import app.chatme.data.MessageEntity
import kotlin.coroutines.cancellation.CancellationException

private sealed interface PendingVisionAction {
    data object Send : PendingVisionAction
    data class Edit(val messageId: String, val text: String) : PendingVisionAction
    data class Regenerate(val assistantMessageId: String) : PendingVisionAction
}

@Composable
fun ChatScreen(
    state: ChatState,
    modifier: Modifier = Modifier,
    onSend: () -> Unit,
    onDraft: (String) -> Unit,
    onStop: () -> Unit,
    onPickModel: () -> Unit,
    onAttach: (String, Context, List<Uri>, Boolean) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onConfigureDocument: (String, PdfMode, String) -> Unit,
    onConfirmedSend: () -> Unit,
    onEditMessage: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onRegenerate: (String, Boolean) -> Unit = { _, _ -> },
    onSwitchBranch: (String) -> Unit = {},
    onDeleteMessage: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onSettings: () -> Unit = {},
    onCycleEffort: () -> Unit = {},
    onBackProgress: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    var imageSession by remember { mutableStateOf(state.sessionKey) }
    var fileSession by remember { mutableStateOf(state.sessionKey) }
    var pendingVisionAction by remember(state.sessionKey) { mutableStateOf<PendingVisionAction?>(null) }
    var editingMessage by remember(state.sessionKey) { mutableStateOf<MessageEntity?>(null) }
    var editText by remember(state.sessionKey) { mutableStateOf("") }
    var deletingMessage by remember(state.sessionKey) { mutableStateOf<MessageEntity?>(null) }
    var previewPendingPath by remember(state.sessionKey) { mutableStateOf<String?>(null) }
    var previewHistory by remember(state.sessionKey) { mutableStateOf<PendingFile?>(null) }
    val images = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_FILES)) { uris ->
        onAttach(imageSession, context.applicationContext, uris, true)
    }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        onAttach(fileSession, context.applicationContext, uris, false)
    }
    val canMutateHistory = !state.sending && !state.loading && !state.recovering && !state.importing
    val busy = state.loading || state.recovering || state.importing

    // 系统返回：支持预测式返回手势（Android 13+ 会实时预览，低版本退化为普通返回）
    PredictiveBackHandler(enabled = true) { progress ->
        try {
            progress.collect { event -> onBackProgress(event.progress) }
            onBackProgress(0f)
            onBack()
        } catch (cancelled: CancellationException) {
            onBackProgress(0f)
            throw cancelled
        }
    }

    val listState = rememberLazyListState()
    val backdrop = rememberLayerBackdrop()
    val liquid = rememberLiquidGlass()
    LaunchedEffect(state.messages.size, state.sending) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val sendOrConfirm: () -> Unit = {
        val ids = ChatViewModel.includedHistory(state.messages).map { it.id }.toSet()
        val needsConfirmation = state.model?.vision == "UNKNOWN" &&
            (state.pending.any { it.attachedImages().isNotEmpty() } ||
                state.attachments.any { it.messageId in ids && it.mime.startsWith("image/") })
        if (needsConfirmation) pendingVisionAction = PendingVisionAction.Send else onSend()
    }

    Box(modifier.fillMaxSize().chatGlow()) {
        // 消息列表铺满整屏（含状态栏区域）：内容会从悬浮顶栏 / 底栏下面穿过
        LazyColumn(
            modifier = Modifier.fillMaxSize().layerBackdrop(backdrop),
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                // 顶部占位：状态栏 inset + 悬浮顶栏高度，适配不同机型
                Spacer(Modifier.fillMaxWidth().statusBarsPadding().height(84.dp))
            }
            if (state.messages.isEmpty()) {
                item { EmptyThread(state, onPickModel) }
            }
            itemsIndexed(state.messages, key = { _, m -> m.id }) { index, message ->
                val showDay = index == 0 || !sameDay(state.messages[index - 1].createdAt, message.createdAt)
                Column {
                    if (showDay) DayPill(dayLabel(message.createdAt))
                    MessageItem(
                        message = message,
                        branch = state.branches[message.id],
                        attachments = state.attachments.filter { it.messageId == message.id },
                        canMutateHistory = canMutateHistory,
                        streaming = state.sending && index == state.messages.lastIndex,
                        onCopy = { text ->
                            copyToClipboard(context, if (message.role == "user") "message" else "reply", text)
                            Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                        },
                        onCopyCode = { code ->
                            copyToClipboard(context, "code", code)
                            Toast.makeText(context, "已复制代码", Toast.LENGTH_SHORT).show()
                        },
                        onEdit = { editingMessage = message; editText = message.text },
                        onRegenerate = {
                            val userPrefix = state.messages.takeWhile { it.id != message.id }
                            val ids = ChatViewModel.includedHistory(userPrefix).map { it.id }.toSet()
                            val needsConfirm = state.model?.vision == "UNKNOWN" &&
                                state.attachments.any { it.messageId in ids && it.mime.startsWith("image/") }
                            if (needsConfirm) {
                                pendingVisionAction = PendingVisionAction.Regenerate(message.id)
                            } else {
                                onRegenerate(message.id, false)
                            }
                        },
                        onDelete = { deletingMessage = message },
                        onPreviewAttachment = { attachment ->
                            previewHistory = PendingFile(attachment.name, attachment.mime, attachment.localPath)
                        },
                        onSwitchBranch = onSwitchBranch,
                    )
                }
            }
            if (state.sending) {
                item { TypingIndicator() }
            }
        }

        // 顶部渐隐：状态栏与悬浮栏下方的内容淡出，避免和栏内文字打架
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(120.dp)
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to ChatColors.Background.copy(alpha = 0.62f),
                            0.5f to ChatColors.Background.copy(alpha = 0.30f),
                            1f to Color.Transparent,
                        )
                    )
                },
        )

        // 悬浮顶栏：与底栏同材质，消息从它下面滑过时产生折射
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Column {
                    ThreadHeader(
                        backdrop = backdrop,
                        liquid = liquid,
                        title = state.conversationTitle.ifBlank { "meme" },
                        subtitle = when {
                            state.sending -> "正在输入…"
                            state.model != null -> listOfNotNull(
                                state.providerName.ifBlank { null },
                                state.model?.displayName,
                            ).joinToString(" · ")
                            else -> "未选择模型"
                        },
                        subtitleHighlight = state.sending,
                        effort = state.effort,
                        onBack = onBack,
                        onSettings = onSettings,
                        onPickModel = onPickModel,
                        onCycleEffort = onCycleEffort,
                        modelEnabled = !state.loading,
                    )
                if (state.notice.isNotBlank()) {
                    Text(
                        state.notice,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .glass(RoundedCornerShape(12.dp), strength = 1f)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        color = ChatColors.TextMuted,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        // 底部渐隐：内容进入底栏前淡出
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(140.dp)
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.5f to ChatColors.Background.copy(alpha = 0.26f),
                            1f to ChatColors.Background.copy(alpha = 0.55f),
                        )
                    )
                },
        )

        // 悬浮底栏：真实的背景模糊（backdrop 记录层 → drawBackdrop 模糊绘制）
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(top = 12.dp),
        ) {
            Composer(
                value = state.draft,
                onValueChange = onDraft,
                onSend = sendOrConfirm,
                onStop = onStop,
                sending = state.sending,
                onPickImage = {
                    imageSession = state.sessionKey
                    images.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickFile = {
                    fileSession = state.sessionKey
                    files.launch(arrayOf("*/*"))
                },
                enabled = !busy,
                placeholder = "给 meme 发消息",
                pending = state.pending,
                onRemovePending = onRemoveAttachment,
                onPreviewPending = { previewPendingPath = it.path },
                hint = pendingHint(state),
                backdrop = backdrop,
            )
        }
    }

    pendingVisionAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingVisionAction = null },
            title = { Text("确认附件限制") },
            text = { Text("本次请求包含当前或历史图片，但模型看图能力未确认，可能拒绝图片；不会自动切换模型。确认后继续发送？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingVisionAction = null
                    when (action) {
                        PendingVisionAction.Send -> onConfirmedSend()
                        is PendingVisionAction.Edit -> onEditMessage(action.messageId, action.text, true)
                        is PendingVisionAction.Regenerate -> onRegenerate(action.assistantMessageId, true)
                    }
                }) { Text("确认发送") }
            },
            dismissButton = { TextButton(onClick = { pendingVisionAction = null }) { Text("取消") } },
        )
    }
    editingMessage?.let { message ->
        val hasAttachments = state.attachments.any { it.messageId == message.id }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("编辑问题并重新生成") },
            text = {
                Column {
                    Text(
                        "原问题及其后续回复会保留为独立分支，可随时切回。",
                        fontSize = 12.sp,
                        color = ChatColors.TextMuted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 8,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editText.isNotBlank() || hasAttachments,
                    onClick = {
                        val submitted = editText
                        editingMessage = null
                        val ancestorPrefix = state.messages.takeWhile { it.id != message.id }
                        val ids = ChatViewModel.includedHistory(ancestorPrefix).map { it.id }.toSet() + message.id
                        val needsConfirm = state.model?.vision == "UNKNOWN" &&
                            state.attachments.any { it.messageId in ids && it.mime.startsWith("image/") }
                        if (needsConfirm) {
                            pendingVisionAction = PendingVisionAction.Edit(message.id, submitted)
                        } else {
                            onEditMessage(message.id, submitted, false)
                        }
                    },
                ) { Text("发送新分支") }
            },
            dismissButton = { TextButton(onClick = { editingMessage = null }) { Text("取消") } },
        )
    }
    deletingMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { deletingMessage = null },
            title = { Text("删除消息") },
            text = { Text("将删除此消息及其后续分支回复，其他分支不受影响。确定删除？") },
            confirmButton = {
                TextButton(onClick = {
                    val targetId = message.id
                    deletingMessage = null
                    onDeleteMessage(targetId)
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { deletingMessage = null }) { Text("取消") } },
        )
    }
    previewPendingPath?.let { path ->
        val file = state.pending.firstOrNull { it.path == path }
        if (file == null) {
            previewPendingPath = null
        } else {
            AttachmentPreview(
                file = file,
                editable = file.doc != null && !state.sending,
                busy = state.importing,
                onConfigure = { mode, range -> onConfigureDocument(file.path, mode, range) },
                onClose = { previewPendingPath = null },
            )
        }
    }
    previewHistory?.let { AttachmentPreview(it) { previewHistory = null } }
}

/* ---------------------------------------------------------------- 顶栏 */

@Composable
private fun ThreadHeader(
    backdrop: com.kyant.backdrop.Backdrop?,
    liquid: LiquidGlassState?,
    title: String,
    subtitle: String,
    subtitleHighlight: Boolean,
    effort: String,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onPickModel: () -> Unit,
    onCycleEffort: () -> Unit,
    modelEnabled: Boolean,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 返回岛
        GlassBar(
            backdrop = backdrop,
            shape = CircleShape,
            surfaceAlpha = 0.30f,
            refraction = 76f,
            refractionBandFrac = 34f,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = ChatColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 标题岛（点击换模型）
        GlassBar(
            backdrop = backdrop,
            shape = RoundedCornerShape(22.dp),
            surfaceAlpha = 0.30f,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = modelEnabled, onClick = onPickModel)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    title,
                    color = ChatColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    color = if (subtitleHighlight) ChatColors.AccentSoft else ChatColors.TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 操作岛（档位 + 设置）
        GlassBar(
            backdrop = backdrop,
            shape = RoundedCornerShape(22.dp),
            surfaceAlpha = 0.30f,
        ) {
            Row(
                Modifier.padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    effortLabel(effort),
                    color = ChatColors.TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    modifier = Modifier.clickable(onClick = onCycleEffort),
                )
                IconButton(onClick = onSettings, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "设置",
                        tint = ChatColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/* ---------------------------------------------------------------- 日期 */

@Composable
private fun DayPill(label: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(11.dp), color = ChatColors.SurfaceHigh) {
            Text(
                label,
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                color = ChatColors.TextMuted,
                fontSize = 11.sp,
            )
        }
    }
}

/* ---------------------------------------------------------------- 消息 */

@Composable
private fun MessageItem(
    message: MessageEntity,
    branch: BranchInfo?,
    attachments: List<AttachmentEntity>,
    canMutateHistory: Boolean,
    streaming: Boolean,
    onCopy: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit,
    onPreviewAttachment: (AttachmentEntity) -> Unit,
    onSwitchBranch: (String) -> Unit,
) {
    val outgoing = message.role == "user"
    val shape = if (outgoing) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp)
    }
    val statusHint = when (message.status) {
        "failed" -> "[失败，此轮不会进入后续请求]"
        "stopped" -> "[已停止]"
        "interrupted" -> "[已中断，此轮不会进入后续请求]"
        else -> ""
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start,
    ) {
        if (branch != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 2.dp),
            ) {
                BranchArrow(Icons.Filled.ChevronLeft, "上一分支", branch.canPrev && canMutateHistory) {
                    branch.prevId?.let(onSwitchBranch)
                }
                Text(
                    "${branch.currentIndex + 1}/${branch.count}",
                    color = ChatColors.TextFaint,
                    fontSize = 10.sp,
                )
                BranchArrow(Icons.Filled.ChevronRight, "下一分支", branch.canNext && canMutateHistory) {
                    branch.nextId?.let(onSwitchBranch)
                }
            }
        }

        if (outgoing) {
            Surface(
                modifier = Modifier.widthIn(max = 320.dp),
                shape = shape,
                color = ChatColors.BubbleOut,
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    MessageBody(
                        message = message,
                        attachments = attachments,
                        outgoing = true,
                        statusHint = statusHint,
                        onCopyCode = onCopyCode,
                        onPreviewAttachment = onPreviewAttachment,
                    )
                }
            }
        } else {
            // 助手回复不套气泡：直接铺在背景上
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            ) {
                MessageBody(
                    message = message,
                    attachments = attachments,
                    outgoing = false,
                    statusHint = statusHint,
                    onCopyCode = onCopyCode,
                    onPreviewAttachment = onPreviewAttachment,
                )
            }
        }

        Row(
            Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (message.text.isNotEmpty()) {
                MessageAction("复制", Icons.Filled.ContentCopy) { onCopy(message.text) }
            }
            if (outgoing) {
                MessageAction("编辑", Icons.Filled.Edit, enabled = canMutateHistory) { onEdit() }
            } else if (!streaming) {
                MessageAction(
                    if (message.status == "failed" || message.status == "interrupted") "重试" else "重生成",
                    Icons.Filled.Refresh,
                    enabled = canMutateHistory,
                ) { onRegenerate() }
            }
            MessageAction("删除", Icons.Filled.DeleteOutline, enabled = canMutateHistory) { onDelete() }
        }
    }
}

@Composable
private fun MessageBody(
    message: MessageEntity,
    attachments: List<AttachmentEntity>,
    outgoing: Boolean,
    statusHint: String,
    onCopyCode: (String) -> Unit,
    onPreviewAttachment: (AttachmentEntity) -> Unit,
) {
    if (!outgoing && message.reasoning.isNotBlank()) {
        ReasoningCard(reasoning = message.reasoning, streaming = message.status == "streaming")
    }

    if (outgoing) {
        if (message.text.isNotEmpty()) {
            SelectionContainer {
                Text(message.text, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    } else {
        if (message.text.isNotEmpty()) {
            MessageMarkdown(text = message.text, onCopyCode = onCopyCode)
        } else if (message.status == "streaming" && message.reasoning.isBlank()) {
            Text("正在生成…", color = ChatColors.TextMuted, fontSize = 13.sp)
        }
    }

    attachments.forEach { attachment ->
        Text(
            "📎 ${attachment.name}",
            color = if (outgoing) Color.White.copy(alpha = 0.9f) else ChatColors.AccentSoft,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(top = 4.dp)
                .clickable { onPreviewAttachment(attachment) },
        )
    }

    if (statusHint.isNotEmpty()) {
        Text(
            statusHint,
            color = if (message.status == "stopped") ChatColors.TextMuted else ChatColors.Danger,
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 3.dp),
        )
    }

    Row(
        Modifier.fillMaxWidth().padding(top = 3.dp),
        horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatClock(message.createdAt),
            color = if (outgoing) Color.White.copy(alpha = 0.72f) else ChatColors.TextFaint,
            fontSize = 9.5.sp,
        )
        if (outgoing) {
            Spacer(Modifier.width(4.dp))
            Ticks(color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun BranchArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Icon(
        icon,
        contentDescription = label,
        tint = if (enabled) ChatColors.TextSecondary else ChatColors.TextFaint.copy(alpha = 0.4f),
        modifier = Modifier.size(18.dp).minimumInteractiveComponentSize().clickable(enabled = enabled, onClick = onClick),
    )
}

@Composable
private fun MessageAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) ChatColors.TextFaint else ChatColors.TextFaint.copy(alpha = 0.35f),
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            label,
            color = if (enabled) ChatColors.TextFaint else ChatColors.TextFaint.copy(alpha = 0.35f),
            fontSize = 10.sp,
        )
    }
}

/* ---------------------------------------------------------------- 空态 */

@Composable
private fun EmptyThread(state: ChatState, onPickModel: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 60.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar("m", size = 64.dp)
        Spacer(Modifier.height(14.dp))
        Text("和 meme 打个招呼", color = ChatColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("当前模型", color = ChatColors.TextFaint, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        ModelChip(
            label = state.model?.displayName ?: "选择模型",
            hint = state.model?.let { visionLabel(it.vision) },
            onClick = onPickModel,
            enabled = !state.loading,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "输入框支持图片、PDF、DOCX 与纯文本附件",
            color = ChatColors.TextFaint,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TypingIndicator() {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp, bottom = 4.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ChatColors.BubbleIn,
            border = BorderStroke(1.dp, ChatColors.BorderSoft),
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(ChatColors.Accent, RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(6.dp).background(ChatColors.Accent.copy(alpha = 0.6f), RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(6.dp).background(ChatColors.Accent.copy(alpha = 0.3f), RoundedCornerShape(3.dp)))
            }
        }
    }
}

/* ---------------------------------------------------------------- 附件文案 */

private fun pendingHint(state: ChatState): String? {
    if (state.pending.isEmpty() && !state.importing) return null
    if (state.importing) return "正在读取附件…"
    val blocked = state.pending.firstNotNullOfOrNull { file ->
        val doc = file.doc ?: return@firstNotNullOfOrNull null
        if (!doc.ready) doc.blockingReason else doc.notes.firstOrNull()
    }
    return blocked
}

private fun effortLabel(effort: String): String = when (effort.lowercase()) {
    "", "none", "default" -> "默认档"
    "low" -> "低"
    "medium", "mid" -> "中"
    "high" -> "高"
    else -> effort
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}
