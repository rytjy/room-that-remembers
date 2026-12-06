# PICO Space Program 2026 · 最终提交单

> 2026-12-03 22:40 更正：报名赛道 = **空间应用创作（PICO Spatial）**。依据：12-02 21:33 她确认「PICO Spatial」；12-03 12:19 再次确认「spatial空间应用创作」。
> 提交主体 = 可安装的 Spatial SDK Kotlin 应用；浏览器原型 + 90 秒片为说明材料。
> 报名已完成（12-02 19:41）；作品提交未完成；截止 12/19 09:00；决赛 12/26 北京（12-02 记录，未二次核实）。

## 一、提交主体

- APK：`outreach/pico_2026/pico-spatial/app/build/outputs/apk/debug/app-debug.apk` — 34,727,548 B（12-06 18:08，源码 commit 79517b7）
- Kotlin 工程：`pico-spatial/`（Spatial SDK 6.3.4 / minSdk 35 / compileSdk 35）
- 已验证（PICO 模拟器）：渲染（HWUI skiagl）、点击钉住→回放、合成捏合事件、6 秒无输入自动演示（从当前进度补完三锚点 + 窗台回放 + 结尾句）、HAND_TRACKING 未申请（12-06 构建移除，避免冷启动权限弹窗）、无崩溃、UI 文本齐全（12-06 11:58 APK 复验）
- 未验证：真机 passthrough、真实手部追踪（模拟器 device not support）、空间音频；锚点持久化已在模拟器验证（本地 JSON 恢复，重启后 loaded=3）

## 二、表单字段

| 字段 | 值 |
|---|---|
| 作品名称（中文） | 会记住你的房间 |
| 作品名称（英文） | The Room That Remembers You |
| 团队 / 开发者 | Rytjy 工作室（1 人） |
| 赛道 | 空间应用创作（PICO Spatial，报名选定） |
| 城市 | China |
| GitHub 仓库 | https://github.com/rytjy/room-that-remembers（需补 Kotlin 工程） |
| 视频 | 90 秒片，作为说明材料 |
| Vibe Lab | 待她账号上传；描述首行【PICO Space Program 参赛作品】 |

## 三、视频与原型

- 视频 raw 直链实测返回 `application/octet-stream`，是下载不是播放；需 B 站 / YouTube 播放页，或部署 `site/index.html` 到 GitHub Pages。
- 90 秒片是 12-02 浏览器原型的概念片，**不是 Kotlin app 录屏**；片中的视线/张掌/光路/影子在 APK 里没有实现。必须在「其他说明」里写明，避免评委按真机 demo 理解。
- 浏览器原型是说明材料，不是提交主体；评委若按 PICO Spatial 赛道看，应看到 APK / Kotlin 工程 / Vibe Lab 条目。

## 四、提交前检查

- [ ] 公开仓库含 Kotlin 工程（当前只有浏览器原型）
- [ ] APK 与公开仓库 commit 对应（本地源码 79517b7，待推送）
- [ ] 「其他说明」写明：模拟器已验证范围 + 真机未验证
- [ ] 赛道与报名表一致（空间应用创作 / PICO Spatial）
- [ ] Vibe Lab 是否必须上传，按提交页提示确认

## 五、Kill 线处理（12/10）

- 功能冻结，不再加场景/手势。
- 模拟器已跑通「钉住→回放」（点击 + 合成捏合，UI 取证）；真机不可达（她「我也去不了」）。
- 按 PICO Spatial 提交现有 APK；不把模拟器验证说成真机验证。
