# 百度净读 1.2.0

适用于 **百度 15.89.0.10** 的 LSPosed 模块。淡化阅读页上下栏，保留原生分页，过滤小说横幅、插页、刷视频浮窗以及部分开屏、信息流和短视频广告。

**[下载已签名 APK](./release/BaiduJingdu.apk?raw=true)** · [浏览源码](./project/) · [下载源码 ZIP](./release/BaiduJingdu-source.zip?raw=true) · [使用说明](./project/README.md)

## 安装与恢复

1. 安装 `BaiduJingdu.apk`，在 LSPosed 的模块列表中启用「百度净读」。
2. 作用域只勾选「百度」`com.baidu.searchbox`，完全退出百度后重新打开。
3. 若要恢复原界面，关闭模块并重新打开百度。无需清除百度数据。

此版修复章末按钮遮挡、页底截字和翻页后文字重新排版的问题。隐藏的章末操作栏包含评论、打赏和会员按钮。模块不改变会员状态和付费章节权限。网页及动态广告仍可能出现。

## 源码与验证

[project](./project/) 包含构建脚本、模块源码和模拟器测试。用 Windows 上的 PowerShell 7、JDK 17+、Android SDK 35 构建。完整依赖与测试命令见 [项目说明](./project/README.md#构建与测试)。

```powershell
pwsh -File .\project\build.ps1
Get-FileHash -Algorithm SHA256 .\release\BaiduJingdu.apk
```

本地自行构建默认会生成新密钥。覆盖安装原签名版本时需复用原签名。私钥、口令和百度原始安装包均未收录。

| 文件 | 内容 |
| --- | --- |
| [BaiduJingdu.apk](./release/BaiduJingdu.apk) | 与实机验证一致的签名安装包 |
| [BaiduJingdu-source.zip](./release/BaiduJingdu-source.zip) | 项目源码及测试文件的原始归档 |
| [SHA256SUMS.txt](./release/SHA256SUMS.txt) | 交付文件的 SHA-256 校验值 |
| [results-1.2.0.txt](./release/results-1.2.0.txt) | 29 项模拟器检查的输出 |

APK 的 SHA-256 为 `1a093e96fdacb333bc748b2e35edf9f49a69167c3627f4365757b0e64ea5ca9e`。
