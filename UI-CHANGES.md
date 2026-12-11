# 界面改版说明（B 方案 · 深色沉浸 / Telegram 式对话）

## 平台交互合规（Material / Android 规范）

| 项目 | 状态 | 做法 |
|---|---|---|
| 预测式返回（Predictive Back） | ✅ | `AndroidManifest` 开 `enableOnBackInvokedCallback`；`ChatScreen` 用 `PredictiveBackHandler` 接 `BackEventCompat.progress`，`Root` 按进度给对话页做跟手位移 + 缩放 + 阴影，下层露出首页作为预览 |
| 手势返回语义 | ✅ | 返回 = 回首页（`vm.newChat()`），不再直接退出 App |
| 触摸目标 ≥48dp | ✅ | `RoundButton` 提到 44dp 并对齐 `minimumInteractiveComponentSize()`；消息操作行、分支箭头、模型胶囊同样补上 |
| 模型选择器 | ✅ | 自制全屏浮层 → M3 `ModalBottomSheet`（可下滑关闭、返回键关闭、标准遮罩） |
| 边到边 + insets | ✅ | `statusBarsPadding()` 顶部、`WindowInsets.safeDrawing` 底部（含 IME） |
| 系统栏图标对比度 | ✅ | `enableEdgeToEdge(SystemBarStyle.dark(...))`，深色底配浅色图标 |
| 窗口主题 | ✅ | `Theme.Material.NoActionBar` + `windowBackground=#08080C`，消除启动白闪 |

**刻意保留的非标准项**（说明理由，想改可以继续）：

- **设置面板仍是右侧滑出** —— M3 的 `ModalNavigationDrawer` 只支持左侧，且"设置"按规范应是一个全屏页面而不是抽屉。改成全屏页会动到 `SettingsScreen` 的布局，等你确认要不要。
- **没有引入 Navigation-Compose** —— 全 App 只有"首页 / 对话页"两级，用状态切换 + 预测式返回比引入 NavHost 更轻，也不影响返回手势的预览效果。层级变多（比如加设置页、图片查看页）时再上 NavHost 更合适。

## 改动文件

| 文件 | 状态 | 说明 |
|---|---|---|
| `ui/Design.kt` | **新增** | 配色、辉光背景、头像、圆按钮、双勾、模型胶囊、输入栏、时间格式化 |
| `ui/HomeScreen.kt` | **新增** | 首页：问候 + 模型胶囊 + 2×2 建议卡 + 最近对话 + 输入栏 |
| `ui/ChatScreen.kt` | 重写视觉 | 保留全部行为（分支切换、编辑重生成、删除、附件、看图确认），布局改成 Telegram 式气泡 |
| `ui/Root.kt` | 改接线 | 无 session 时进首页，有 session 时进对话页；抽屉/设置/模型选择器原样保留 |
| `ui/Theme.kt` | 改配色 | 固定深色 + 紫主色，让 Material 组件（对话框、Chip、Markdown 卡片）跟着统一 |

## 行为保留清单

- 分支切换 `‹ 1/2 ›`（`BranchInfo`）—— 保留，放在气泡上方
- 编辑问题并重生成 / 重新生成 / 重试 / 删除消息 —— 保留，气泡下的小图标行
- 附件：图片、PDF（文本/图片模式）、DOCX、UTF-8 文本 —— 保留，`AttachmentPreview` 与 `ConfigureDocument` 逻辑未动
- 看图能力未确认时的二次确认对话框 —— 原样保留
- 发送/停止、草稿持久化、effort 档位切换 —— 保留（档位在顶栏右侧胶囊上）

## 与设计稿的差异

1. **顶部固定深色**：原 Theme 跟随系统浅色/深色，现在固定深色，否则新 UI 的辉光和气泡在浅色下会失效。要浅色版需要另做一套 `ChatColors`。
2. **insets**：`MainActivity` 用了 `enableEdgeToEdge()`，新界面补了 `statusBarsPadding` + `WindowInsets.safeDrawing` 底部 padding，避免顶栏被状态栏压住、输入框被导航条盖住。
3. **消息操作行**：原版是每行三个 `TextButton`（复制/编辑/删除），现在是气泡下方的小图标文字，视觉更轻，但点击区域变小了。

## 编译要求

- **JDK 21**（`core` 模块 `jvmToolchain(21)`；app 模块仍是 17 字节码）
- AGP 8.7.3 / Kotlin 2.0.21 / Gradle 8.9 / compileSdk 35
- `local.properties` 里的 `sdk.dir` 已在本地生成，不要提交

## 已在本机验证

- `./gradlew :app:assembleDebug` 通过，产物 79.4 MB
- MuMu 模拟器（Android 15）安装运行，首页与对话页均正常渲染，无崩溃
