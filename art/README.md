# 美术源文件 / Editable assets

| 当前使用 / Active | 路径 / Path |
| --- | --- |
| 已确认的原版 Boss 模型 / Approved original boss model | [devourer-original-restored.bbmodel](devourer-original-restored.bbmodel) |
| 原模型预览 / Original model preview | [devourer-original.png](previews/devourer-original.png) |
| 动态血条源工程 / Current boss-bar source | [devourer-bossbar-v5.bbmodel](hud/devourer-bossbar-v5.bbmodel) |
| 难度选择界面 / Difficulty selector | [wsdog-difficulty.bbmodel](difficulty/wsdog-difficulty.bbmodel) |
| 当前 MCP Blockbench 修订源 / Current MCP Blockbench artwork script | [revise-selection.js](difficulty/revise-selection.js) |
| 界面源工程使用说明 / Difficulty source instructions | [difficulty README](difficulty/README.md) |
| 血条绘制工具 / HUD drawing helper | [draw-devourer-v5.js](hud/draw-devourer-v5.js) |
| 奖杯模型 / Trophy model | [devourer-trophy-user-position.bbmodel](devourer-trophy-user-position.bbmodel) |
| 用户确认的奖杯变换 / Approved trophy transforms | [devourer-trophy-user-position.json](devourer-trophy-user-position.json) |
| 灾厄召唤图标原图 / Original Calamity summon icon | [cosmic-worm-user-reference.png](cosmic-worm-user-reference.png) |
| 原始模型部件 / Original runtime part baseline | `model-depth/baseline/` |
| MC Calamity 许可来源备份 / Licensed MC Calamity originals | `vendor/mc-calamity/` |

`archive/summon/` 保存未采用的原创召唤物草稿。`archive/withdrawn-models/` 保存已撤回的立体细化模型与过程截图；`archive/hud/` 保存旧血条和绘制工具。后两类为本地归档，不进入 Git 和发行资源。不要将它们覆盖到当前运行贴图或模型。

`archive/summon/` contains unused original summon drafts. `archive/withdrawn-models/` retains withdrawn depth experiments and previews; `archive/hud/` retains older HUD projects and drawing tools. The latter two are local archives, excluded from Git and release assets. Use the active files listed above for current work.

`audio/calamity-original/` 保存两首阶段曲与 16 个音效的本地原件。Gradle 构建时将这些录音打进 JAR。QA 截图已归入 `.tools/archive/2026-10-22-workspace/art-qa/`。完整署名见 [THIRD_PARTY_NOTICES](../THIRD_PARTY_NOTICES.md)。

`audio/calamity-original/` holds local copies of the two tracks and 16 effects packaged by Gradle. QA captures were moved to the local workspace archive. See [attribution](../THIRD_PARTY_NOTICES.md).
