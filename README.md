# BlockDirs：外置卷初始化测试分支（3-test）

保留 2-test 的媒体卷规则。新增可选的应用目录过滤：在 LSPosed 额外勾选微信、QQ 或 WhatsApp，并重启对应应用进程。仅在这些应用内，针对 ContextImpl 初始化的次要、可移除、已挂载且非模拟的存储卷，跳过尚不存在的本应用 Android/data、media、obb 包目录初始化。主存储和已有包目录不变。返回数组保留原位置，被跳过项为 null。部分应用可能不兼容、无法主动选择该卷为专属存储；取消相应应用作用域并重启应用即可回退。可移除 SD 卡也适用。直接文件操作、系统代建的其他路径和 LOST.DIR 不在此规则内。测试时请以未有对应包目录的测试卷为准，不要删除应用数据。

只在 MediaProvider 初始化可识别的公共存储卷时跳过 `ensureDefaultFolders(MediaVolume, SQLiteDatabase)`。卷名必须是带连字符的短或长 UUID，或 16 位十六进制卷标识，与 `/storage/<UUID>` 一致。对 `getThumbnailDirectories(MediaVolume)` 的返回列表仅排除父目录不存在的一级媒体目录下的 `.thumbnails`，避免 `mkdirs()` 顺带重建父目录。此列表也用于缩略图清理。

不拦截 libc、FUSE、文件读写或文件选择，不删除已有目录。未知卷和不兼容方法不启用对应规则。其他应用、系统服务或应用专属目录请求仍可能创建 Android。已比对 PJZ110 Android 16 的方法签名，尚待挂载实测。

## 验证

先停用旧版并重启，确认 MT 和系统文件选择器的基线。独立测试包 `top.yixiangren.blockdirs.probe` 无桌面入口，使用 tests/probe 清单及正式版同一份 MainHook、VolumePolicy、assets 和作用域。仅启用测试模块，勾选本机 `com.android.providers.media.module`，重启。查看 LSPosed 日志中的 `BlockDirs:`，确认两个安装日志，以及插盘后的 `skipped public volume defaults`。

用空白测试盘观察插入和重新挂载时的根目录。用 MT 在内部存储和测试盘分别创建文件夹、写入文件、重新打开并核对内容。通过其他应用选择已知文件，检查列表和读取。遇到异常停用模块并重启对照，不清除媒体数据库。

## 构建

在完整 Git 仓库中以 JDK 17 执行 `sh tests/run.sh`。正式界面版使用 Gradle 8.6、Android SDK 34 执行 `gradle assembleRelease`。不再依赖 NDK。不同签名不能覆盖安装。

[上游项目 · yixiangdebufengren](https://github.com/yixiangdebufengren/top.yixiangren.blockdirs)
