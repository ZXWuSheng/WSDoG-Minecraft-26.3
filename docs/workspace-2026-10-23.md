# 工作区整理 / Workspace organization — 2026-10-23

当前版本为 **0.3.1-beta**。根目录保留构建、许可、源码入口与主说明；开发文档按用途归入 `docs/`，当前可编辑素材保留在 `art/`。

| 内容 / Contents | 位置 / Location |
| --- | --- |
| 当前本地交付 / Current local delivery | `交付/0.3.1-beta/` |
| 历史交付 / Earlier deliveries | `交付/历史版本/` |
| 当前 UI、模型与奖杯源工程 / Active source art | [art index](../art/README.md) |
| 本轮日志和逐帧检查 / Logs and frame audit | `.tools/archive/2026-10-23-workspace/validation/` |
| NeoForge .93～.95 变更证据 / Upstream change evidence | `.tools/archive/2026-10-23-workspace/neoforge-review/` |
| 撤回 UI 草稿及 BB 实验 / UI drafts and BB experiments | `.tools/archive/2026-10-23-workspace/ui-drafts/`、`bb-experiments/` |
| 迁移映射与文件哈希 / Move manifest and hashes | `.tools/cleanup-2026-10-23/` |
| README 实机预览 / Screenshots for the README | `docs/images/` |

本轮执行 **48 项归档迁移，核对 67 个文件的 SHA-256，无删除**。三个旧交付目录统一移入历史版本；当前 `build/libs/` 仅保留 0.3.1-beta 主包。保留本地 JDK、Gradle 缓存、普通／QA 世界、音频包、独立服务端和开发脚本，未修改它们的运行配置。

历史文档中保留的旧路径可通过 `moves.csv` 查询；`moved-file-hashes.csv` 记录移动前后的一致性。2026-10-22 的整理记录和映射也继续保留，见 [上一轮整理](workspace-2026-10-22.md)。归档素材不能覆盖回当前运行资源。

本次整理只改变文件组织和说明，没有重新运行游戏或测试，没有改变 JAR。当前交付 SHA-256 保持 `10FF486880A6C810561AC69990F6E97B3100E6E86C24403B7687D51C82789566`。双语 README 补充当前界面和电弧动图、四档难度、NeoForge 最低版本与验证边界，并区分源码版本和已发布 Release。

Git 仅提交源码、构建入口、当前素材、必要来源与文档；本机工具、签名包装脚本、私钥、缓存、世界、日志与交付 JAR 不提交。使用仓库已有的 GPG 签名配置提交，并推送 `origin/main`；不创建或改写旧版本标签，也不将普通推送冒充 GitHub Release 发布。

English: Archived 48 entries and verified SHA-256 for 67 files without deletion. Earlier deliveries, intermediate logs, upstream review evidence and UI drafts are grouped into historical/local archives. JDKs, caches, worlds, audio packs, server installations and development scripts remain available. The current JAR is unchanged. Both READMEs include the current UI, animation preview, dependency range and explicit validation limits. Only source, active assets, attribution and documentation belong in Git; signing material, environments and local deliveries remain excluded. Source changes use the existing GPG identity and target `origin/main`, without creating a GitHub Release or rewriting tags.
