# 工作记录

## 2026-11-11 初始化

依据根目录 init_todo.md 执行：

- 工具隔离安装至 ~/.local/share/aircraftwar；不使用 sudo，不修改系统 Java 和 shell 启动配置。
- 安装 Temurin 17.0.21+9、Android command-line tools 19.0、Platform 35、Build Tools 35.0.0、ADB 37.0.1、gh 2.103.3。版本/下载校验固定在 scripts/tools-lock.json；提供可重复安装入口。
- 配置显式环境脚本，修正旧 VS Code 配置中的 Mac/JDK25 绝对路径；Gradle 使用 8.11.1 Wrapper 及分发校验和。
- 旧文档、UML、实验指导材料移动到 archive/2026-spring，保留历史；重写 README、PLAN、AGENTS，补充环境说明。
- origin 指向新仓库，旧仓库改为 upstream；未认证、提交、推送。保留既有 Git 历史，新远端访问权限待用户登录后核实。
- 移除自定义背景菜单、图片导入/扫描、配置类、按图片尺寸启动窗口的逻辑及专属测试；保留内置难度背景、逻辑边界和连击。
- 修复原 GameTemplateModeTest 对跨包子类调用包可见辅助方法的编译问题：通过 Game 类型访问，不扩大生产接口。
- 增加 Android Java 启动工程，AGP 8.9.2、SDK35、minSDK26。仅提供迁移中的启动页面，尚无 Android 游戏功能；语言未切换 Kotlin。

### 验证

- bash scripts/check-desktop.sh：编译通过，28/28 测试通过，包括连击、道具、难度与 DAO。
- bash scripts/check-performance.sh：在 Swing EDT 上，三档难度各预热100帧，执行2000帧更新与512×768离屏绘制。EASY 0.474、NORMAL 0.493、HARD 0.508 ms/帧；受控场景中英雄机移至画面外，无击杀及声音事件。这不是完整压力测试、真实帧率或迁移前后对比。
- 工作站资源检查：31GiB内存、约28GiB可用，24GiB交换空间未使用，工作区所在盘约384GiB可用（安装前采样）。
- bash scripts/android-build.sh assembleDebug lintDebug：43项任务执行成功；APK签名校验通过。Lint 无错误，2项占位工程警告：备份规则未显式提供、未设置应用图标。正式界面阶段处理。
- git diff --check、shell语法检查、安装脚本Python语法检查通过。
- 人工代码检查：自定义背景相关符号在活动源码和测试中无残留；移除专属测试未掩盖其余测试失败。

### 验证边界

本机无GUI、无连接设备，因此未运行APK和人工试玩。APK安装、启动、触摸体验和双模拟器网络交互须在Mac模拟器继续验证。当前占位Android工程尚未接入桌面规则。单次离屏冒烟结果仅说明该场景未见明显阻塞，不宣称整体性能或真机兼容性已验收。

## 2026-11-25 实验一至四

- 实验一任务书已提交。Android 工程名为 `AircraftWar2026`，最低 API 为 30，日常开发使用 GitHub，Gitee 用于课程交付。
- 实验二按启动工程 `a0f41f9`、图片资源 `b9eccbf`、绘制循环 `091bfee`、交互与游戏规则 `0070984` 保留四阶段提交。Android 的 `BaseGame` 处理触摸、画布和游戏线程，桌面 Swing 面板与 Android 游戏页面调用同一个 `GameEngine`。逻辑尺寸保留原始精灵尺寸。
- 实验三在 `510cefb` 添加难度菜单及局终主线程通知，在 `16bbe58` 接入背景音乐与短音效。背景音乐开关控制普通及 Boss 背景音乐，命中等短音效独立播放。
- 实验四在 `ea3e0b4` 接入 SQLite 和本地排行榜。桌面 `FileScoreRecordDao` 与 Android `SqliteScoreRecordDao` 实现同一个 `ScoreRecordDao`，共同使用 `ScoreRecord` 和 `ScoreBoardService`。Android 用数据库记录 ID 识别删除目标，成绩按难度隔离，难度与背景音乐开关保存在 SharedPreferences。

### 实验二 AI 使用记录

| 原计划 | 求助内容与采纳结果 | 验证 |
| --- | --- | --- |
| 按四阶段迁移上学期的 Java 游戏 | 用 AI 阅读指导书和代码，梳理 Swing、视口与图像尺寸的依赖。采用共享规则与平台界面分工，复用原有工厂、策略、观察者和模板方法。 | 使用现有 JUnit 测试复核碰撞相关规则、难度、道具和连击。 |
| 使用 Android 资源和 `SurfaceView` | 参考课程的 `SurfaceViewDemo`，由 AI 协助实现图片缓存、绘制线程、逻辑坐标缩放和触摸输入。 | 分阶段构建 Debug APK，复核退出后停止循环的调用链。 |
| 按课程要求保留提交记录 | 项目作者确认工程名称、API、指导书类名和交付远端。AI 按功能边界提交并记录验证结果。 | 用 Git 历史核对四阶段提交。 |

### 本轮构建与回归

- 桌面 28 项 JUnit 测试通过，三档难度离屏更新与绘制冒烟检查通过。
- 直接运行 Android 构建使用的共享 Java 模块，三档难度均通过双方命中、扣血、击毁计分、独立英雄机状态和局终事件只发出一次的检查。13 张精灵图片的原始尺寸均与碰撞配置相符。
- 在工作站直接执行排行榜建表和删除语句，验证数据库重新打开后保留记录、难度隔离、重复结算以及按 ID 删除同值记录。
- Android `assembleDebug` 与 `lintDebug` 通过，Lint 无错误或警告。APK 声明最低 API 30，Debug 签名校验通过。

### 设备验收

- 初次在 Linux 工作站使用软件模式运行 API 30 模拟器时，Android 系统进程异常退出。账户加入 `kvm` 组后，通过 `sg kvm` 启动新的模拟器进程，`-accel-check` 确认可用。AOSP API 30 模拟器使用 KVM 加速后正常启动。
- 在模拟器安装并启动空壳、绘制版、可玩版和最终版 APK，检查启动页、滚动背景、英雄机拖动、射击、命中、生命值和计分。验收完成后检查 Logcat，未发现应用进程崩溃。
- 通过设备端检查验证三档难度与设置保存、离开游戏后线程停止、切入后台暂停与回到前台恢复、普通与 Boss 背景音乐的播放状态切换，以及四种短音效资源的加载。无窗口模拟器未连接宿主音频输出，听感未试听。
- 在正常游戏中触发结算并保存姓名与成绩。开启飞行模式后重启应用，确认原记录可读取，删除后榜单恢复为空。设备端数据库检查通过难度隔离、同分按时间及姓名排序、重复结算去重、数据库重新打开和按 ID 删除同值记录。
