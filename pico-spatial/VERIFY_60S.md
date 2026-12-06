# 60 秒闭环验证 — 2026-12-05 20:46 CST

## 结论

- **3/3 重启**：每次 force-stop 后重新启动，日志均为 `RTM_PERSIST: loaded=0 count=1`。
- **3/3 回放**：每次 `replay:0` 后 1.2 秒截图均出现记忆卡片，日志均为 `RTM_SEED: replay=0`。
- **端到端耗时**：从 `loaded` 到 `replay` 分别为 **16s / 22s / 16s**，均 < 60 秒。
- **关键修复**：调试广播必须用 `DEBUG_PINCH` + `--es cmd`。之前用的 `-a ...DEBUG --es op replay --ei seed 0` 不会进入 `DebugPinch.commands`，所以“回放无卡片”不是应用问题，是测试命令错了。

## 钉住（重置后只钉窗台）

```
20:42:32.467  RTM_SEED: reset
20:42:32.478  RTM_PERSIST: saved= count=0
20:42:33.241  RTM_SEED: pin=0
20:42:33.394  RTM_PERSIST: saved=0 count=1
20:42:33.399  RTM_PERSIST: loaded=0 count=1
```

## 三次重启 → 回放

| 轮次 | 重启后加载 | 回放日志 | 回放卡片截图 | 重启空闲截图 |
|---|---|---|---|---|
| 1 | 20:44:15 `loaded=0 count=1` | 20:44:31 `replay=0` | `run1_replay_card.png` | 28s 时仍在 Unity 启动画面，截图无效 |
| 2 | 20:44:56 `loaded=0 count=1` | 20:45:18 `replay=0` | `run2_replay_card.png` | `run2_idle_after_restart.png` |
| 3 | 20:45:46 `loaded=0 count=1` | 20:46:02 `replay=0` | `run3_replay_card.png` | `run3_idle_after_restart.png` |

第 1 轮空闲截图在 28 秒时仍拍到 Unity 启动画面（该轮 stage 约 29 秒才就绪），但 1.2 秒后的回放截图已在应用房间并出现卡片；加载日志也证明持久化恢复。**这是截图时机问题，不是功能失败。**

## 命令（可直接复现）

```bash
adb shell am broadcast -a com.rtjy.roomthatremembers.DEBUG_PINCH --es cmd reset
adb shell am broadcast -a com.rtjy.roomthatremembers.DEBUG_PINCH --es cmd "pin:0"
adb shell am broadcast -a com.rtjy.roomthatremembers.DEBUG_PINCH --es cmd "replay:0"
```

不要用：

```bash
adb shell am broadcast -a com.rtjy.roomthatremembers.DEBUG --es op replay --ei seed 0
```

接收器在 `platform/SpatialApplication.kt`，只注册了 `com.rtjy.roomthatremembers.DEBUG_PINCH`，读取 `cmd` extra。

## 声音（2026-12-05 21:02 补测）

`SpatialChime.kt` 已加 `RTM_AUDIO` 日志并重建安装。两次回放日志：

```
21:02:19.080  RTM_AUDIO: chime pan=-0.62 gain=0.5
21:02:19.525  RTM_AUDIO: playing pan=-0.62
21:03:46.602  RTM_AUDIO: chime pan=0.02 gain=0.5
21:03:46.852  RTM_AUDIO: playing pan=0.02
```

结论：回放确实调用了 AudioTrack 并进入 playing；**实际可听声音仍需耳机/录音确认**，模拟器日志只能证明播放通道被调用。

## 双记忆点补测（21:02–21:03）

- `pin:0` → `saved=0 count=1`
- `pin:1` → `saved=0,1 count=2`
- 重启 → `loaded=0,1 count=2`
- `replay:0` → 音频 pan=-0.62，卡片「窗台 · 第一次在这里醒来」
- `replay:1` → 音频 pan=0.02，卡片「桌面 · 决定退出的那晚」

说明：卡片不是只能出窗台一个点；两个锚点都能持久化并回放，声像也随锚点变化。

## 输入模拟（2026-12-05 21:40 修复）

2D Compose 覆盖层：编译/安装成功，但被 SpatialView 渲染层盖住，截图不可见；已移除。

键盘/手柄模拟路径：

- LaunchActivity.dispatchKeyEvent：Space / Enter / DPAD_CENTER / BUTTON_A → DebugPinch.commands.emit("trigger")
- 场景 trigger → onAnchor(next)
- 实测 21:40:58：trigger=0、replay=0，卡片出现，没有 am broadcast

ANR 根因与修复：

- ANR trace 的主线程栈停在 MeshResource.createPlane；原代码对 3 个标签和 26 个浮尘每个都调用一次 createPlane，全部在主线程，阻塞输入分发。
- 改为复用：labelPlane 建一次给 3 个标签，motePlane 建一次给 26 个浮尘；createPlane 从 29 次降到 2 次。
- 复测：adb shell input keyevent 62 后 trigger=0 / replay=0，logcat 无 Input dispatching timed out，截图 evidence/20261205/keyboard_fixed.png。

这仍是模拟器键盘输入，不是手/手势；真机 detectSpatialTapGesture 未验证。P0 的模拟版成立，但不能写成“手势已通过”。

## 证据

目录：`evidence/20261205/`

- `run1_replay_card.png`
- `run2_idle_after_restart.png`
- `run2_replay_card.png`
- `run3_idle_after_restart.png`
- `run3_replay_card.png`
- `run1_idle_capture_unity_splash.png`（仅记录截图时机问题，不作通过证据）
- `single_replay_card_1p2s.png`
