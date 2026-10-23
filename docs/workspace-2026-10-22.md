# 工作区整理 / Workspace organization — 2026-10-22

根目录保留构建入口、源码、主 README、作者与许可信息。文档按用途放入 `docs/`，当前采用素材保留在 `art/`。

The root keeps build entry points, source, main README, authorship and licenses. Documents are grouped under `docs/`; adopted assets remain under `art/`.

| 内容 / Contents | 位置 / Location |
| --- | --- |
| 项目规则 / Project instructions | `AGENTS.md` |
| 开发文档 / Development documentation | [docs index](README.md) |
| 当前美术源文件 / Active editable assets | [art index](../art/README.md) |
| 当前本地交付 / Current local delivery | `交付/0.3.0beta/` |
| 历史交付 / Historical deliveries | `交付/历史版本/` |
| 撤回模型、旧 HUD 与未用草稿 / Withdrawn and unused art | `art/archive/` |
| 旧日志、QA 截图、提取源码、旧构建 / Archived local evidence | `.tools/archive/2026-10-22-workspace/` |
| 迁移清单与校验 / Move manifest and hashes | `.tools/cleanup-2026-10-22/` |

本次执行 192 项迁移，共核对 287 个移动文件的 SHA-256；目录移动也记录在清单中。清理的是已保留源码 ZIP 的构建验证副本，以及已经解压安装的 JDK ZIP，释放 **246.54 MiB**。可用 JDK 25、普通游戏存档、QA 存档、资源包与本地服务端均留在原位置。

The cleanup performed 192 moves and verified SHA-256 for 287 moved files. It removed a generated source-build copy whose source ZIP was retained, plus the already-extracted JDK ZIP, freeing **246.54 MiB**. The usable JDK 25, manual/QA worlds, resource packs and local server remain at their original paths.

`moves.csv` 可按旧路径查询归档位置；`moved-file-hashes.csv` 记录迁移时的文件校验值，`removed-generated-copies.csv` 记录两个生成副本的移除原因和大小。文档路径随后更新，因此被编辑文档的最终校验值会与迁移时不同。

`moves.csv` maps old paths to their new locations. `moved-file-hashes.csv` records hashes at move time; `removed-generated-copies.csv` records the two removed duplicates, reasons and sizes. Document links were subsequently updated, so edited documents naturally differ from their move-time hashes.

本次整理不改变游戏逻辑、版本号或正式运行素材。归档不能被当作最新资源覆盖回去。历史验证中的文件名及命令保留其上下文，涉及完整本地路径时优先查询迁移清单。

Organization does not change gameplay logic, the version or active runtime assets. Archived experiments must not overwrite active resources. Historical filenames and commands retain their original context; use the mapping manifest when locating local evidence.

检查结果：当前文档的本地 Markdown 链接全部有效；`src/main`、测试源码、Gradle 构建文件与版本配置无改动；已交付 JAR 的 SHA-256 仍为 `6ED29F099D2DB920C8F55D5F364923929D7D4E4D47D0E00DA1B6D80D1B222353`。使用本地 JDK 执行 `scripts/gradle.ps1 prepareIdeRuns --console=plain`，结果 BUILD SUCCESSFUL；只编译和准备启动参数，没有启动游戏或生存测试。日志：`.tools/workspace-cleanup-2026-10-22.log`。

Checks: all local Markdown links in the current docs resolve; runtime/test source, Gradle build files and version settings are unchanged. The delivered JAR retains the SHA-256 above. `scripts/gradle.ps1 prepareIdeRuns --console=plain` completed successfully with the local JDK, compiling/preparing launch files without starting a game or survival test. The organization changes remain in the local working tree.
