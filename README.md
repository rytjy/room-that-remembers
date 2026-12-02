# 会记住你的房间 · The Room That Remembers You

> PICO Space Program 2026 · 最佳创意创作者（跨赛道）
> 浏览器空间原型 + 90 秒概念片 + 设计说明

**90 秒片**：media/room-that-remembers-90s.mp4
**设计说明**：DESIGN.md
**交互原型**：prototype/index.html（加 ?auto=1 看 90 秒时间线）
**GitHub**：https://github.com/rytjy/room-that-remembers

## 一句话

你的房间记得你：看一眼、捏一下，把一段记忆钉在真实的位置；再回来，房间在原地把它放给你看。

## 90 秒

一间房，三个位置，三枚记忆种子：

- 窗台：第一次在这里醒来
- 桌面：决定退出的那晚
- 门边：她离开的那天

早晨把记忆钉住，傍晚回来，摊开手掌，房间在原地把声音、影子和光路放给你看。片子里每枚种子出现时会打出对应的那句：第一次在这里醒来 / 决定退出的那晚 / 她离开的那天。

## 运行

直接打开 prototype/index.html，或：

    cd prototype
    python3 -m http.server 8080

打开 http://localhost:8080/ 是交互模式；打开 http://localhost:8080/?auto=1 是 90 秒自动时间线。

交互：移动鼠标看房间；点击窗台 / 桌面 / 门边钉住；再点一次或按空格回放。

## 这是什么

- 可交互的浏览器空间原型（HTML / CSS / JS，无依赖）
- 90 秒概念片（H.264 / AAC，1080p，25fps）
- 设计说明、关键帧、可复现的录制与配乐脚本

## 不是什么

这不是 PICO 可安装应用：没有 passthrough、没有真实空间锚点、没有手部追踪。

真机版需要 PICO Unity SDK Spatial（Unity）或 PICO Spatial SDK（Kotlin）。官方允许先用模拟器开发；12/4–12/18 北京 / 上海 / 广州有线下真机测试预约。

## 仓库结构

    DESIGN.md                         设计说明
    media/room-that-remembers-90s.mp4 90 秒片
    media/poster.png                  封面
    prototype/index.html              交互原型 / ?auto=1 时间线
    prototype/style.css               2.5D 房间与光效
    prototype/app.js                  时间线、锚点、回放
    prototype/soundtrack.py           生成 90 秒配乐
    prototype/record.py               Playwright 录屏
    prototype/shots/                  关键帧

## 作者

Rytjy（个人，学生）。没有 XR / Unity 经验；用 AI 辅助完成原型与片子。

## License

代码：MIT（见 LICENSE）。
影片与设计：© 2026 Rytjy，保留署名权。

<!-- project: github.com/rytjy/openclaw-workspace -->
