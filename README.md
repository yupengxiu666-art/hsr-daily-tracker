# 崩铁每日登录追踪器

检测今天是否在 PC 或 Android 手机上打开过《崩坏：星穹铁道》，如果都没打开，则在指定时间发出提醒。

> ⚠️ 本工具**只检测、不操作游戏内任何内容**，封号风险极低。

## 项目结构

```
hsr_daily_tracker/
├── hsr_tracker.py          # PC 端 Python 源码
├── build_pc.py             # PC 端打包脚本（生成 exe）
├── config.json             # PC 端配置文件
├── requirements.txt        # Python 依赖
├── sync_mobile_state.py    # 合并手机导出的状态文件到 PC
├── README.md               # 本说明
└── android/                # Android 原生 App 项目
    ├── app/src/main/...    # Kotlin 源码与资源
    ├── build.gradle.kts
    └── ...
```

---

## Windows PC 端

### 1. 安装依赖

```powershell
pip install -r requirements.txt
pip install pyinstaller
```

### 2. 配置

编辑 `config.json`：

```json
{
  "state_file": "C:/Users/你的用户名/OneDrive/Apps/hsr_tracker/state.json",
  "reminder_message": "今天还没打开崩坏：星穹铁道，快去清体力领奖励吧！",
  "push_provider": null,
  "push_url": null,
  "push_token": null
}
```

- `state_file`：建议放在 OneDrive 等云同步文件夹，方便和手机共享状态。
- 推送到手机可选 Bark 或 ntfy，详见后文「推送配置」。

### 3. 测试运行

```powershell
python hsr_tracker.py
```

- 如果崩铁正在运行：记录今天已打开。
- 如果今天未打开：弹出/打印提醒。

其它命令：

```powershell
python hsr_tracker.py --status      # 查看今日状态
python hsr_tracker.py --mobile      # 手动标记手机已打开
python hsr_tracker.py --reset       # 重置今日状态
```

### 4. 打包成 exe

```powershell
python build_pc.py
```

输出在 `dist/pc/HSR_DailyTracker.exe`，双击即可运行。

### 5. 设置定时任务

1. 打开「任务计划程序」→「创建基本任务」
2. 名称：`HSR Daily Reminder`
3. 触发器：每天，例如 20:00
4. 操作：启动程序
   - 程序或脚本：`C:\path\to\dist\pc\HSR_DailyTracker.exe`
   - 起始于：`C:\path\to\dist\pc`

---

## Android 手机端

### 功能

- 监听手机前台应用变化，检测到崩铁被打开时自动记录。
- 每天晚上 20:00 检查，若当天未打开则发送本地通知。
- 支持开机自启后台监控。

### 方法一：用 GitHub Actions 自动编译（推荐，无需本地 Android 环境）

#### 1. 创建 GitHub 仓库

1. 在 [GitHub](https://github.com) 新建一个空仓库，例如 `hsr-daily-tracker`。
2. 把本地 `hsr_daily_tracker/` 文件夹 push 上去：

```powershell
cd D:\QClaw\data\workspaces\hsr_daily_tracker
git init
git add .
git commit -m "init"
git branch -M main
git remote add origin https://github.com/你的用户名/hsr-daily-tracker.git
git push -u origin main
```

#### 2. 触发构建

Push 成功后，进入仓库页面 → `Actions` → `Build Android APK`，点击 **Run workflow** 手动触发一次。

构建大约需要 3-8 分钟。

#### 3. 下载 APK

1. 构建完成后，进入该 workflow 的运行记录。
2. 页面下方 `Artifacts` 里找到 `hsr-tracker-debug-apk`。
3. 点击下载，解压后得到 `app-debug.apk`。

#### 4. 安装到手机

1. 把 apk 传到手机。
2. 允许「安装未知来源应用」。
3. 安装并打开。

### 方法二：本地 Android Studio 编译

如果你更喜欢本地编译：

1. 安装 [Android Studio](https://developer.android.com/studio) 和 JDK 17+。
2. 打开 `android/` 文件夹，等待 Gradle 同步。
3. `Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`。
4. 产物在 `android/app/build/outputs/apk/debug/app-debug.apk`。

### 安装后操作

1. 打开 App。
2. 授予「使用情况访问权限」（用于检测前台应用）。
3. 授予通知权限。
4. 点击「启动后台监控」。
5. 建议将 App 加入电池优化白名单。

### 状态文件位置

Android App 默认把状态文件写在：

```
/Android/data/com.example.hsrtracker/files/HSRTracker/state.json
```

你可以用系统文件管理器把它复制到 OneDrive 等云同步目录，实现和 PC 状态互通。也可以修改 `StateManager.kt` 里的路径直接写到云端同步目录。

---

## 跨设备同步方案

最简单的方式：

1. PC 端 `config.json` 的 `state_file` 指向 OneDrive 文件夹。
2. Android 端把 `state.json` 复制/同步到同一个 OneDrive 文件夹。
3. PC 端运行 `sync_mobile_state.py` 合并手机状态：

```powershell
python sync_mobile_state.py --mobile-state "C:/Users/xxx/OneDrive/Apps/hsr_tracker/state_android.json"
```

如果你希望完全自动化，可以使用 Syncthing、Resilio Sync、FolderSync（Android）等双向同步工具。

---

## 推送配置（PC 端提醒发到手机）

### Bark（iOS）

```json
{
  "push_provider": "bark",
  "push_url": "https://api.day.app",
  "push_token": "你的BarkKey"
}
```

### ntfy（Android / iOS / Web）

```json
{
  "push_provider": "ntfy",
  "push_url": "https://ntfy.sh",
  "push_token": "你的topic"
}
```

手机安装 ntfy App 并订阅同一 topic。

---

## 常见问题

**Q：PC 检测不到崩铁？**  
A：打开任务管理器确认进程名，修改 `config.json` 里的 `hsr_pc_processes.Windows`。

**Q：用的是安卓模拟器？**  
A：把模拟器主进程名（如 `NemuPlayer.exe`）加到进程检测列表里。

**Q：Android 手机杀后台？**  
A：加入电池白名单，锁定后台任务，并开启「自启动」权限。

**Q：状态文件在不同设备上冲突？**  
A：目前采用简单合并逻辑（日期 + 布尔值），建议用手机单向同步到 PC，或用双向同步工具。

---

## 免责声明

本工具仅用于个人提醒，不修改、不自动化游戏内操作。使用本工具仍请遵守游戏用户协议，作者不对账号风险负责。
