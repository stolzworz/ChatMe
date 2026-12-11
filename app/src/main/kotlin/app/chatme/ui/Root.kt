package app.chatme.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import app.chatme.ChatMeApp

@Composable
fun Root(app: ChatMeApp) {
    val vm: ChatViewModel = viewModel(factory = ChatViewModel.factory(app))
    val state by vm.state.collectAsState()
    var history by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var backProgress by remember { mutableStateOf(0f) }
    val drawerOffset by animateDpAsState(if (settings) 0.dp else 360.dp, label = "settings")

    val inThread = state.conversationId != null || state.messages.isNotEmpty()

    Box(Modifier.fillMaxSize().background(ChatColors.Background)) {
        // 首页常驻在最底层：对话页覆盖其上，预测式返回时它就是预览层
        ChatMeHome(
            state = state,
            onMenu = { history = true },
            onSettings = { settings = true },
            onNewChat = { vm.newChat() },
            onOpenConversation = { id -> vm.open(id) },
            onPickModel = { picking = true },
            onQuickAsk = { text ->
                vm.newChat()
                vm.editDraft(text)
                vm.send()
            },
            onDraftChange = vm::editDraft,
            onSend = {
                val first = state.draft
                vm.newChat()
                vm.editDraft(first)
                vm.send()
            },
        )

        if (inThread) {
            ChatScreen(
                state = state,
                modifier = Modifier.graphicsLayer {
                    // 预测式返回：跟手右移 + 轻微缩小，露出下层首页
                    translationX = backProgress * size.width * 0.34f
                    val scale = 1f - 0.08f * backProgress
                    scaleX = scale
                    scaleY = scale
                    clip = backProgress > 0.01f
                    shape = RoundedCornerShape(20.dp)
                    shadowElevation = 28.dp.toPx() * backProgress
                },
                onSend = { vm.send() },
                onDraft = vm::editDraft,
                onStop = vm::stop,
                onPickModel = { picking = true },
                onAttach = vm::importFiles,
                onRemoveAttachment = vm::removeAttachment,
                onConfigureDocument = vm::configureDocument,
                onConfirmedSend = { vm.send(confirmed = true) },
                onEditMessage = vm::editMessage,
                onRegenerate = vm::regenerate,
                onSwitchBranch = vm::switchBranch,
                onDeleteMessage = vm::deleteMessage,
                onBack = { vm.newChat() },
                onSettings = { settings = true },
                onCycleEffort = vm::cycleEffort,
                onBackProgress = { backProgress = it },
            )
        }

        if (settings || drawerOffset < 360.dp) {
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { settings = false },
            )
            Surface(
                Modifier
                    .align(Alignment.CenterEnd)
                    .zIndex(2f)
                    .offset(x = drawerOffset)
                    .width(360.dp)
                    .fillMaxHeight(),
                color = ChatColors.Surface,
                shadowElevation = 8.dp,
            ) {
                SettingsScreen(app) { settings = false }
            }
        }
    }

    if (history) {
        HistoryDrawer(
            conversations = state.conversations,
            onSearch = vm::searchHistory,
            onDismiss = { history = false },
            onOpen = { id ->
                history = false
                vm.open(id)
            },
            onNew = { name ->
                history = false
                vm.newChat(name)
            },
            onDelete = vm::deleteChat,
        )
    }
    if (picking) {
        ModelPicker(app, onClose = { picking = false }, onPick = vm::pickModel)
    }
}
