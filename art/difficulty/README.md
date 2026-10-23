# 难度选择界面 / Difficulty selector

作者 / Author: **ZX_Wu_Sheng / WSDoG**。本目录 UI 为项目原创，不属于灾厄或 DoG 参考 Mod 的素材。

- `wsdog-difficulty.bbmodel`：通过本机 MCP Blockbench 绘制的可编辑工程，包含九张实际 GUI 贴图和一张排版预览。
- `draw-selection.js`：原始绘制过程，仅用于对应 UUID 的空项目；禁止移除项目校验后对其他项目执行。
- `revise-selection.js`：当前头像修订，通过 MCP 在本项目内复用已经确认的原创血条头部，保留居中光晕。电弧仅在 BB 预览中绘制示意，不烘焙进实际头像贴图。旧面具及静态偏右裂隙已弃用；脚本中的 `__SOURCE_DATA__` 由调用端替换为 `devourer_frame.png` 的 data URL，执行前过滤整行注释。
- `preview-in-blockbench.js`：排版预览辅助脚本；文字仅供预览，实际游戏使用中英文语言文件。
- `preview.png`：素材排版示意，实际游戏以 `DifficultyScreen` 的自适应布局为准。
- 运行贴图：`src/main/resources/assets/wsdog/textures/gui/difficulty/`。独立电弧由 `DifficultyLightning` 以 GUI 网格绘制，左右对称，锯齿路径、分叉和游走高光实时变化；低闪光固定显示。外框流光与选择淡化继续由客户端渲染，不增加前置。

Project UUID: `b539d3fa-8604-bfda-0172-8d0dcebcd4d5`.

当前四个难度头像按用户要求竖向摆放，张口朝上；原血条头部方向保持不变。All four difficulty portraits are upright with jaws facing upward; the original boss HUD orientation is unchanged.

The original UI artwork was drawn through the local Blockbench MCP connection. Nine exported textures are used by the game; a separate preview plane helps inspect the composition. Text is localized at runtime, with responsive layout and low-flash-aware animation in `DifficultyScreen`. Drawing scripts deliberately refuse to edit another project.

The portraits reuse the approved original WSDoG HUD head with upright jaws and centred halos. Bilateral lightning is a separate runtime mesh, with shifting jagged paths, forks and travelling highlights; it remains static in low-flash mode. The BB preview illustrates the arcs without baking them into the portrait textures. Earlier masks and off-centre rifts are no longer shipped. Layout reserves space for portraits, labels, statistics and actions, including clearance from header/footer armour. Narrow text scales to fit without truncating combat values.
