# 仓库交付验证 / Repository validation — 0.3.0beta

2026-10-22 · Minecraft 26.3 / NeoForge 26.3.0.92 / JDK 25

## 署名修订 / Attribution correction

作者确认 UI 绘制、血条美术和运行时视觉特效为 WSDoG 原创，召唤物图标来自灾厄 Mod / Calamity Team。中英文 README、模组菜单和素材记录已同步；版本保持 `0.3.0beta`。

The author confirmed that the UI, boss-bar artwork and runtime visual effects are original WSDoG work, while the summon icon comes from Calamity Mod / Calamity Team. Both READMEs, the mod menu and asset notices were corrected without changing the version.

修订构建通过。逐项比较新旧 JAR，仅 `META-INF/THIRD_PARTY_NOTICES.md`、`META-INF/neoforge.mods.toml` 及两份语言 JSON 改变；所有游戏类和图片等其余条目字节一致。本次没有重新运行战斗。当前修订包 SHA-256：

The corrected build passed. Entry-by-entry comparison found only the notices, mod metadata and two language JSON files changed; all gameplay classes and image assets are byte-identical. Combat was not rerun. Current corrected JAR SHA-256:

```text
6ED29F099D2DB920C8F55D5F364923929D7D4E4D47D0E00DA1B6D80D1B222353
```

下文保留修订前的实际开服验证与原始校验值。/ The startup test and original checksum below are retained as historical evidence from before this text-only correction.

## 独立服务端 / Standalone dedicated server

本轮执行 `scripts/start-test-server.ps1`，使用已经安装的本地生产 NeoForge 服务端，启动发行 JAR。`mods/` 仅有 `WSDoG-0.3.0beta.jar`；加载列表只有 Minecraft、NeoForge 和 WSDoG，没有 WSEE、WSET、TEA 或自动战斗测试模组。

The existing local production NeoForge installation was launched with `scripts/start-test-server.ps1`. The only file in `mods/` was `WSDoG-0.3.0beta.jar`. The mod list contained Minecraft, NeoForge and WSDoG, without WSEE, WSET, TEA or the automated combat harness.

- 16:26:55 CST：到达 `Done (0.228s)!`，世界与网络启动完成。 / Reached `Done`; world and server startup completed.
- 16:28:03 CST：发送 `stop`，保存玩家和三个维度并正常退出，退出码 0。 / Sent `stop`; players and all three dimensions saved, exit code 0.
- 本地完整日志：`.tools/archive/2026-10-22-workspace/logs/standalone-server-0.3.0beta.log`，不上传机器运行日志。 / Full log remains local and is not uploaded.
- 测试服只绑定 `127.0.0.1:25576`，没有开放公网。 / The test server was bound to loopback only.

这验证了发行包可以不依赖装备／成长模组启动，未进行玩家连接或完整战斗。此前 `docs/validation/验证记录-0.3.0beta.md` 中的“未重新验证独立服务端”描述的是本次补测前的状态，此项由本记录补充。

This verifies standalone release-JAR startup, not client connections or a complete encounter. It supplements the earlier version report, which was written before this standalone check.

## 启动诊断 / Startup diagnostics

Windows 性能计数器（OSHI / Perflib）查询异常及 Netty Linux epoll 本机探测产生了错误诊断，服务端随后正常完成启动和保存退出。未将该次运行描述为“零警告”。

Windows performance-counter queries (OSHI / Perflib) and Netty's Linux epoll probe emitted diagnostics. Startup and graceful shutdown nevertheless completed; this is not described as a warning-free run.

未安装 WSET 时，`@Pseudo` 可选 Mixin 的 `StarlightBoltEntity` 目标会报告类不存在。该类不是强制依赖，实际启动未因此中止。本轮没有为了消除诊断而变更游戏代码。

With WSET absent, the optional `@Pseudo` Mixin reports its missing `StarlightBoltEntity` target. That class is not a required dependency and did not stop startup. No gameplay code was changed to silence diagnostics.

## 构建与验收边界 / Build and limits

`scripts/gradle.ps1 test build prepareIdeRuns --console=plain` 已通过，4 个现有 JUnit 用例通过；JAR 元数据、双语介绍、作者与署名已核对。署名修订前、用于独立服务端启动验证的原始 JAR SHA-256：

```text
605D7D8ABE86773935EC74406DD5E19BEF9AEB6404C36EC20A26D23E59762D86
```

The build and four existing JUnit tests passed. Packaged metadata, both descriptions, author and attribution were checked. The checksum above identifies the original JAR used for the standalone server check, before the attribution correction.

另外从 Git 暂存树导出仅含待提交文件的干净源码副本，在该副本执行 `gradlew.bat test build --console=plain`，5 秒完成构建，4 项测试通过。该副本不含原工作区的 `.tools/`、生成资源或第三方 Mod，说明提交内容足以构建；JDK 与依赖缓存由本机提供，不属于离线安装测试。仅清理了三个源码／说明文件末尾的空行，没有变更游戏行为；发行附件使用前述已验证 JAR。

A clean source copy exported from the staged Git tree also passed `gradlew.bat test build --console=plain` and all four tests. It contained no original-workspace tooling, generated assets or third-party mods. The machine supplied JDK/dependency caches, so this was not an offline installation test. Three trailing blank lines in source/notices were cleaned up without changing gameplay; the release attachment remains the verified JAR identified above.

新菜单视觉、完整自动生存通关、真实多人联机和任意第三方光影组合仍不计为通过。原作音轨、测试世界、运行日志、反编译参考和本机签名配置均不上传；仓库包含构建源码、已采用素材源文件和引用记录。

New-menu visuals, a complete automated survival victory, real multiplayer and arbitrary shader combinations remain unverified. Original audio, worlds, runtime logs, decompiled references and machine signing configuration are excluded; buildable source, adopted editable assets and attribution are retained.
