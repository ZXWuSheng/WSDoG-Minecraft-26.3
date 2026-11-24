# 更新日志 / Changelog

## 1.0.1 — 2026-11-24 模组菜单 / Mod menu

- 接入 NeoForge「配置」按钮，为客户端与玩法设置补齐中英文名称和提示。模组介绍说明召唤、战斗、奖励和设置入口，作者署名为 `ZX_Wu_Sheng`。
- Connected the NeoForge Config button and localized client and gameplay settings in English and Simplified Chinese. The mod description explains summoning, combat, rewards and settings, and credits `ZX_Wu_Sheng` as the author.
- WSDoG 中文配置首页显示「同步选项」，并统一设置术语。模组详情的名称、许可和鸣谢随游戏语言切换。
- Localized the sync heading on the WSDoG config screen and the name, license and credits in the WSDoG mod details.

## 1.0.0 — 2026-11-23

- 将 `0.3.2-beta` 重新打包为 `WSDoG-1.0.0.jar`，模组菜单中的版本号同步为 `1.0.0`。
- Repackaged `0.3.2-beta` as `WSDoG-1.0.0.jar`. The in-game mod list now shows `1.0.0`.

## 0.3.2-beta — 2026-11-23 冲刺受击与二阶段 / Dash hitboxes and phase two

- 移除三类特殊冲刺的位置标记，蓄力保留 35 tick。普通追击可转向横移的玩家并贴地追撞，头、身分别判定接触伤害。受玩家命中后，神吞会向一侧游开再接敌，二阶段侧移更久。
- 同维度的目标失效或返回时立即重选，远距裂隙转移前优先检查附近战斗玩家。
- 四档的头、身体和尾部受击盒每侧外扩从 2 格增至 3.5 格，冲刺时外扩 5 格。神吞撞击玩家仍按头部 7.2 格和身体 6.1 格宽度判定。
- 正常、普通、困难二阶段每次灼烧降低 30%，二阶段直伤降低 10%，追击／冲刺速度系数降至 1.25。各档沿用原有攻击间隔，炼狱沿用原有单击伤害。
- 头、身、尾、火球、激光和灼烧共用每名玩家独立的 20 tick 受伤冷却。体节背部晶核、甲缝和鳍尖局部发光，遮罩沿用原贴图的青色与紫蓝色像素。
- 头顶两对青色眼睛、口腔的粉色亮纹和双颚内齿的原色高光也会发光。内齿高光随各自的颚开合。
- 重做出场与转阶段。召唤物飞向神吞实际穿出的裂口，尾节穿过后裂口闭合。转场采用灾厄的青色与品红色门户、三次增强的空间裂纹、内收光环和冲出时的火花。裂隙内壁使用新制星尘材质。
- 转场和二阶段突袭的裂纹固定在世界中，裂尖依次到达各个分叉。冲出时的亮光沿原有裂纹传播，冲刺尾迹在镜头附近淡出。
- 第一人称分叉叠加早期的紫色玻璃细纹，冲出后从裂尖向屏边褪去。三次裂响逐拍增强镜头震动，破口、两阶段的冲刺与近身咬合、激光开火各有短促余震。低闪光时镜头平稳。激光、冲刺、触碰、火球和持续灼烧均能对路径上的生物造成伤害。
- 普通激光沿青色单束掠过梭形亮点，重型激光在紫红双轨间卷起螺旋波和分叉电弧。两者都在发射前以断线标出范围。
- 冲刺重绘了随双颚张合的品红、青色钩形光刃。起冲拖出两侧光带，在锁定点咬合并向前迸出火花。普通追撞、火球尾焰、命中和灼烧也有各自的特效。
- Removed the positional markers for all three special dashes. Each still winds up for 35 ticks. Ordinary pursuit now tracks lateral movement and rams grounded players with head and body contact. Player hits can trigger an evasive turn, with a longer turn in phase two.
- The boss reacquires an eligible player immediately after target loss or a return to the arena, and checks for nearby combatants before relocating to a distant target.
- All tiers use 3.5 blocks of hitbox padding per side on the head, body and tail, rising to 5 blocks during dashes. The head and body deal contact damage within separate widths of 7.2 and 6.1 blocks.
- Phase-two burn damage per hit falls by 30% and direct damage by 10% on Normal, Standard and Hard. Pursuit and dash speed use a 1.25 multiplier on these tiers. Attack intervals and Inferno's damage per hit retain their previous values.
- All Devourer damage, including burn, shares a 20-tick cooldown per player. An emissive mask lights the original cyan and violet-blue pixels on the dorsal crystals, armor seams and fin tips.
- Two pairs of cyan eyes, pink mouth markings and highlights on the inner teeth now glow in their original colors. The tooth highlights follow each jaw as it opens.
- Rebuilt both cinematics. The summon item flies into the breach where the Devourer emerges, and the breach closes behind its tail. The transition follows Calamity's cyan and fuchsia portal, three-stage reality crack, contracting halo and burst of sparks. Both scenes use a new star-cloud material.
- Anchored the transition and phase-two dash fractures in the world. Tips advance through individual forks, and the launch sends light along the existing seams. Dash wisps fade as they approach the camera.
- First-person edge branches now sit alongside the earlier violet hairline cracks and fade from their tips outward. The three cracks build in strength. The breakthrough, dashes and bites in both phases, and laser ignition each give a short camera shake that decays with distance and time. Low-flash mode keeps the view steady. Dashes, contact, lasers, fireballs and burn can damage other creatures in their path.
- Short spindles travel down a regular cyan beam. Helical waves and forked arcs cross the heavy laser's twin magenta rails. Both mark their extent with broken lines during windup.
- Fuchsia and cyan hooks move with the jaws during a dash. Curved wakes trail the head and the jaws snap at the locked aim point, throwing sparks forward. Contact hits, fireball trails, impacts and burn ticks have distinct effects.

