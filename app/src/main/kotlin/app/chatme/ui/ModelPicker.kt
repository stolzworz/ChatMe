package app.chatme.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.chatme.ChatMeApp
import app.chatme.data.ModelEntity
import app.chatme.data.ProviderEntity

/**
 * 模型选择器：Material 3 的 ModalBottomSheet（可下滑关闭、返回键关闭、带拖拽把手）。
 * 原先是一个自制的全屏浮层 + 侧边 Surface。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPicker(app: ChatMeApp, onClose: () -> Unit, onPick: (String, String) -> Unit) {
    val providers by app.db.providers().observe().collectAsState(emptyList())
    val models by app.db.models().observeAll().collectAsState(emptyList())
    var query by remember { mutableStateOf("") }
    var openId by remember { mutableStateOf<String?>(null) }
    val needle = query.trim()
    val shown = if (needle.isEmpty()) providers else providers.filter { provider ->
        models.any { it.providerId == provider.id && !it.removed && it.displayName.contains(needle, true) }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = ChatColors.Surface,
        contentColor = ChatColors.TextPrimary,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "选择模型",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("搜索模型") },
                shape = RoundedCornerShape(12.dp),
            )
            if (providers.isEmpty()) {
                Text(
                    "还没有服务。返回设置里添加一个。",
                    Modifier.padding(top = 16.dp),
                    color = ChatColors.TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn(Modifier.padding(top = 8.dp)) {
                items(shown, key = { it.id }) { provider ->
                    ProviderFold(
                        provider = provider,
                        models = models.filter {
                            it.providerId == provider.id && !it.removed &&
                                (needle.isEmpty() || it.displayName.contains(needle, true))
                        },
                        expanded = openId == provider.id || needle.isNotEmpty(),
                        onToggle = { openId = if (openId == provider.id) null else provider.id },
                        onPick = { modelId ->
                            onPick(provider.id, modelId)
                            onClose()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderFold(
    provider: ProviderEntity,
    models: List<ModelEntity>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPick: (String) -> Unit,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                provider.name,
                Modifier.weight(1f),
                color = ChatColors.TextPrimary,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = ChatColors.TextMuted,
            )
        }
        if (expanded) {
            if (models.isEmpty()) {
                Text(
                    "没有匹配的模型",
                    Modifier.padding(start = 12.dp, bottom = 10.dp),
                    color = ChatColors.TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            models.forEach { model ->
                Text(
                    model.displayName,
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(model.id) }
                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp),
                    color = ChatColors.TextSecondary,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
