# 百度净读 1.2.0

适用于 **百度 15.89.0.10** 的 LSPosed 模块。淡化阅读页上下栏，保留原生分页，过滤小说横幅、插页、刷视频浮窗以及部分开屏、信息流和短视频广告。

**[下载 LSPosed 分发版](https://github.com/huanyun1387/BaiduJingdu/raw/refs/heads/main/release/BaiduJingdu-LSPosed.apk)** · [浏览源码](./project/) · [源码 ZIP](https://github.com/huanyun1387/BaiduJingdu/raw/refs/heads/main/release/BaiduJingdu-source.zip) · [使用说明](./project/README.md) · [MIT + NO CLAUDE](./LICENSE)

## 安装与恢复

1. 新用户安装 `BaiduJingdu-LSPosed.apk`，在 LSPosed 的模块列表中启用「百度净读」。
2. 作用域只勾选「百度」`com.baidu.searchbox`，完全退出百度后重新打开。
3. 若要恢复原界面，关闭模块并重新打开百度。无需清除百度数据。

**本地版用户** 如果已经启用了 `local.jingdu.baidu`，可以继续使用。分发版包名为 `io.github.huanyun1387.baidujingdu`，会作为独立应用安装。切换时请先停用原模块，两版只启用一个。

此版修复章末按钮遮挡、页底截字和翻页后文字重新排版的问题。隐藏的章末操作栏包含评论、打赏和会员按钮。模块不改变会员状态和付费章节权限。网页及动态广告仍可能出现。

## 源码与验证

[project](./project/) 包含构建脚本、模块源码和模拟器测试。用 Windows 上的 PowerShell 7、JDK 17+、Android SDK 35 构建。完整依赖与测试命令见 [项目说明](./project/README.md#构建与测试)。

```powershell
pwsh -File .\project\build.ps1 -Lsposed
Get-FileHash -Algorithm SHA256 .\release\BaiduJingdu-LSPosed.apk
```

本地自行构建默认会生成新密钥。覆盖安装原签名版本时需复用原签名。私钥、口令和百度原始安装包均未收录。

| 文件 | 内容 |
| --- | --- |
| [BaiduJingdu-LSPosed.apk](./release/BaiduJingdu-LSPosed.apk) | 分发版，使用 GitHub 命名空间，内含许可证 |
| [BaiduJingdu.apk](./release/BaiduJingdu.apk) | 原本地版，与实机验证一致的签名安装包 |
| [BaiduJingdu-1.2.0.zip](./release/BaiduJingdu-1.2.0.zip) | 原本地版归档，含 APK、许可证、说明与测试记录 |
| [BaiduJingdu-source.zip](./release/BaiduJingdu-source.zip) | 项目源码、构建脚本、测试文件与许可证 |
| [SHA256SUMS.txt](./release/SHA256SUMS.txt) | 交付文件的 SHA-256 校验值 |
| [results-1.2.0.txt](./release/results-1.2.0.txt) | 29 项模拟器检查的输出 |

分发版 APK 的 SHA-256 为 `e768c2fd91052d8d2dc84ec783a9b04e37e178daa9aac4a5b8da6cb812e25ce3`。两个 APK 的签名证书、`classes.dex` 和 `assets/xposed_init` 一致，实机记录来自本地版。

## 许可证

本项目采用 [MIT + NO CLAUDE License 1.0](./LICENSE)（`LicenseRef-MITNC-1.0`）。该许可在 MIT 式授权基础上排除 Anthropic 及第 2 条定义的相关方。第 2(c) 条保留独立第三方为自身的非 Anthropic 用途选择工具的权利。

再分发时请随附完整许可证，保留版权声明和第 2 条限制。建议使用上面的完整分发包。具体条款以 [LICENSE](./LICENSE) 为准，原版模板见 [the-shop/mitnc 的 MITNC-1.0 存档](https://github.com/the-shop/mitnc/blob/main/versions/MITNC-1.0/LICENSE)。
