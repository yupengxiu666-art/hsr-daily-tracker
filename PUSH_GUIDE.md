# GitHub Actions 自动编译 APK 指南

## 只需三步

### 1. 在 GitHub 创建仓库

1. 打开 https://github.com/new
2. 仓库名填 `hsr-daily-tracker`（或其它名字）
3. **不要勾选** "Initialize this repository with a README"
4. 点击 Create repository
5. 复制页面上的仓库地址，例如：

```
https://github.com/你的用户名/hsr-daily-tracker.git
```

### 2. 运行推送脚本

在 PowerShell 中运行：

```powershell
cd D:\QClaw\data\workspaces\hsr_daily_tracker
.\push_to_github.ps1 -RepoUrl "https://github.com/你的用户名/hsr-daily-tracker.git"
```

> 第一次 push 会弹出 GitHub 登录窗口，按提示登录即可。

### 3. 下载 APK

1. 打开仓库页面 → 顶部 `Actions` 标签。
2. 点击 `Build Android APK` 工作流。
3. 选择最新的一次运行，等待状态变成 ✅。
4. 页面下方 `Artifacts` 里找到 `hsr-tracker-debug-apk`，点击下载。
5. 解压 zip，得到 `app-debug.apk`。

## 后续更新代码

每次修改代码后，重新运行：

```powershell
.\push_to_github.ps1 -RepoUrl "https://github.com/你的用户名/hsr-daily-tracker.git"
```

GitHub 会自动重新编译。

## 常见问题

**Q：Push 时提示没有权限？**  
A：请确认仓库地址正确，且你有该仓库的写入权限。如果是新账号，可能需要在 GitHub 上完成邮箱验证。

**Q：Actions 构建失败？**  
A：点击失败的运行记录，查看日志。常见原因是网络问题导致 Gradle 依赖下载失败，重新运行通常可解决。

**Q：下载的 apk 安装失败？**  
A：确认手机允许安装未知来源应用。如果之前安装过旧版本，建议先卸载再安装。
