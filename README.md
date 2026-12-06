# 会记住你的房间 · The Room That Remembers You

PICO Space Program 2026 · 空间应用创作（PICO Spatial）提交仓库。

- 可安装应用：仓库根目录（`app/`，Kotlin / PICO Spatial SDK 6.3.4 / minSdk 35）
- 预构建 APK：`apk/room-that-remembers-debug.apk`（34,727,548 B）
- 浏览器概念原型：`prototype/`（HTML/CSS/JS）
- 90 秒概念片：`media/room-that-remembers-90s.mp4`
- 演示页：`site/index.html`（视频 + 原型 + 设计说明）
- 提交单：`SUBMIT_FINAL.md` · 清单：`SUBMISSION.md` · 设计：`DESIGN.md`

## 一句话

把一段记忆钉在房间的真实位置；再回来，房间在原地把它放给你看。

## 应用

- 三个可钉锚点：窗台 / 桌面 / 门边
- 点击（模拟器用 Space / Enter / A）→ 卡片浮出并回放
- 10 秒无输入自动演示：三锚点依次点亮 → 窗台回放 → 结尾句
- 锚点持久化：本地 JSON，重启后恢复
- 已移除 HAND_TRACKING 运行时申请，避免冷启动权限弹窗

## 构建

JDK 21 / Android SDK 35 / Gradle 8.13 / PICO Spatial SDK 6.3.4。

```bash
./gradlew assembleRelease
```

APK 输出：`app/build/outputs/apk/release/app-release-unsigned.apk`（Vibe Lab 构建使用 `assembleRelease`）；本地调试用 `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`（本机验证 34,727,548 B）。

预构建 APK：`apk/room-that-remembers-debug.apk`；校验：`apk/SHA256SUMS.txt`。

## 验证范围

- 已验证（PICO 模拟器）：渲染（HWUI skiagl）、点击钉住→回放、合成捏合事件、自动演示、无崩溃
- 未验证：真机 passthrough、真实手部追踪（模拟器不支持）、空间音频
- 不把模拟器验证说成真机验证。

## 演示页

GitHub Pages：<https://rytjy.github.io/room-that-remembers/site/>
