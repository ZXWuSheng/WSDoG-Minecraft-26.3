# Without a Sound: Devourer of Gods (WSDoG)

[中文](../README.md) | **English**

A standalone endgame Easter egg boss mod by **ZX_Wu_Sheng**, inspired by the Devourer of Gods from Terraria's Calamity Mod. It adds a colossal armored worm, a two-phase encounter, spatial rifts, laser formations and an animated boss bar to Minecraft.

**Version: 1.0.1 · Minecraft Java 26.3 · NeoForge 26.3.0.92+ · Java 25**

[View published releases](https://github.com/ZXWuSheng/WSDoG-Minecraft-26.3/releases) · [Changelog](../CHANGELOG.md) · [Validation](validation/验证记录-1.0.1.md) · [Attribution](../THIRD_PARTY_NOTICES.md)

The Devourer turns to ram players during pursuit and can bank aside when hit. Its cyan eyes and dorsal crystals are visible in the dark, and its jaws open to reveal glowing pink inner teeth. All its damage shares a one-second cooldown per player. Both music tracks and combat sounds are included in the JAR.

## Installation and standalone use

| Component | Requirement |
| --- | --- |
| Minecraft Java | **26.3** |
| NeoForge | **26.3.0.92 or later**; compiled against .92, Minecraft remains restricted to 26.3 |
| Java | **25** |
| Mod file | `WSDoG-1.0.1.jar` |
| Installation | Place in `mods/` on both the client and server |
| Other required mods | **None** |

The runtime requirement allows NeoForge `.92+`, while compilation and existing play tests remain based on `.92`. Versions `.93`–`.95` received a static review of official changes, not compatibility testing. An open dependency range does not establish compatibility with every later release; see the [version review](validation/验证记录-0.3.1-beta.md).

After the push build completes, download the 1.0.1 JAR from the GitHub Actions artifact. Releases contains published versions. Close the game or stop the server, remove the old WSDoG JAR, and install the new one. Do not load two versions together. The registry namespace is lowercase `wsdog`; the display brand is WSDoG.

**WSDoG works as a standalone addition to NeoForge.** WSEE, WSET, TimeAdventure (TEA), GeckoLib and Iris are not mandatory dependencies. Compatibility such as WSET starlight-bolt handling applies when those mods are present. Normal targets vanilla iron gear and 20 player HP; Hard and Inferno target upgraded characters with **100 or more HP**. Tier balance still needs player feedback with actual equipment.

## Obtaining and using the summon

1. Defeat the Ender Dragon. Each player-credited defeat, including a respawned dragon, has a default **25% chance** to award one **Devourer of Gods Summon**.
2. The item goes directly into the killer's inventory, or drops at their feet if full. Each dragon defeat performs one roll, not one roll per participant.
3. The item is reusable. There is no crafting recipe or Sentinel/other-boss prerequisite. Its registry ID is `wsdog:cosmic_worm`.
4. Right-click in a spacious outdoor area **in the End**. Peaceful difficulty, invalid space, a nearby world border, or an existing ritual/boss in that dimension prevents summoning and displays the reason.
5. Choose Normal, Standard, Hard or Inferno and confirm. During **WSDoG’s 410-tick ritual (about 20.5 seconds at 20 TPS)**, the summon item arcs into the sky. Cracks branch from its point of impact, the edges peel apart and the Devourer emerges segment by segment. The rift closes behind the tail.

The administrator summon command follows the same End-only rule. Concurrent use cannot create multiple rituals or Devourers in one dimension.

## Encounter and rewards

- **Segmented worm:** a head, 24 body segments and a tail follow a shared path and health pool. Head and tail receive full damage; body segments receive 75% / 65% / 60% / 40% across the four tiers. Only the struck segment flashes red.
- **Two phases:** circling and aggression alternate, with phase two at 65% health and intensified rift ambushes below 25%. Attacks include fireballs, CAGE / CHAOS / FAN / GRID laser formations, triple volleys and a phase-two large beam.
- During **ordinary pursuit**, the Devourer turns with the player and lowers its head to ram grounded targets. Its body follows the head's path and can also hit. A successful player hit can make it bank aside for 10 ticks in phase one or 14 in phase two, at most once every 60 ticks. Its head, body and tail remain vulnerable during the maneuver.
- All three **special dashes** wind up for **35 ticks / 1.75 seconds**. Watch the jaw and the rifts for the direction of attack. The projected route markings have been removed.
- Two pairs of cyan eyes and the pink markings inside the mouth glow in their original colors. The pink highlights on the inner teeth move with each jaw. The dorsal crystals, armor seams and fin tips also glow. The surrounding plates keep their original shading and hit flash.
- During the phase transition, the Devourer slips into a cyan and fuchsia vortex segment by segment. The tips of the exit fracture advance in three beats, sprouting branches at the bends. When the boss breaks through, light runs along the open seams and sparks scatter from the forks.
- In first person, fine violet glass cracks appear between cyan and pink branches at the screen edges. The three transition cracks give progressively stronger pulses and camera shakes. The breakthrough produces the strongest jolt, then the fissures fade from their tips outward. A passing dash gives a short tremor. A close phase-two bite hits harder, while distant dashes and laser volleys give lighter feedback. The shake affects the rendered camera and the player controls their aim. The vanilla FOV Effects and Damage Tilt sliders scale the zoom and shake respectively. Low-flash mode keeps the camera steady and dims the edge cracks.
- During windup the jaws open and wisps meet between the teeth. At launch, two luminous hooks follow the mandibles and curved streaks trail the head. The jaws snap shut at the locked aim point and throw a narrow spray of sparks forward. In phase two the outer blades and wakes turn fuchsia around a cyan inner edge.
- A regular laser charges along a broken cyan line. Short spindles race down the thin beam when it fires. A heavy laser marks its width with two dashed magenta lines and crossbars. Three arcs gather at its muzzle, then coils and forked discharges travel between the two bright rails. Dense grids keep their escape lanes visible.
- Ordinary contact throws cyan sparks. Individual fireballs trail coils of flame. The rift volley uses compact cyan and violet cores that develop short tails as they separate. Each fireball scatters violet and gold sparks on impact and leaves embers on each burn tick that deals damage.
- Dashes, body and tail contact, lasers and fireballs can hit other creatures in their path. Fireballs apply burn on a successful hit. Each victim has an independent 20-tick damage cooldown. The Devourer continues to pursue players.
- Cyan-purple dialogue, sequential death disintegration and an animated HUD accompany the fight. The bar shows delayed damage trails, frame highlights, phase colors and low-health cracks.
- **Atmosphere:** client-side sky and fog effects do not change world time, daylight rules or celestial positions. Low-flash and atmosphere-strength controls are available.
- **Targeting** covers the whole End. The boss keeps a nearby target when players cross paths and promptly reacquires a player when its target becomes invalid or someone returns to an empty encounter. If its target moves beyond 512 blocks, it checks for a nearer combatant before relocating through a rift at a safe distance. Combatants who leave the dimension have a default 60-second return window.
- **Reward:** exactly **one Devourer trophy**, which can be placed, recovered by breaking, or worn on the head, plus participant advancements. No weapons or ingots drop.

![The open jaws under BSL, with cyan eyes and glowing pink mouth markings](images/inlays-0.3.2-beta/face-bsl-glow-open.png)

[View the glowing body details up close](images/inlays-0.3.2-beta/complementary-glow.png)

[Watch the arrival](images/cinematics-0.3.2-beta/arrival.mp4) · [Phase transition](images/cinematics-0.3.2-beta/transition.mp4) · [First-person comparison of the transition and dash](images/cinematics-0.3.2-beta/transition-comparison.mp4) · [Ordinary dash and jaw snap from the side](images/cinematics-0.3.2-beta/dash.mp4) · [First-person rift dash](images/cinematics-0.3.2-beta/phase-two-player.mp4) · [Both laser types from one viewpoint](images/cinematics-0.3.2-beta/laser.mp4) · [Fireball impact and burn](images/cinematics-0.3.2-beta/fireball.mp4)

## Summoning difficulty and values

Using the summon item opens an original cyan/purple armored selector, with **Normal** selected initially. Inspect any card, then confirm to start the 410-tick ritual; canceling creates nothing. The artwork is authored through MCP in a separate Blockbench project. Portraits reuse the approved original HUD head, with jaws facing upward, armor and independent mirrored cyan/purple lightning. Jagged paths shift and fork while highlights travel along both sides; low-flash mode keeps the arcs static. Gradient text, flowing armor highlights, breathing halos and selection fades respect the low-flash setting. Portraits, labels, statistics and buttons have separate layout space, with header/footer clearance from the armour. Smaller views hide the subtitle and tier description and scale long text to fit. Selection applies to this encounter and does not change world difficulty.

These are the **four defaults in 1.0.1**. One heart is two HP. Damage columns show phase-one raw values before mitigation.

![0.3.1-beta difficulty selector in game](images/difficulty-0.3.1-beta.png)

[View the lightning animation captured in game](images/difficulty-lightning-0.3.1-beta.gif). UI, boss-bar artwork and runtime visual effects are original project work. These images were captured on 2026-10-23; use the table and in-game menu for current values.

| Difficulty | Solo HP | Head / charge | Body / tail | Fireball | Laser | Burn per hit | Body damage received |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Normal | 300 | 6 | 2 | 3 | 4 | 0.25 | 75% |
| Standard | 800 | 10 | 3 | 5 | 7 | 0.5 | 65% |
| Hard | 3000 | 50 | 6 | 20 | 30 | 1.5 | 60% |
| Inferno | 12000 | 125 | 15 | 50 | 75 | 4 | 40% |

Normal targets vanilla iron armor, an iron sword or bow, and 20 player HP. Standard is a longer challenge for vanilla equipment. Hard halves configured endgame health, direct damage and burn, and increases body damage received. Inferno targets characters with upgraded endgame equipment.

In phase two, Normal, Standard and Hard multiply direct damage by **1.35** and pursuit and dash speed by **1.25**. Inferno uses **1.5** and **1.3**, respectively. Large lasers deal 1.75 times ordinary laser damage. Phase-two large lasers deal **9.45 / 16.5375 / 70.875 / 196.875** raw damage across the four tiers.

Each player has a **20-tick (one-second) cooldown** shared by all Devourer damage. A hit from its head, body, tail, fireballs, lasers or burn starts the cooldown for that player. Other sources use their own damage rules.

Burn lasts 100 ticks. A fireball that deals damage refreshes the effect at its new strength. Each successful phase-two burn pulse deals **0.175 / 0.35 / 1.05 / 4 HP** across the four default tiers. One five-second effect can deal at most five pulses, for **0.875 / 1.75 / 5.25 / 20 HP** before mitigation. The initial fireball and other Devourer hits can reduce the number of pulses that get through.

Phase-two attack intervals use a **0.8** multiplier. Inferno's base intervals are 85% of Hard's base intervals with the challenge boost disabled. Every tier uses a **35-tick (1.75-second) dash wind-up**.

At arrival, health scales with eligible players within 96 blocks: **1 / 1.6 / 2.2 / 2.8** for 1 / 2 / 3 / 4 players, capped at four. Normal has 300 / 480 / 660 / 840 HP. Joining or leaving later does not recalculate health. Head and tail always take full damage; native health matches the HUD, damage cooldowns remain shared, and each armor piece loses at most 2 base durability per boss hit.

Normal and Standard have fixed health, base damage, body mitigation and base tempo. The existing server `boss.health`, four damage settings, `burnDamage` and `bodyDamageTaken` remain the endgame configuration baseline; config files are not rewritten. Hard uses health, direct damage and burn x0.5, and body damage received x1.5 (capped at 100%); `challenge` still adds direct damage x1.25 and intervals x0.85. Inferno continues to use base health x2, direct damage x1.25, burn x4/3 and attack intervals x0.85; challenge bonuses are not applied twice. The selector receives server-side stat snapshots, retained for the entire chosen encounter. Existing custom configs affect Hard/Inferno previews without raising Normal to endgame values.

The server rechecks the held item, player, dimension, space and existing encounters. Closing the menu, moving the item, changing dimensions or waiting over 120 seconds invalidates confirmation. Concurrent confirmations in the same tick can create only one ritual. Encounters and rituals still do not persist through world restarts.

## Configuration and commands

Open **Mods → WSDoG → Config**. Client Settings covers boss music, volume, the custom boss bar, low flash and battle atmosphere. In a single-player world, open Mods from the pause menu to edit boss stats and summoning rules under Gameplay Settings. Select **Done** at the bottom of the settings page to save. Headings, settings and mod details are available in English and Simplified Chinese.

The localized synced-options heading applies to the WSDoG settings screen. The mod details explain how to obtain the summon, select a difficulty, earn the trophy and change settings. The author **ZX_Wu_Sheng** is credited separately from asset contributors.

Local settings are stored in `config/wsdog-client.toml`. The world host controls gameplay settings. On a dedicated server, stop the server before editing `config/wsdog-synced.toml`, then restart it to sync the settings to players.

| Setting | Default | Purpose |
| --- | --- | --- |
| `dragonSummonDropChance` | `0.25` | Summon drop chance per credited dragon defeat, 0–1 |
| `boss.health` | `6000.0` | Endgame health baseline; Hard x0.5, Inferno x2 |
| `boss.burnDamage` | `3.0` | Endgame damage per successful burn pulse. Hard x0.5, then x0.7 in phase two. Inferno x4/3 in both phases. |
| `boss.bodyDamageTaken` | `0.4` | Body baseline; Hard x1.5 (capped at 1), Inferno unchanged |
| `boss.armorWearLimit` | `2.0` | Armor wear cap per piece per boss hit; does not reduce health damage |
| `boss.laserDensity` | `0.25` | Actual beam density shared by rendering and collision |
| `boss.challenge` | `false` | Optional Hard boost; Inferno includes it once, never twice |
| `boss.abandonTicks` | `200` | Ordinary retreat delay without valid targets |
| `boss.dimensionReturnTicks` | `1200` | Return window for combatants leaving the dimension |
| `customBossBar` | `true` | Custom HUD toggle |
| `bossMusic` / `bossMusicVolume` | `true` / `0.8` | Boss music toggle and volume multiplier |
| `lowFlash` | `false` | Disable camera shake, flashes and decorative pulses while retaining warnings |
| `atmosphereStrength` | `1.0` | Atmosphere intensity, 0–1 |

Administrator commands: `/devourer summon`, `/devourer clear`, `/devourer status`, `/devourer hitboxes`. Use client F3+B to display actual hitboxes.

Summon command: `/devourer summon [normal|standard|hard|inferno]`; omission selects Normal. End-only checks and the ritual still apply.

## Center-screen combat dialogue

Chinese dialogue uses the corresponding [CalamityCN translation-team strings](https://github.com/Koibumi/CalamityCN/blob/d726ad2b6b98a4c347c7e9ef7ebb232c8794f5c8/Localization/CalamityMod/zh-Hans/Mods.CalamityMod.Status.Boss.hjson). Only display line breaks are adapted; the cyan/purple gradient rendering remains this project's implementation.

| Trigger | Chinese localization |
| --- | --- |
| Combat begins | 你不是神……但你的灵魂仍是我的盛宴！ |
| Phase two | 还没完呢，小子！ |
| Late-fight escalation | 神！不惧死亡！ |

The introductory “The Conceited / Devourer of Gods” title card is separate from these three translated taunts. The English combat dialogue is unchanged.

## Music and sound

Boss tracks use **Hostile Creatures** and **Master** volume, independently of the vanilla Music slider. A true single-player pause pauses and resumes the tracks; phases crossfade over approximately 3.5 seconds. Opening a menu does not pause an actively running multiplayer encounter.

Installing the mod JAR enables DM DOKURO’s *Scourge of the Universe* in phase one and *Universal Collapse* in phase two. The JAR also includes Calamity Team’s sounds for the boss’s arrival, charges, rifts, fireballs, lasers, hits and death.

## Building and project layout

Install JDK 25 and configure Gradle to use it. From the project root:

```powershell
.\gradlew.bat test build --console=plain
.\gradlew.bat runClient --console=plain
```

On Linux/macOS, use `./gradlew test build` and `./gradlew runClient`. The output is `build/libs/WSDoG-1.0.1.jar`. Gradle uses originals in `art/audio/calamity-original/` when available and fetches missing audio from pinned upstream commits at build time. The game reads the recordings directly from the JAR. The Gradle Wrapper is included; JDKs, caches, worlds and third-party test mods are not.

On the existing development machine, `scripts/gradle.ps1` prefers a JDK under `.tools/jdk25/` without changing global Java settings. `.run/` contains IDEA entries; configure your own Gradle JDK 25 after cloning and adjust machine-specific debugger paths. See the [IDE notes, in Chinese](development/IDE启动说明.md).

| Directory | Contents |
| --- | --- |
| `src/main/java` | Boss, items, server logic, client presentation and optional integration |
| `src/main/resources` / `src/main/templates` | Runtime assets, translations and metadata |
| `src/test` / `src/gameTest` | Unit tests and isolated QA fixtures, excluded from the release JAR |
| `art/` | Adopted editable models, HUD projects and licensed source assets |
| `docs/` | [Documentation index](README.md), English README, design, planning, IDE and validation notes |
| `scripts/` | Local build, asset and development-server helpers |
| `config-presets/` | Historical 0.2.8 presets; see the differences above |

The current local delivery is in `交付/1.0.1/`; previous versions are grouped under `交付/历史版本/`. Withdrawn models and older HUD projects remain under `art/archive/`, with intermediate logs and UI drafts under `.tools/archive/`. See the [workspace notes](workspace-2026-10-23.md) for the layout and move record. Local deliveries, development environments, worlds and experimental archives are excluded from Git and runtime JARs; current source projects and required attribution remain in the repository.

Manual clients and automated QA use separate directories. Assistant-run clients remain muted. `runQaClient` automates and exits its QA world; it is not the normal play entry point. `scripts/start-test-server.ps1` requires a separately installed local `.tools/production-server/` and does not bootstrap a fresh clone.

All tiers use **3.5 blocks** of targeting padding on each side of the rotated head, body and tail envelopes, increasing to **5 blocks** during dashes. Melee and projectiles use those boxes. The boss deals contact damage within separate widths of 7.2 blocks for the head and 6.1 blocks for the body.

## Validation and limitations

- A muted client verified the 1.0.1 mod details and settings pages in English and Simplified Chinese and read back previously saved client and single-player gameplay settings after restarting. Four unit tests and two server GameTests passed. [Build and menu verification](validation/验证记录-1.0.1.md)
- In 0.3.2-beta, server checks covered ordinary contact attacks, evasive turns in both phases, targeting, the shared 20-tick cooldown, burn across all tiers, seven special dashes and real arrows. A muted client checked the wind-up, emissive body segments, six new targeting edges and the difficulty selector, and decoded all 18 recordings from the JAR. [0.3.2-beta validation](validation/冲刺受击与二阶段-2026-11-23.md)
- See the [2026-10-29 revision checks](validation/数值与受击范围-2026-10-29.md) for server-side summoning, actual iron-armor damage, unchanged Inferno and arrow boundaries. This revision has no complete survival run or renewed client experience test.
- The 2026-10-23 0.3.1-beta build and silent client menu/ritual checks passed, including both languages and GUI scaling. Ten frames verify bilateral lightning motion; low-flash portraits remain static.
- Earlier 0.3.0beta build, four unit tests, packaged metadata and both menu descriptions passed checks.
- On 2026-10-22, a dedicated server with only **Minecraft + NeoForge + WSDoG** reached `Done` and saved/stopped normally, verifying that WSEE/WSET/TEA are not required.
- Earlier targeted checks covered WSET starlight-bolt head/body/tail hits and armor wear. They do not guarantee every third-party item or future version.
- A complete automated survival victory and a full encounter with 2–4 real clients remain unverified. Automated survival was stopped at the author's request.
- The Windows test environment reports performance-counter/native-Netty diagnostics. An absent WSET target also produces an optional-Mixin class warning, without preventing standalone startup. See [repository validation](validation/repository-validation-0.3.0beta.md).
- Historical Iris/shader checks cover specific combinations, not arbitrary versions or packs.

## Author, references and assets

Project author: **ZX_Wu_Sheng**. WSDoG is an independent fan project, not an official Calamity release. The original creators below are credited for their work, not as co-authors of this mod.

| Source | Creator and use |
| --- | --- |
| [Terraria Calamity Mod](https://github.com/CalamityTeam/CalamityModPublic) | **Calamity Team**: character, setting and bundled combat sound effects |
| [MC Calamity](https://modrinth.com/datapack/mc-calamity) | **[Scourge Nerds](https://modrinth.com/organization/calamity-mc)**: head/body/tail models and shared texture from 0.2.5, under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); adapted for scale, animation and segment organization, with the trophy derived from its head |
| [Devourer of Gods / DoG](https://www.curseforge.com/minecraft/mc-mods/dog) | **Yuruni**: attack behavior, summon choreography and effects timing, reference 1.2.0 / 1.21.1 NeoForge hotfix1; its code and artwork are not included |
| [CalamityCN](https://github.com/Koibumi/CalamityCN/blob/d726ad2b6b98a4c347c7e9ef7ebb232c8794f5c8/Localization/CalamityMod/zh-Hans/Mods.CalamityMod.Status.Boss.hjson) | **Calamity Wiki Chinese translation team / Kcovin (Koibumi)**: Chinese combat taunts, with display line breaks adapted |
| [Calamity Music](https://github.com/CalamityTeam/CalamityModMusicPublic) | **DM DOKURO**: Scourge of the Universe and Universal Collapse, the phase-one and phase-two tracks |

**Original project work: the UI artwork, boss-bar artwork and runtime visual effects were created by ZX_Wu_Sheng / the WSDoG project.** The encounter and presentation references above do not mean that their UI or effects assets were reused.

**Original Calamity asset: the summon icon is an existing icon from Terraria's Calamity Mod, credited to Calamity Team.** The project author supplied that original image for use here. Boss models and their shared texture are credited separately in the table above. The approved model retains the original 99 cubes; withdrawn layered-model experiments are not shipped.

Original project material is [All Rights Reserved](../LICENSE). Third-party assets retain their own licenses. See [complete attribution, hashes and modification history](../THIRD_PARTY_NOTICES.md), and the [NeoForge template license](../TEMPLATE_LICENSE.txt).
