# AutoGen Mobile APK

连接本地 AutoGen 后端的 Android 壳应用（WebView）。

## 打包方式（三选一）
1. **GitHub Actions（推荐，零成本）**：推到 GitHub 仓库 → push 后 Actions 自动构建 → Artifacts 下载 app-debug.apk
2. **Android Studio**：直接 Open 此目录 → Run
3. **命令行**：`gradle assembleDebug`（需 JDK 17 + 环境变量 ANDROID_HOME）

## 使用
安装后打开 App，默认连 `http://127.0.0.1:8000`（本机 proot 后端）。
**长按屏幕**可随时切换后端地址（如电脑局域网 IP）。
