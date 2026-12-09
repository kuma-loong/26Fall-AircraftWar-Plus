# AircraftWar Plus

这是哈尔滨工业大学（深圳）《软件构造实践》课程的综合实验项目，基于 2026 春季学期完成的 [Java/Swing 飞机大战](https://github.com/kuma-loong/AircraftWar/)，开发面向 Android 平台的纵向卷轴射击游戏，由本人独立完成。

项目通过迁移既有游戏功能，实践 **Android 应用开发**、**面向对象设计**、**数据存储**及**网络通信**，并扩展联网竞赛和创新玩法。

## 🛠 技术栈

- **开发语言**：Java（JDK 17）。
- **目标平台**：Android，工程名为 `AircraftWar2026`，最低支持 Android 11（API 30），当前编译及目标 API 为 35。
- **构建工具**：Gradle 8.11.1、Android Gradle Plugin 8.9.2。
- **测试框架**：JUnit 5（桌面代码回归测试）。
- **开发环境**：Linux 工作站、VS Code Remote SSH；Mac 运行 Android 模拟器。

## 🚀 迭代里程碑（实验特性）

Android 版已接入三档难度、触摸操控、Boss 战、道具、连击、背景音乐和音效，并用 SQLite 保存各难度的本地排行榜。桌面版与 Android 版复用游戏规则、成绩模型及 DAO 接口。

### 实验一：Android 开发技术与项目初始化

- 完成项目任务书，明确功能迁移及网络功能设计。
- 配置独立管理的 Java、Android SDK 和命令行开发工具。
- 建立 Android 工程、项目说明与开发计划。

### 实验二：代码迁移

- 迁移飞行器、子弹、碰撞检测、敌机生成及道具效果。
- 保留工厂、策略、观察者等已有设计结构。
- 迁移难度递进、Boss 战及连击计分规则。

### 实验三：界面与音效

- 实现难度菜单、游戏结算和页面跳转。
- 适配背景音乐、Boss 音乐和动作音效。
- 处理游戏暂停、恢复及资源释放。

### 实验四：排行榜与存储

- 实现按难度区分的本地排行榜。
- 用 SQLite 保存游戏成绩，用 SharedPreferences 保存难度与背景音乐开关，支持离线使用。

### 实验五：网络对战

- Android 通过局域网服务发现加入双人房间。双方准备后独立游玩，实时同步比分并统一结算。
- 单机成绩可上传至联网排行榜，按难度查询。工作站上的服务端通过 SQLite 保存成绩。
- 阵亡玩家可以观看仍在比赛的对手，退出观战后返回比分等待页。

### 实验六：扩展功能

- **每日挑战与在线排行榜**：获取统一挑战配置，上传成绩并查询当日排名。
- **连击能量与主动护盾**：通过连击积累能量，释放限时护盾抵挡一次致命伤害。

### 实验七：结题验收

- 完成游戏流程、存储与双客户端网络交互验证。
- 整理源码、APK、运行说明及结题报告。

## 🎮 运行说明

以下命令在项目根目录执行，工作站环境通过脚本启用。

### 1. 启用开发环境

```bash
source scripts/env.sh
```

新 Linux x86_64 工作站可通过 `python3 scripts/setup-environment.py` 安装所需工具。

### 2. 编译桌面代码并运行测试

```bash
bash scripts/check-desktop.sh
```

VS Code 中也可运行 `Check Desktop` 任务。在具有图形显示的环境中，可运行 `Run Game` 任务，或执行：

```bash
java -cp out/production edu.hitsz.application.Main
```

### 3. 构建 Android 应用

```bash
bash scripts/android-build.sh assembleDebug
```

生成的 APK 位于 `android/app/build/outputs/apk/debug/app-debug.apk`。下载至 Mac 并启动 Android 模拟器后，在 Mac 执行：

```bash
adb install -r app-debug.apk
```

打开应用后选择难度并开始游戏，拖动屏幕操控英雄机。游戏结束后可保存成绩，也可从菜单打开当前难度的本地排行榜。

### 4. 在 Linux 工作站部署实验五服务端

```bash
bash scripts/build-server-image.sh
docker compose up -d --wait
bash scripts/publish-lan-server.sh
```

构建脚本使用项目的 Gradle Wrapper 生成 Java 17 程序，再打包 Docker 镜像。Compose 在宿主机发布 TCP `8888` 和 HTTP `8080`。容器使用非管理员账户和具名数据卷 `ranks`。日常停止服务使用 `docker compose stop`，重新创建容器使用 `docker compose up -d --force-recreate --wait`，两个命令都会保留成绩。

发布脚本通过工作站的 Avahi 注册服务，持续运行期间 Android 可自动发现。发布进程可以交给工作站的用户级 systemd 服务管理。

```bash
systemd-run --user --unit=aircraftwar-discovery --property=Restart=on-failure \
  --working-directory="$PWD" /usr/bin/bash scripts/publish-lan-server.sh
```

普通 APK 使用 NSD 查找服务。调试时可用 `-PaircraftwarHost=<服务端地址>` 预设地址。在同一台 Linux 工作站运行的 Android 模拟器可使用 `10.0.2.2`。Mac 模拟器和安卓真机联调时使用工作站在局域网中的地址。备用云端部署可以配置域名，榜单通过 HTTPS 代理访问时附加 `-PaircraftwarRankScheme=https -PaircraftwarRankPort=443`。

### 5. 在 Linux 双模拟器上验收

启动两台 Android 模拟器后，用 `adb devices` 查看序列号。验收脚本会创建独立的测试容器和数据卷，并将带有预设地址的同一份 Debug APK 安装到两台模拟器。

```bash
bash scripts/check-lab5-emulators.sh emulator-5570 emulator-5572
```

验收包含准备开局、比分更新、阵亡观战及退出重进、统一结算、断线、成绩去重和难度隔离、跨设备查榜、容器重建后数据保留，以及服务停止后的单机成绩保存。测试使用本机端口，运行前需让出 `8888` 和 `8080`。

## 📝 目录结构简述

- `src/edu/hitsz/application`：桌面版入口、游戏调度、界面及音频管理。
- `src/edu/hitsz/aircraft`：英雄机与各类敌机。
- `src/edu/hitsz/bullet`、`src/edu/hitsz/item`：子弹、道具及效果规则。
- `src/edu/hitsz/shootstrategy`、`src/edu/hitsz/factory`：射击策略与实体工厂。
- `src/edu/hitsz/dao`：排行榜记录与数据访问。
- `test/`：桌面代码回归测试。
- `android/app/`：Android 应用，按主菜单、游戏、联机页面、榜单、网络与设置划分源码目录。
- `network-protocol/`：Android 与 Java 服务端共用的 TCP 消息、观战快照和 HTTP 榜单数据。
- `server/`：独立 Java 服务端与 Docker 镜像定义。
- `android/game-core/`：Android 构建复用的 Java 游戏规则和 DAO 接口，源码位于 `src/edu/hitsz`。
- `scripts/`：环境配置、构建及验证脚本。
- `docs/`：本学期工作记录。
- `archive/2026-spring/`：上学期项目资料。
- [PLAN.md](PLAN.md)：本学期开发计划。
