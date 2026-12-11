# 界面改版说明（B 方案 · 深色沉浸 / Telegram 式对话）

## 工具链升级（为接入 Kyant0/AndroidLiquidGlass）

原工程 AGP 8.7.3 / Kotlin 2.0.21 / Compose 1.7，而 `io.github.kyant0:backdrop` 要求 AGP 9.1+、compileSdk 37、Compose 1.13、Kotlin 2.3+。已整体升级：

| 项 | 原 | 现 |
|---|---|---|
| Gradle | 8.9 | **9.9.4** |
| AGP | 8.7.3 | **9.5.3**（内置 Kotlin 支持，已移除 `org.jetbrains.kotlin.android` 插件） |
| Kotlin | 2.0.21 | **2.5.0**（2.4.21 有编译器 bug，见下） |
| Compose BOM | 2024.10.01 | **2026.12.00**（Compose 1.13.1） |
| Room | 2.6.1 | **2.8.5** |
| compileSdk / targetSdk | 35 | **37（minor 2）** |
| 新依赖 | — | `io.github.kyant0:backdrop:2.0.2` |

### 升级踩的坑

1. **AGP 9 内置 Kotlin**：必须删掉 `org.jetbrains.kotlin.android` 插件，否则报 "no longer required since AGP 9.0"。
2. **`kotlinOptions` 已移除**：改用 `kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }`。
3. **compileSdk 需要小版本**：某些依赖要求 ≥37.1，用 `compileSdk = 37` + `compileSdkMinor = 2`（SDK 包名是 `platforms;android-37.2`）。
4. **Kotlin 2.4.21 编译器崩溃**：在 `DocumentParser.kt` 上 `AddContinuationLowering` 断言失败（编译器 bug，非代码问题），换 **2.5.0** 后通过。
5. **Material3 1.13 API 变更**（`SettingsScreen.kt`）：
   - `MenuAnchorType` → `ExposedDropdownMenuAnchorType`
   - `ExposedDropdownMenu(...)` → `DropdownMenu(..., modifier = Modifier.exposedDropdownSize())`

## 液态玻璃（真实背景模糊）

用 `io.github.kyant0:backdrop` 实现，不是半透明仿真：

```kotlin
val backdrop = rememberLayerBackdrop()          // 记录背景层
Column(Modifier.layerBackdrop(backdrop)) { ... } // 被记录的内容

Composer(
    Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(28.dp) },
        effects = {
            blur(radius = 22f)                                  // 真实模糊
            lens(20f, 26f, depthEffect = true, chromaticAberration = true)  // 折射 + 色散
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = { drawRect(ChatColors.Background.copy(alpha = 0.20f)) },
    )
)
```

- `blur` 需要 RenderEffect（Android 12+），`lens` 需要 RuntimeShader/AGSL（Android 13+）；低版本库内自动降级
- `Composer` 同时保留 `backdrop == null` 的回退分支（走 emoji 玻璃仿真），便于降级

### 悬浮顶栏 + 悬浮底栏

两层都从列表上方/下方移到了列表之上（Box 叠层），这样滚动时消息会从玻璃下面穿过：

> **状态栏不再留白**：`statusBarsPadding()` 从根布局移到了悬浮顶栏容器上。
> 此前整页被推到状态栏下方，状态栏区域只剩窗口底色形成空带；现在辉光背景铺满整屏（含状态栏），
> 只有胶囊让位给状态栏图标。列表 `contentPadding` 顶部因此固定为 96dp（对话页）/ 86dp（首页）。

| 位置 | 形状 | 底色叠加 | 说明 |
|---|---|---|---|
| 顶栏 | **三块独立小岛**（圆 / 圆角 / 圆角），间距 16dp | 34% | 返回岛、标题岛、操作岛分开；已去掉原来的头像 |
| 底栏 | 28dp 圆角胶囊，左右 8dp / 上下 6dp | 20% | 以透光为主 |

两个页面（首页 / 对话页）都改了；列表的 contentPadding 顶部留 84~96dp、底部留 104~120dp，保证首尾内容不被栏挡住。

### 助手回复不套气泡

`MessageItem` 里把消息体抽成了 `MessageBody`，两种容器：

| 角色 | 容器 | 宽度 |
|---|---|---|
| 用户（`role == "user"`） | `Surface` + 紫色渐变 + 贴角 4dp 尾巴 | 最宽 320dp，右对齐 |
| 助手 | **无背景**，直接铺在辉光上，仅左侧 4dp / 右侧 10dp 呼吸边距 | `fillMaxWidth()` |

助手消息的时间戳改为左对齐（原气泡内是右对齐），操作行（复制/重生成/删除）仍在消息下方。
这样长回复不会被 320dp 的气泡挤成窄条，代码块和表格也能用满宽度。


### 最终参数（实验室调校，顶栏三块岛与底栏完全一致）