## 0.3.1-beta — 2026-11-19 内置灾厄原声 / Bundled Calamity audio

- 安装 JAR 即可听到 DM DOKURO 的两首神吞阶段曲和 Calamity Team 的 16 个战斗音效文件。音乐沿用敌对生物与总音量设置。
- The JAR includes both boss tracks by DM DOKURO and 16 combat sound recordings from Calamity Team. The Hostile Creatures and Master volume sliders control the boss tracks.

## 0.3.1-beta — 2026-10-29 数值修订 / Balance revision

- 正常档按原版铁套、20 点生命削弱为 300 HP；头／身体／火球／激光基础伤害 6／2／3／4，灼烧每次 0.25，身体承伤提高到 75%。普通改为 800 HP / 10、3、5、7 / 灼烧 0.5 / 身体承伤 65%；困难按旧配置半血、半直伤、半灼烧，身体承伤 ×1.5（上限 1）。炼狱包括自定义配置派生数值全部不变。已开始的战斗保留原快照，重新召唤生效。
- Normal now targets vanilla iron gear and 20 player HP: 300 HP, base head/body/fireball/laser damage 6/2/3/4, burn 0.25 per tick, body damage received 75%. Standard becomes 800 HP / 10,3,5,7 direct damage / 0.5 burn / 65% body damage received. Hard uses half the old configured health/direct damage/burn and body damage received x1.5 (capped at 1). Inferno, including custom configuration-derived stats, remains unchanged. Summon a new encounter to apply the revised stats.
- 四档受击外扩余量由 0.8 格增加到 2 格；模型大小、对玩家接触伤害范围不变。难度界面显示两位有效小数，准确显示 0.25 灼烧。
- All-tier targeting padding increases from 0.8 to 2 blocks; visual scale and outgoing contact range are unchanged. Menu values retain two decimal places where needed for the 0.25 burn value.
- 中央战斗台词改用灾厄维基汉化组 CalamityCN 的 DoGSpawn / DoGPhase2 / DoGPhase3 原文，保留渐变演出并补充来源。
- Chinese combat taunts now use the corresponding CalamityCN strings, with source attribution and the existing gradient presentation.

## 0.3.1-beta — 2026-10-23

