# HyperFox

HyperOS 4 / `TeakUI` + `Miuix` 风格的 Android Firefox（GeckoView `162` + Mozilla Android Components `162.0.1`）浏览器。

## 核心特性

- **GeckoView 162 引擎 + 原生扩展生态**：支持 AMO 全量扩展搜索（含全部 Firefox 扩展开关）与本地 `.xpi` 文件安装。
- **Firefox 官方同步（Mozilla Accounts / FxA）**：支持网页 OAuth 登录、桌面端扫码配对（QR Pairing），覆盖书签（Mozilla Places）、历史、打开的标签页（含标签页切换器云端页）、密码、信用卡与地址 6 大同步引擎；支持自定义同步服务器。
- **Android 系统密码管理优先**：声明 `CREDENTIAL_MANAGER_SET_ORIGIN` 与 `CREDENTIAL_MANAGER_QUERY_CANDIDATE_CREDENTIALS`，默认优先走 Android 系统 AutofillService 与 Passkeys（兼容 HyperPass / 开源密码管理器），并可在设置页随时切换至内置 Firefox 同步密码库，杜绝双弹窗冲突。
- **HyperOS 4 / TeakUI 液态玻璃界面**：
  - `HyperFoxTheme`（浅色 `#F3F3F3/#FFFFFF` + 暖橙红 `#D13A0F`、OLED 深色 `#000000/#1C1C1E` + `#FF784E`、隐身深紫暗黑 `#090612/#171126` + `#B77BFF`）。
  - 基于 `GeckoView.BACKEND_TEXTURE_VIEW` + `rememberLayerBackdrop` 的悬浮液态玻璃地址栏/底栏、24dp 圆角玻璃弹出菜单、悬浮查找条、全屏磨砂搜索建议浮层。
  - `TeakPageScaffold` + `TeakLargeTitle` + `TeakSettingsPage` + `TeakPagerTabs` 统一页面规范，覆盖主页、三页标签切换器（普通/无痕/已同步）、设置全系列、书签、历史、下载、扩展与 PWA 管理页。
- **零遥测与纯 Kotlin/Gradle 构建**：完整剥离 Astian/Midori 私有组件、Sentry 与 Rust 编译链，通过 `WithoutTelemetryPlugin` 审计 Mozilla Glean 零残留，默认单 `arm64-v8a` 构建。

## 本地构建

环境要求：JDK 21、Android SDK 37.2、Build Tools 37.0.0。

```bash
./gradlew :TeakUI:assembleDebug :app:assembleDebug
```

运行测试与校验：

```bash
./gradlew :TeakUI:testDebugUnitTest :app:testDebugUnitTest :app:verifyLocalizedStrings :app:verifyNoGlean :app:verifyNativeHome
```

如需构建全部 ABI，传 `-PbuildAllAbis=true`。

## 致谢与许可

- 浏览器外壳架构改造自 [Midori for Android](https://github.com/goastian/midori-android)（MPL-2.0），渲染与同步底座来自 Mozilla GeckoView 与 Android Components（MPL-2.0）。
- 界面组件 `TeakUI` 来自 [bdFun](https://github.com/QxTeak/bdFun)（GPL-3.0），依赖 [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix)（Apache-2.0）与 [Capsule](https://github.com/Kyant0/Capsule)。
- 项目整体按 GPL-3.0 兼容条款分发，保留全部上游署名与声明。
