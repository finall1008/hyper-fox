## HyperFox 0.1.1

- **Firefox Sync 扫码配对兼容 Pairing V2**：支持桌面端新版 Firefox 生成的 `/pair?...#channel_id=...&channel_key=...&v=2` 配对二维码，修复扫码提示 `Invalid Firefox pairing QR code` 的问题。

## HyperFox 0.1.0

- **HyperOS 4 / TeakUI 液态玻璃界面**：悬浮液态玻璃地址栏、24dp 软玻璃底部菜单（底部手势栏全高沉浸）、HyperOS 4 新标签页、三分段标签页切换器（普通 / 无痕 / 已同步）与全套设置/管理页面。
- **状态栏自动取色**：基于 GeckoView `TextureView` 顶部实时采样与网页主题色，自动融合状态栏背景并自适应深浅状态栏图标。
- **官方 Firefox Sync（FxA + Places）**：书签与历史迁移至 Mozilla Places，支持网页登录与扫码配对、跨设备书签/历史/已打开标签页/密码/地址/银行卡同步。
- **Android 官方密码管理与 Passkeys 隔离**：默认走系统自动填充与 Android 14+ Credential Manager（开箱适配 HyperPass 等密码库），支持按需切换至内置 Firefox 同步密码。
- **全量 Firefox 扩展与弹窗**：支持 AMO 全库搜索（含桌面端扩展开关）、本地 `.xpi` 安装，以及基于 TeakUI 底部抽屉的原生扩展弹窗与底部菜单折叠快捷入口。
