## HyperFox 0.1.4

- **网页默认启用系统 MiSans 字体**：在 HyperOS / MIUI 设备上自动探测系统内置的 MiSans 字体族（`MiSans VF`、`MiSans Latin VF`、`MiSans TC VF`、`MiSans Japanese VF`、`MiSans Korean VF`、`MiSans L3`），将其前置至 Gecko 默认 `sans-serif` / `system-ui` 字体回退链并放行防指纹字体可见性限制，使网页正文与数字默认与系统字体一致；非小米设备保持原生字体与隐私默认行为不变。
- **修复新建标签页卡片偏矮问题**：统一标签页网格与轮播中单行/双行卡片及分组卡片的头部高度与显式行高，使无域名行的新建标签页卡片在不同系统字号下与网页卡片保持等高对齐。
- **整合 0.1.3 全部改动**：包含平板端浮动独立玻璃标签栏、备份恢复后 Gecko 锁文件自愈、历史记录重复 Key 修复与已保存密码卡片间距修正。

## HyperFox 0.1.3

- **平板端浮动独立玻璃标签栏**：在平板宽屏窗口下默认于浮动地址栏上方显示可横向滚动的独立液态玻璃标签胶囊，支持一键切换/关闭标签页、随地址栏联动显隐，并可在「设置 → 自定义 → 显示标签栏」中随时开关或切换紧凑模式。
- **修复备份/迁移恢复后启动 5 秒必崩问题**：在 `GeckoRuntime` 启动前自动检测因 SELinux 上下文缺失导致无法删除的 Gecko `lock` / `.parentlock` 残留锁，原子迁移并保留用户 profile 数据后隔离坏锁，避免 `GeckoRuntime is shutting down` 循环闪退。
- **修复历史记录列表重复 Key 闪退与已保存密码卡片间距**：去重历史列表 `LazyColumn` 项键值避免相同访问记录触发崩溃，并修正已保存密码页卡片间距。

## HyperFox 0.1.2

- **120fps 高刷网页滑动优化**：拦截 GeckoView `TextureView` 每帧冗余的 `syncResumeResizeCompositor` 同步阻塞、开启 API 35+ 高刷新率类别与滑动速率上报，并在工具栏隐藏/滚动期间暂停全屏模糊重绘与状态栏截图采样，显著消除掉帧。
- **修复底部菜单 Firefox 账号登录态显示异常**：提升 `LocalFirefoxSyncUiState` 与主题 `CompositionLocal` 作用域至 `TeakModalHost` 外层，修复已登录时底部菜单仍显示未登录的问题，并补充头像加载失败时的首字母占位兜底。
- **主页自定义本地背景图片**：支持从系统相册导入本地图片作为主页壁纸（自动 EXIF 方向校正与安全缩放裁剪），在主页设置与壁纸选择器中可预览、切换和删除自定义背景。
- **修复关闭所有标签页闪退并自动打开新标签页**：修复 `TeakPageScaffold` 大标题在标签空态切换时的 `IndexOutOfBoundsException` 测量崩溃；关闭全部标签页或最后一个标签页后不再退出，自动新建并切换至新标签页。

## HyperFox 0.1.1

- **Firefox Sync 扫码配对兼容 Pairing V2**：支持桌面端新版 Firefox 生成的 `/pair?...#channel_id=...&channel_key=...&v=2` 配对二维码，修复扫码提示 `Invalid Firefox pairing QR code` 的问题。

## HyperFox 0.1.0

- **HyperOS 4 / TeakUI 液态玻璃界面**：悬浮液态玻璃地址栏、24dp 软玻璃底部菜单（底部手势栏全高沉浸）、HyperOS 4 新标签页、三分段标签页切换器（普通 / 无痕 / 已同步）与全套设置/管理页面。
- **状态栏自动取色**：基于 GeckoView `TextureView` 顶部实时采样与网页主题色，自动融合状态栏背景并自适应深浅状态栏图标。
- **官方 Firefox Sync（FxA + Places）**：书签与历史迁移至 Mozilla Places，支持网页登录与扫码配对、跨设备书签/历史/已打开标签页/密码/地址/银行卡同步。
- **Android 官方密码管理与 Passkeys 隔离**：默认走系统自动填充与 Android 14+ Credential Manager（开箱适配 HyperPass 等密码库），支持按需切换至内置 Firefox 同步密码。
- **全量 Firefox 扩展与弹窗**：支持 AMO 全库搜索（含桌面端扩展开关）、本地 `.xpi` 安装，以及基于 TeakUI 底部抽屉的原生扩展弹窗与底部菜单折叠快捷入口。
