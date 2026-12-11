package app.chatme

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import app.chatme.data.ConversationEntity
import app.chatme.data.MessageEntity
import app.chatme.ui.ChatMeTheme
import app.chatme.ui.ChatScreen
import app.chatme.ui.ChatState
import app.chatme.ui.PdfMode

/**
 * 调试用：用真实 ChatScreen + 假消息，观察底栏玻璃压在气泡上的折射效果。
 * 只存在于 debug 构建。
 */
class ThreadPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChatMeTheme {
                ChatScreen(
                    state = demoState(),
                    onSend = {},
                    onDraft = {},
                    onStop = {},
                    onPickModel = {},
                    onAttach = { _: String, _: android.content.Context, _: List<Uri>, _: Boolean -> },
                    onRemoveAttachment = {},
                    onConfigureDocument = { _: String, _: PdfMode, _: String -> },
                    onConfirmedSend = {},
                    onBack = {},
                    onSettings = {},
                )
            }
        }
    }
}

private fun demoState(): ChatState {
    val now = System.currentTimeMillis()
    val conversation = ConversationEntity(
        id = "demo",
        title = "液态玻璃预览",
        providerId = "p",
        modelId = "m",
        createdAt = now - 600_000,
        updatedAt = now,
        effort = "default",
        draftText = "",
    )
    val contents = listOf(
        "assistant" to "晚上好，我是 meme。今天想聊点什么？",
        "user" to "帮我把这段周报写短一点，别超过 200 字。",
        "assistant" to "本周完成三件事：**登录改版**、修复 2 个崩溃、准备下周方案。\n\n需要我排一版更正式的版本吗？",
        "user" to "好，顺便看看这段 Kotlin 协程的取消传播有没有问题。",
        "assistant" to "取消是协作式的：父 Job 取消后，子协程在下一次挂起点才会感知。`withContext` 不可取消的代码段需要手动检查 `isActive`。",
        "user" to "那图片呢？我想让它看一眼这张海报。",
        "assistant" to "可以，先确认当前模型支持看图。你把图发过来，我按色调给三个文案方向。",
        "user" to "最后一个问题：底栏的毛玻璃在深色背景上会不会显得脏？",
        "assistant" to "关键在染色比例：太低会糊，太高像塑料。建议 8%–12% 的底色叠加，再配合边缘折射。",
        "user" to "明白，那就按这个来。",
        "assistant" to "已经调好了，滚动时能明显看到内容从玻璃下面弯折经过。",
    )
    val messages = contents.mapIndexed { index, pair ->
        MessageEntity(
            id = "m$index",
            conversationId = "demo",
            parentId = if (index == 0) null else "m${index - 1}",
            role = pair.first,
            text = pair.second,
            status = "done",
            createdAt = now - (contents.size - index) * 60_000L,
            active = true,
        )
    }
    return ChatState(
        conversations = listOf(conversation),
        messages = messages,
        conversationId = "demo",
        conversationTitle = "液态玻璃预览",
        providerName = "DeepSeek",
        draft = "",
    )
}
