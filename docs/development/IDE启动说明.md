# IDE 启动

本机工程：`E:/无声无息/彩蛋boss：神明吞噬者`。固定 Minecraft 26.3、NeoForge 26.3.0.92、Java 25。

## IntelliJ IDEA

工程已配置 Gradle Wrapper、Gradle 构建委托，以及本机现有的 `temurin-25` SDK（25.0.4）。不使用系统 Java 11。打开本工程，若 IDEA 已经打开，则在 Gradle 面板点击一次“重新加载所有 Gradle 项目”。运行配置保存在 `.run/`，不依赖临时工作区配置。

| 顶部运行配置 | 用途 |
| --- | --- |
| **DoG - Client** | 普通客户端，进入标题界面，自行选择世界 |
| **DoG - Play World** | 直接进入已有 `Devourer-QA` 世界，手动试玩，不自动操作或退出 |
| **DoG - Client Debug** | 选择后点击调试按钮，支持 Java 断点；启动前编译并准备客户端参数 |
| **DoG - Server** | 独立服务端，工作目录 `runs/server` |
| **DoG - Tests** | 单元测试和 GameTest 自动战斗检查 |
| **DoG - QA (auto-exit)** | 自动安排演出、截图和退出；会修改 QA 世界场景 |

点击绿色三角运行。`Client Debug` 指向项目内 `.tools/jdk25/jdk-25.0.4.1+1`。IDE 同步后插件还可能生成 `Minecraft ...` 配置，日常使用上表的 `DoG - ...` 入口即可。

普通客户端和手动试玩只加载主 Mod；测试模组仅在自动验收和 GameTest 中加载。正常试玩资源位于 `run/`，既有音频资源包与世界继续沿用。自动验收已迁往 `runs/qa/` 独立实例并始终静音，截图也位于该目录；不会改变正常游戏音量。不要同时启动两个客户端占用同一个世界。

服务端初次运行会生成 `runs/server/eula.txt`，需要你阅读并自行接受 Minecraft EULA 后才能创建世界。

## VS Code

打开本项目文件夹，使用“终端 → 运行任务”，选择 `DoG: 启动客户端` 或 `DoG: 进入试玩世界`。`Ctrl+Shift+B` 构建 JAR。

这些任务通过项目脚本选择 Java 25；无需手动修改系统 JAVA_HOME。Java 编辑与调试扩展已列入工作区推荐，当前配置不假定这些扩展已经全部安装。VS Code 此次提供任务启动入口；直接 Java 断点调试使用 IDEA 的 `DoG - Client Debug`。

## 命令行备用入口

```powershell
.\scripts\gradle.ps1 prepareIdeRuns --console=plain
.\scripts\gradle.ps1 runClient --console=plain
.\scripts\gradle.ps1 runPlayClient --console=plain
```

第一条只编译并准备运行文件，不进入游戏。删除 `build/` 后可重新执行；IDEA 的调试配置也会自动准备必需文件。

Gradle 运行模型使用本项目锁定的 ModDevGradle 2.0.148；配置方式参照 [官方运行配置文档](https://github.com/neoforged/ModDevGradle#runs)。这次只调整启动配置，不修改 Boss 战斗代码或已交付 JAR。

## 本次检查

2026-10-21：`.run` XML 和 VS Code JSON 解析通过；普通 Gradle 与 IntelliJ 模式下的 `prepareIdeRuns` 均成功。IDEA 已重新生成五个 `Minecraft ...` 运行配置，`DoG - Client` 已设为当前选择。

随后使用 IntelliJ 模式执行 `runClient`：成功创建游戏窗口、加载 NeoForge 26.3.0.92 和本 Mod、启用灾厄音频资源包，声音引擎与纹理图集初始化完成，未加载自动验收模组。启动日志位于 `.tools/archive/2026-10-22-workspace/logs/ide-client-startup.log`。启动时仍有既有的 Windows 性能计数器 / OSHI 警告，未阻止游戏加载。当时未实际连接断点或完成服务端世界启动。

## 0.2.2 的服务端与光影测试入口

品牌现为 `无声无息:神明吞噬者（WSDoG）`，Mod ID 按 Minecraft 规则使用小写 `wsdog`。已有 IDEA 调试入口已同步新 ID。构建使用 `scripts/gradle.ps1 build`，产物为 `.tools/archive/2026-10-22-workspace/old-builds/WSDoG-0.2.2-alpha.jar`。

已经安装可运行的独立 NeoForge 26.3.0.92 测试服务端：执行 `scripts/start-test-server.ps1`，然后在游戏多人页面连接 `127.0.0.1:25576`。输入 `stop` 正常关服。这个入口默认只加载主模组，不加载自动战斗测试脚本；存档位于 `.tools/production-server/wsdog-dedicated-qa`。它仅绑定本机地址，是离线验证环境，不是公网开服配置。

自动验收使用 `-Automated` 开服，再执行 `scripts/gradle.ps1 runQaClient -PqaRemote=true`。自动客户端仍独立静音。Iris 测试额外使用 `-PqaShader=true`，只在测试模组内切换成发行客户端的渲染校验模式，以绕过 Iris 1.11.7 的 IDE 严格校验问题；主模组不关闭校验。光影文件及版本、验证范围和已知限制见 `docs/validation/验证记录-0.2.2.md`。
