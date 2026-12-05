# BeFuck

[English](README.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

BeReal 的 Xposed 功能增强模块。  
支持 **LSPosed** 与 **NPatch**。  
支持版本：**3.97.0 (3597523)** / **3.97.1 (3599414)** / **3.98.0 (3600852)** / **3.99.1 (3603560)** / **3.100.0 (3604882)** / **3.101.1 (3606462)** / **3.102.0 (3606719)**（`com.bereal.ft`）。

## 屏幕截图

| 去除模糊与保存 | 相册发布 | 位置选择 |
| :---: | :---: | :---: |
| <img src="artwork/screenshots/01_unblur_download.png" width="220" alt="去除模糊与保存" /> | <img src="artwork/screenshots/02_gallery_post.png" width="220" alt="相册发布" /> | <img src="artwork/screenshots/03_location_picker.png" width="220" alt="位置选择" /> |

| 已保存帖子 | 保存 RealMoji | 设置与后台同步 |
| :---: | :---: | :---: |
| <img src="artwork/screenshots/04_saved_posts.png" width="220" alt="已保存帖子" /> | <img src="artwork/screenshots/05_save_realmoji.png" width="220" alt="保存 RealMoji" /> | <img src="artwork/screenshots/06_settings.png" width="220" alt="设置与后台同步" /> |

## 主要功能

- **去除模糊**：无需发帖即可查看被模糊的时间线和帖子。
- **保存媒体**：将照片、视频（BTS）和 RealMoji 原画保存至设备（保留拍摄时间）。
- **相册发布**：直接选择相册中的照片或视频发布到 BeReal（支持裁剪、位置、迟发和公开范围设置）。
- **视频编辑**：支持竖向 3:4 裁剪与旋转，可通过缩略图时间轴自由截取（最长 30 秒），前后双摄视频时长自动对齐。
- **广告拦截**：隐藏信息流中的推广与赞助内容。
- **历史记录**：随时查看并下载此前加载过的帖子。

## 安装与使用

1. 安装模块并在 LSPosed 等框架中启用（或使用 NPatch 修补 APK），将作用域勾选为 **BeReal (`com.bereal.ft`)**。
2. 打开 BeReal。
3. 点击主页标题旁的 **+** 图标，即可使用相册发布、已保存帖子和设置。在帖子菜单中也可直接保存。

> [!NOTE]
> **登录说明**：
> - **v0.3.0 及更高版本**：已修复并支持手机号短信（SMS）验证码登录。
> - **v0.2.0 及更早版本，或登录失败时的解决方法**：
>   - 模块处于生效（已 Hook）状态下时，手机号短信验证码登录可能会失败（邮箱登录不受影响）。
>   - 若需要使用短信验证码登录，请先在禁用模块的状态下完成登录，然后再启用（Hook）该模块。
>   - 在 NPatch 等嵌入式环境下若无法正常登录，请尝试使用**邮箱登录**。

保存路径：`Pictures/BeFuck` 或 `Movies/BeFuck`。

更新 BeReal 或模块后，下次启动会自动重新生成符号缓存。已保存帖子、SQLite 备份和功能设置会保留。

## 构建

需要 JDK 17+ 和 Android SDK。

**Windows (PowerShell)**

```powershell
.\gradlew.bat :app:assembleDebug
```

**Linux / macOS**

```sh
chmod +x gradlew
./gradlew :app:assembleDebug
```

输出文件：`app/build/outputs/apk/debug/app-debug.apk`

## 许可证

Copyright 2026 **tqmane**。[PolyForm Noncommercial 1.0.0](LICENSE)。

## 已保存帖子的备份与合并

帖子 URL、作者 UID/用户名、发布时间、捕获时间、说明以及已获取的位置和精度信息保存在 SQLite 的独立列中。在**已保存帖子 → 备份与合并**中导出 `.sqlite`，或预览并合并使用同一账号的另一台设备的备份。相同帖子 ID 不会重复，已有帖子不会被删除；完整 URL 候选和各字段的观察时间会保留。数据库结构版本 3 导出备份格式 2，也能导入旧结构版本 2 / 格式 1 的备份。旧的未分类数据需要明确关联账号。备份未加密，包含带签名的 URL 和已保存位置，但不包含照片/视频文件或登录凭据。这是手动文件合并，并非后台自动同步。详见[备份说明与限制](docs/archive-backup.md)。

## 已保存媒体预览

已保存帖子显示前后摄像头的小预览。点击全屏查看，左右滑动切换同一帖子的两个镜头；照片支持双指或双击缩放。列表卡片与全屏均可下载。视频先显示静态预览，按播放后才加载视频。保留黑白 Material/Tabler 界面、日历和 SQLite 备份；临时预览媒体不进入备份。[说明与验证](docs/saved-media-preview.md)。

## 帖子位置与 NPatch 地图

在 NPatch 环境下，帖子地图会替换为 MapLibre/OpenFreeMap 显示（LSPosed 环境下保持原地图）。3.98.0 的地图使用原应用的显示位置与头像。由于 3.98.0 的替换地图未接收当前位置坐标，移动到当前位置受限。详见 [NPatch 地图说明](docs/npatch-post-map.md)。

在**已保存帖子**中选择日期并点击**在地图上查看当天帖子**，即可显示符合日期和作者筛选的全部已保存位置，包括超出列表分页限制的帖子。点击照片标记可查看账号，重叠帖子可以循环切换。界面也会显示缺少位置的帖子数量。位置来源包括本人的准确位置，以及通过验证原应用完整好友列表确认的作者在普通动态中的位置。从地图额外采集位置时，也必须能在当前账号中确认帖子作者；准确坐标仅允许用于本人或当前已验证的好友。旧帖位置不会自动补全，覆盖范围取决于实际确认的账号、好友关系和帖子数据。

保存 JPEG、PNG、WebP 时，若有准确坐标，即使发布时间未知也会写入 GPS 元数据。大致位置会在已保存帖子地图上标明，但不会写入 GPS 元数据。已保存帖子地图无需设备位置权限。[位置来源与限制](docs/saved-post-locations.md)。

## 后台同步

在**设置 → 后台同步**中启用后，定期将新发现的动态信息和照片 URL 加入已保存动态。间隔可选 1、2、3、6、12 或 24 小时，默认为 3 小时。初始状态为关闭，不会自动下载照片或视频文件。系统省电策略可能延迟执行。
