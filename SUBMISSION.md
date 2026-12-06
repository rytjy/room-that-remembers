# PICO Space Program 2026 · 提交清单

> 作品：会记住你的房间 / The Room That Remembers You
> 赛道：空间应用创作（PICO Spatial，报名 12-02 选定）
> 团队：Rytjy（1 人，学生）
> 状态：Kotlin Spatial 应用 + 浏览器原型 + 90 秒片已完成；`pico-spatial/` 尚未推送公开仓库；官网报名已完成（12-02），作品提交未完成

## 1. 表单字段

| 字段 | 值 |
|---|---|
| 作品名 | 会记住你的房间 / The Room That Remembers You |
| 一句话 | 你的房间记得你：看一眼、捏一下，把记忆钉在真实的位置；再回来，房间在原地放给你看。 |
| 赛道 | 空间应用创作（PICO Spatial，报名 12-02 选定） |
| 团队 | Rytjy（个人，学生） |
| 城市 | China |
| GitHub 仓库 | https://github.com/rytjy/room-that-remembers |
| 视频链接 | **待换播放页**（B 站 / YouTube，或部署 `site/index.html`）；当前 blob 不保证内嵌播放 |
| 设备 | 无 PICO 设备；PICO 模拟器验证；真机线已关闭（12-03） |
| AI 工具 | AI 辅助开发（OpenClaw agent）+ 手工调整 |
| 是否原创 | 是；未在其他赛事获奖 |
| 是否开源 | 是（公开仓库） |

## 2. 提交材料

- [x] 90 秒 MP4（1080p / 25–30fps，H.264 + AAC）
- [x] GitHub 公开仓库（含 README.md、DESIGN.md、prototype/）
- [ ] `pico-spatial/` Kotlin 工程已推送公开仓库，并记录 Commit ID
- [x] 作品说明（可直接用 DESIGN.md）
- [x] 封面图（prototype/shots/morning_v2.png）
- [x] 报名表（PICO Space Program 官网）· 12-02 19:41 已报名

## 3. 提交前检查

- [x] 视频 90.14 秒；开头 3 秒内出现核心画面（片名在 0:05）
- [x] 视频里没有真实校名、地名、法定姓名；屏幕署名只用 Rytjy
- [x] GitHub 仓库公开可访问；README 第一条命令能跑
- [x] 仓库里没有密钥、没有 .venv；视频 8.44MB 随仓库
- [ ] 报名表团队人数 1 人；学生身份按实际填
- [ ] 12/19 09:00 前提交；不要拖到最后一小时

## 4. 风险

- **视频链接不是播放页**：GitHub 的 blob 页不保证内嵌播放，raw 直链实测会触发下载（`application/octet-stream`）。若表单要视频，优先直接上传 MP4；只能填链接时，换成能内嵌播放的页面。

- 提交主体是可安装的 Spatial SDK Kotlin 应用；浏览器原型 + 90 秒片是说明材料。真机 passthrough、真实手部追踪未验证，需在「其他说明」里写明。
- 真机线已关闭；按 PICO Spatial 提交现有 APK，不把模拟器验证说成真机验证。若公开仓库来不及含 Kotlin 工程，提交前必须补，否则赛道与提交物对不上。

<!-- project: github.com/rytjy/openclaw-workspace -->

## 5. 2026-12-05 15:45 实况（A 方案：交 stage）

- 提交主体：stage 构建（世界锚定），APK 已存 /root/artifacts/roomthatremembers-stage-20261205.apk（34,375,052 B，15:41 构建）；源码已切回 DefaultStage + StageFurnitureScene。
- 视频：media/video/demo_window_20261205.mp4，78.86 秒，1080×1080，H.264。内容：三枚记忆依次钉住 → 窗台回放 → 杀进程重启 → 已恢复 3 枚记忆种子 → 三次回放。
  - 说明：这是模拟器窗口模式（head-locked）演示；stage 的 3D 内容在 2D 镜像里不合成，提交说明里必须写明，不能当成真机实录。
- 截图：media/shots_20261205/ 5 张，2560×1440：01 起始、02 钉住、03 重启后、04 回放、05 stage 3D 场景。
- 点击坐标（修复记录）：uiautomator 节点中心 — 窗台 (896,290)、桌面 (1097,290)、门边 (1298,290)，实测有效。
- 待办：① 若表单限 60 秒，需剪掉中间约 18 秒冷启动空档（ffmpeg 未装，apt/pip 网络超时）；② pico-spatial/ Kotlin 工程推公开 GitHub；③ 12/18 提交页 + Vibe Lab，12/19 09:00 前确认。

## 6. 2026-12-06 21:16 实况（自动点击版 41 秒）

- 新增：media/video/demo_pin_replay_auto41_20261206.mp4，41.37 秒，720×720，615,912 B，仅视频轨（无音轨）。
- 内容：reset → pin:0 窗台 → pin:1 桌面 → pin:2 门边 → replay:0；广播 5 条 completed，rtm_memory.xml pinned=0,1,2 为证。
- 录制限制：本机 screenrecord 在 2160×2158 与 1080×1080/8Mbps 下 0 字节退出，720×720/2Mbps 可用。
- 定位：模拟器实拍，非真机；stage 3D 在 2D 镜像里的表现按 12-05 说明写。