- NeoForge 运行依赖放宽为 26.3.0.92 及以上，Minecraft 仍限 26.3；编译基线保持 .92。本次范围调整按用户要求不运行测试。
- Allow NeoForge 26.3.0.92 or later while keeping Minecraft fixed at 26.3 and the build baseline at .92. No tests were run for this dependency-range update, as requested.
- 修复头像裂隙偏右：移除贴图内的静态裂隙，将光晕居中；两侧独立电弧保持左右对称，加入锯齿路径跳动、分叉和游走亮点。低闪光模式保留静态细电弧。
- 测试工具的版本依赖改为由工程版本生成，避免版本升级后仍锁定旧包。
- 标题与顶部装甲、操作按钮与底部尖刺分别预留安全间距；小尺寸布局收起副标题和档位简介，保留核心数值和操作。
- Replace off-centre baked rifts with centred, mirrored lightning meshes: animated jagged paths, forks and travelling highlights. Low-flash mode keeps static fine arcs.
- Generate the QA harness dependency from the project version so version bumps do not leave a stale test dependency.
- Reserve safe header/footer space around the armour; compact layouts hide the subtitle and tier description while retaining combat values and actions.

- 难度界面修订：弃用面具图标，使用已确认的原创神吞血条头部与逐档增强的裂隙；按独立区域排布图标、文字和按钮，修复小尺寸下图标／光晕挤入名称的问题。
- 四个难度头像按用户要求竖向摆放、张口朝上；保留独立的青紫裂隙和选择动效。
- Orient all four difficulty portraits upright with jaws facing upward, retaining cyan/purple rifts and selection animation.
- Revise difficulty portraits using the approved original HUD head and tiered rifts; reserve separate layout areas to prevent icon/glow and label overlap at smaller GUI sizes.
- 新增召唤前【正常】【普通】【困难】【炼狱】选择；正常档恢复原版装备的早期 1000 HP 数值，困难保留已有终局配置。
- 使用 MCP Blockbench 绘制原创青紫装甲界面，加入渐变文字、框体流光、晶核呼吸、选择淡化和低闪光支持。
- 使用服务端数值快照，保留 410 tick 准备仪式；校验菜单归属、物品、玩家和维度，修复同 tick 确认的重复召唤边界。
- Add four per-encounter difficulties with the original vanilla-friendly 1000 HP Normal baseline and configurable endgame tiers.
- Draw original selector assets through MCP Blockbench, with cyan/purple animation and reduced-flash support.
- Validate server-side selection and preserve the ritual; prevent duplicate encounters from same-tick confirmations.

## 0.3.0beta — 2026-10-22

### 中文

- 署名修正：明确 UI、血条和运行时视觉特效为本项目原创；召唤物图标来自灾厄 Mod / Calamity Team。
- 整理为独立 NeoForge 终局彩蛋 Boss 工程；保留 24 节身体、两阶段、裂隙、激光、动态血条与奖杯。
- 版本统一为 `0.3.0beta`；作者为 `ZX_Wu_Sheng`，模组菜单提供双语详细介绍、引用与署名。
- 包含先前的护甲耐久消耗上限、WSET 星光弹体节命中修复，以及身体接触 12 / 灼烧 3 的试调默认值。
- 新建同系列 GitHub 仓库，提供中英文 README、素材来源、构建方式及验证边界；GPG 签名提交。
- 仅加载 Minecraft、NeoForge 和 WSDoG 的服务端启动及正常停止通过；完整自动生存通关仍未验收。

### English

- Attribution correction: identify UI, boss-bar artwork and runtime visual effects as original WSDoG work; credit the summon icon to Calamity Mod / Calamity Team.
- Organize the standalone NeoForge endgame boss project, retaining its 24 body segments, two phases, rifts, lasers, animated HUD and trophy.
- Set the version to `0.3.0beta` and the author to `ZX_Wu_Sheng`; provide bilingual in-game descriptions, references and attribution.
- Include the earlier armor-wear cap, WSET starlight-bolt segment-hit fix and provisional defaults of 12 body contact damage / 3 burn damage.
- Add the project repository, Chinese and English READMEs, provenance, build instructions and explicit validation limits, with GPG-signed commits.
- Verify startup and graceful shutdown with only Minecraft, NeoForge and WSDoG. A complete automated survival victory has not been validated.

历史过程见 `docs/validation/` 各版本验证记录。旧文档中的数值不覆盖本版本默认值。
Versioned reports in `docs/validation/` retain development history; their older values do not override the current defaults.
