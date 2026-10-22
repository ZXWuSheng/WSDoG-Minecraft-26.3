# 无声无息:神明吞噬者（WSDoG）

**中文** | [English](docs/README.en.md)

由 **ZX_Wu_Sheng** 制作的独立终局彩蛋 Boss 模组，以《泰拉瑞亚》灾厄 Mod 中的神明吞噬者为灵感，为 Minecraft 加入巨型装甲长虫、两阶段战斗、空间裂隙、激光阵列和专属动态血条。

**版本：0.3.0beta · Minecraft Java 26.3 · NeoForge 26.3.0.92 · Java 25**

[下载版本](https://github.com/ZXWuSheng/WSDoG-Minecraft-26.3/releases) · [更新日志](CHANGELOG.md) · [验证记录](docs/repository-validation-0.3.0beta.md) · [素材署名](THIRD_PARTY_NOTICES.md)

## 安装与独立运行

| 项目 | 要求 |
| --- | --- |
| Minecraft Java | **26.3** |
| NeoForge | **26.3.0.92**，与元数据精确依赖一致 |
| Java | **25** |
| 模组文件 | `WSDoG-0.3.0beta.jar` |
| 安装位置 | 客户端和服务端均放入 `mods/` |
| 其他必装 Mod | **无** |

从 Releases 下载 JAR，退出游戏或停服后移走旧版 WSDoG，再放入新包。不要同时安装两个版本。内部 Mod ID 为小写 `wsdog`，展示品牌为 WSDoG。

**可以独立添加到纯 NeoForge 实例。** WSEE、WSET、TimeAdventure（TEA）、GeckoLib 和 Iris 均不是本模组的必装前置。WSET 星光弹等兼容逻辑用于已安装对应模组的环境，不需要为了运行 WSDoG 安装它们。默认数值面向 **100 点以上生命的成长角色**，并不代表原版 20 点生命配装的难度已经平衡。

## 如何获得召唤物

1. 击败末影龙。每次有玩家击杀归属的胜利，包括复活后再次击败，默认有 **25% 概率**获得一枚「神明吞噬者召唤物」。
2. 召唤物直接进入击杀者背包；背包满时掉在该玩家脚边。一次末影龙击败只抽取一次，不按参与人数复制奖励。
3. 召唤物可重复使用，没有合成配方，不要求三哨兵或其他 Boss 进度。注册 ID 为 `wsdog:cosmic_worm`。
4. 仅限在**末地的露天、宽阔区域**右键使用。和平难度、空间无效、过近的世界边界或本维度已有仪式／神吞时会拒绝召唤并提示原因。
5. 使用后开始 **410 tick（正常 20 TPS 下约 20.5 秒）准备仪式**：召唤物升起、裂空和裂隙展开，随后 Boss 降临。

管理员的召唤命令也遵守末地限制。多人同时使用不会在同一维度召唤多只神吞。

## 战斗与奖励

- **完整长虫**：头部、24 节身体和尾部沿路径跟随，共享一条生命；头尾承受完整伤害，身体默认承受 40%。命中红闪只出现在被击中的部位。
- **两阶段**：巡航与进攻交替，65% 生命进入二阶段；低于 25% 时强化裂隙突袭。包括火球、CAGE / CHAOS / FAN / GRID 四类激光阵列、三重连射及二阶段粗光束。
- **冲刺预警**：三类冲刺提前 **35 tick／1.75 秒**标出锁定轨道。细边线和稀疏箭头保留透明中心，近视角渐隐；冲刺沿预告路线执行。
- **演出**：青紫渐变台词、裂隙、转场漩涡、逐节瓦解退场，以及带受击残影、外框流光、阶段变色和低血量裂纹的动态血条。
- **环境**：天空和雾色为客户端效果，不修改世界时间、昼夜规则或太阳／月亮位置；可降低氛围强度或启用低闪光。
- **索敌**：覆盖同一维度。附近目标消失而远处仍有有效玩家时，超过 512 格可通过裂隙转移接敌，保留安全距离和接触宽限。不会跨维度追击；已参战玩家临时离开维度时默认有 60 秒返回窗口。
- **战利品**：只掉落 **1 枚神明吞噬者奖杯**，可放在地上展示、破坏回收或佩戴在头部，并结算参与者进度。不掉落武器或宇宙锭。

## 当前默认数值

以下为 **0.3.0beta** 源码默认值。1 颗心 = 2 HP；表中攻击数值是护甲、保护、抗性等减伤前的基础值，不等于最终扣血。

| 项目 | 默认值 |
| --- | ---: |
| 单人最大生命 | 6000 HP |
| 2／3／4 人最大生命 | 9600／13200／16800 HP |
| 人数缩放上限 | 按 4 人计算 |
| 头／尾承伤 | 100% |
| 身体承伤 | 40% |
| 每次神吞伤害造成的单件护甲基础耐久消耗上限 | 2，再受耐久附魔影响 |

人数在开战初始化时按附近 96 格内有效玩家锁定，中途加入或退出不会即时重算血量。原生最大生命、实际生命和血条一致；百分比武器读取真实生命值。

| 攻击 | 一阶段 | 二阶段 |
| --- | ---: | ---: |
| 头部接触／冲刺 | 100 | 150 |
| 身体及尾部接触 | 12 | 18 |
| 火球直接命中 | 40 | 60 |
| 普通激光 | 60 | 90 |
| 粗激光 | — | 157.5 |
| 弑神灼烧，每 10 tick | 3 | 3 |

灼烧持续 100 tick，重复命中刷新时长、不无限叠层。直接伤害受阶段、世界难度与挑战设置影响；灼烧不乘阶段／挑战倍率。接触与光束有每名玩家的命中间隔，并保留伤害冷却，不能靠多节重叠按体节数倍增。

身体接触 **12**、灼烧 **3** 是前轮停止自动实战时保留的试调，**尚未通过完整生存通关平衡验收**。历史 0.2.8 文档和 `config-presets/` 中仍为身体 20／灼烧 6；不要将旧预设误当成本版本默认值。旧实例配置不会因更换 JAR 自动重置，迁移时按需合并设置。

## 配置与命令

首次运行后生成 `config/wsdog-synced.toml`（游戏逻辑，由服务端同步）和 `config/wsdog-client.toml`（本地显示与声音）。修改服务端配置建议停服后进行。

| 配置 | 默认值 | 用途 |
| --- | --- | --- |
| `dragonSummonDropChance` | `0.25` | 末影龙召唤物掉落概率，范围 0–1 |
| `boss.health` | `6000.0` | 单人基础真实生命 |
| `boss.bodyDamageTaken` | `0.4` | 身体承伤系数 |
| `boss.armorWearLimit` | `2.0` | 单次神吞伤害的每件护甲耐久损耗上限，不降低生命伤害 |
| `boss.laserDensity` | `0.25` | 实际光束密度，显示与判伤使用同一布局 |
| `boss.challenge` | `false` | 自定义挑战：节奏加快、直接伤害增加 25%；不是炼狱模式 |
| `boss.abandonTicks` | `200` | 无有效目标时的普通撤离等待 |
| `boss.dimensionReturnTicks` | `1200` | 参战者临时离开维度后的返回窗口 |
| `customBossBar` | `true` | 自绘血条开关 |
| `bossMusic` / `bossMusicVolume` | `true` / `0.8` | Boss 音乐开关与独立音量倍率 |
| `lowFlash` | `false` | 关闭镜头震动、闪屏和装饰脉冲，保留危险预警 |
| `atmosphereStrength` | `1.0` | 战场氛围强度，范围 0–1 |

管理员命令：`/devourer summon`、`/devourer clear`、`/devourer status`、`/devourer hitboxes`。客户端按 F3+B 查看实际碰撞盒。

## 音乐与音效

Boss 音轨走**敌对生物／怪物叫声**与**总音量**，不受原版“音乐”滑块控制。单人真正暂停时暂停并续播，阶段切换使用约 3.5 秒交叉淡化；多人服务器继续运行时，打开菜单不暂停战斗。

原作灾厄音乐和音效**不包含在仓库或发行 JAR 中**，由独立的可选本地资源包提供；无该包时使用 Minecraft 声音回退。已有本地包 `WSDoG-Calamity-Audio-26.3.zip` 放入客户端 `resourcepacks/` 并启用，服务端不需要安装。原作音频的公开分发授权尚未确认，因此不作为 Release 附件提供。

## 开发、构建与目录

安装 JDK 25 并使 Gradle 使用它，随后在项目根目录运行：

```powershell
.\gradlew.bat test build --console=plain
.\gradlew.bat runClient --console=plain
```

Linux/macOS 使用 `./gradlew test build` 和 `./gradlew runClient`。构建产物为 `build/libs/WSDoG-0.3.0beta.jar`。仓库包含 Gradle Wrapper，不包含 JDK、运行世界、缓存或第三方测试模组。

本机已有 `.tools/jdk25/` 时可使用 `scripts/gradle.ps1`；此脚本优先选择项目内 JDK，不修改系统全局 Java。`.run/` 提供 IDEA 入口，首次克隆后需将 Gradle JVM 设为自己的 JDK 25；本机调试路径需要按环境调整。更多说明见 [IDE 启动](IDE启动说明.md)。

| 目录 | 内容 |
| --- | --- |
| `src/main/java` | Boss、物品、服务端逻辑、客户端表现与可选兼容 |
| `src/main/resources` / `src/main/templates` | 正式资源、双语文本及模组元数据 |
| `src/test` / `src/gameTest` | 单元测试与独立 QA 夹具，不进入发行 JAR |
| `art/` | 已采用模型、HUD 源工程及许可来源备份 |
| `docs/` | 英文 README 和仓库验证补充 |
| `scripts/` | 本地构建、资源和开发服务端辅助脚本 |
| `config-presets/` | 历史 0.2.8 数值预设，差异见上文 |

普通客户端与自动 QA 使用不同目录；助手客户端测试始终静音。`runQaClient` 会自动操作 QA 世界并退出，不是日常游玩入口。`scripts/start-test-server.ps1` 依赖本机另行安装的 `.tools/production-server/`，不适用于刚克隆而未配置的环境。

## 验证范围与已知限制

- 0.3.0beta 构建、4 项单元测试、打包元数据和双语介绍检查通过。
- 2026-10-22 已使用仅含 **Minecraft + NeoForge + WSDoG** 的本地专用服务端启动到 `Done`，并执行 `stop` 正常保存退出，证明运行不要求 WSEE／WSET／TEA。
- 前轮已检查 WSET 星光弹头／身体／尾命中及护甲耐久上限；其记录不是所有第三方装备的全面兼容保证。
- 自动完整生存通关、2–4 个真实客户端完整联机、新版模组菜单截图仍未完成验收。自动实战已按作者要求停止，未把中止结果计为通过。
- 现有 Windows 环境有性能计数器／Netty 原生传输诊断；缺少 WSET 时可选 Mixin 会报告目标类不存在，但不妨碍独立服务端启动。细节见 [仓库交付验证](docs/repository-validation-0.3.0beta.md)。
- Iris 及个别光影有历史定向检查，不代表任意版本、任意光影都兼容。

## 作者、引用与素材

本模组作者：**ZX_Wu_Sheng**。这是独立同人项目，非 Calamity 官方作品，以下原作者并非本项目共同作者。

| 来源 | 作者与用途 |
| --- | --- |
| [Terraria Calamity Mod](https://github.com/CalamityTeam/CalamityModPublic) | **Calamity Team**：角色、设定及原作音效参考 |
| [MC Calamity](https://modrinth.com/datapack/mc-calamity) | **[Scourge Nerds](https://modrinth.com/organization/calamity-mc)**：头、身体、尾模型与共用贴图，来源版本 0.2.5，采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)；本项目调整尺寸、动画与体节组织，奖杯由头部模型改编 |
| [Devourer of Gods / DoG](https://www.curseforge.com/minecraft/mc-mods/dog) | **Yuruni**：攻击、召唤仪式和特效节奏参考，参考版本 1.2.0 / 1.21.1 NeoForge hotfix1；未附带其代码和美术资源 |
| [Calamity Music](https://github.com/CalamityTeam/CalamityModMusicPublic) | **DM DOKURO**：《Scourge of the Universe》《Universal Collapse》，用于独立的可选本地音频包 |

**本项目原创：UI 绘制、血条美术与运行时视觉特效，由 ZX_Wu_Sheng / WSDoG 项目制作。** 上述战斗与演出参考不代表使用了参考 Mod 的 UI 或特效素材。

**原作素材：召唤物图标采用《泰拉瑞亚》灾厄 Mod 自带图标，来源为 Calamity Team。** 作者提供该原图用于本项目，图标本身归原作素材署名。Boss 模型与共用贴图的来源另见上表；当前保留已确认的原始 99 个块，已撤回的分层改模不参与发行。

项目原创部分采用 [All Rights Reserved](LICENSE)；第三方资产保持各自许可，不受该声明替代。详见 [完整来源、校验和与改编记录](THIRD_PARTY_NOTICES.md)，NeoForge 模板许可见 [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt)。