| 参数 | 值 | 说明 |
|---|---|---|
| blur | 8f | 轻微模糊，保留内容可辨识度 |
| lens(refractionHeight) | 34f | 折射带高度，约等于边缘 1/4 条带 |
| lens(refractionAmount) | 76f | 色散强度：48 太弱、76 明显、104 开始糊 |
| chromaticAberration | true | RGB 三通道错位，形成彩色边缘 |
| depthEffect | true | 厚度透视 |
| Highlight | width 1.4dp / blur 8dp / alpha 1 / angle 45 / falloff 1.2 | 斜向高光（`GlassHighlight` 常量） |
| InnerShadow | Default | 内阴影，做出玻璃厚度 |
| 底色叠加 | 20% #08080C | 10% 太透、30% 像塑料 |

顶栏三块岛与底栏共用同一组默认值（`GlassBar` 默认参数 + `GlassHighlight` 常量），只有形状和尺寸不同。
需要单独调某个面时，给对应的 `GlassBar` 传 `surfaceAlpha` / `refraction` / `refractionBand` 覆盖。

调试页面（只存在于 debug 构建，release 不包含）：
- `app/src/debug/kotlin/app/chatme/GlassLabActivity.kt` —— 三档色散对比
- `app/src/debug/kotlin/app/chatme/ThreadPreviewActivity.kt` —— 真实对话页 + 假消息，用于观察折射

### 真实折射的开关（真机兼容性）

com.kyant.backdrop 的 drawBackdrop 依赖 GraphicsLayer 录制 + RenderEffect/RuntimeShader。
在模拟器（API 35）上正常，但**真机实测出现过面板完全不绘制**（只剩文字浮在消息上）。

因此加了开关：

`kotlin
// Design.kt
const val USE_REAL_BACKDROP = false   // 关闭 → 自绘深色玻璃，任何设备都能渲染
`

- alse（当前）：Modifier.darkGlass() —— 深色半透明底 + 白色描边 + 投影，稳定可读
- 	rue：启用真实折射（blur + lens + 高光 + 内阴影），需要设备支持 RenderEffect（Android 12+）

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

## 玻璃质感（液态玻璃）说明

Android 没有"模糊背后内容"的公开 API（`Modifier.blur` 模糊的是自身；`Window.setBackgroundBlurRadius`
只对弹窗窗口生效），所以玻璃质感用**半透明渐变 + 边缘高光 + 投影**模拟，性能开销可忽略。

| 部位 | 处理 |
|---|---|
| 底部输入栏 | **悬浮**胶囊：左右各 14dp、底部 10dp 留白，28dp 全圆角 + 18dp 投影 |
| 输入栏下方 | 120dp 高的渐隐遮罩（透明 → 背景色），消息从栏下穿过时不糊成一片 |
| 输入框 | 更亮的玻璃（strength 1.15）+ 22dp 圆角 |
| 圆按钮（附件/发送） | 玻璃圆底 + 白色渐变描边；发送键保留紫色渐变并叠加顶部高光 |
| 模型胶囊 / 档位胶囊 / 建议卡 / 附件 chip | 同一套 `Modifier.glass()`，参数微调 |

> 悬浮栏的实现要点：对话页从 `Column` 改成 `Box` 叠层 —— 列表铺满全高（`contentPadding` 底部留 116dp 让最后一条能滚到栏上方），
> 输入栏用 `Modifier.align(BottomCenter)` 浮在上面，这样消息才会从玻璃下面经过。
> 如果还是 `Column` 上下排列，列表会在栏的上边缘就截断，玻璃透不出任何东西。

实测像素（背景 `(8,8,12)`）：玻璃内部 `(34,34,38)`，顶部高光边缘 `(168,168,170)`。
如果觉得还不够"亮"，调 `Design.kt` 里 `glass()` 的 `0.115f / 0.048f`；想更淡就降到 `0.07f / 0.03f`。

## 改动文件

| 文件 | 状态 | 说明 |
|---|---|---|
| `ui/Design.kt` | **新增** | 配色、辉光背景、`Modifier.glass()` 玻璃、头像、圆按钮、双勾、模型胶囊、输入栏、时间格式化 |
| `ui/HomeScreen.kt` | **新增** | 首页：问候 + 模型胶囊 + 2×2 建议卡 + 最近对话 + 输入栏（玻璃） |
| `ui/ChatScreen.kt` | 重写视觉 | 保留全部行为（分支切换、编辑重生成、删除、附件、看图确认），布局改成 Telegram 式气泡 |
| `ui/Root.kt` | 改接线 | 首页常驻底层 + 对话页覆盖；预测式返回时对话页跟手位移，露出首页预览 |
| `ui/Theme.kt` | 改配色 | 固定深色 + 紫主色，让 Material 组件（对话框、Chip、Markdown 卡片）跟着统一 |
| `ui/ModelPicker.kt` | 改交互 | 自制全屏浮层 → M3 `ModalBottomSheet` |
| `MainActivity.kt` | 改系统栏 | `enableEdgeToEdge(SystemBarStyle.dark(...))` |
| `AndroidManifest.xml` | 改 | `enableOnBackInvokedCallback="true"` |
| `res/values/themes.xml`、`colors.xml` | 改 | 深色窗口主题 + `windowBackground=#08080C`，消除启动白闪 |
| `app/src/debug/res/values/strings.xml` | 新增 | debug 版应用名"ChatMe 预览"（可并存安装） |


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
