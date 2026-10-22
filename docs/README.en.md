# Without a Sound: Devourer of Gods (WSDoG)

[中文](../README.md) | **English**

A standalone endgame Easter egg boss mod by **ZX_Wu_Sheng**, inspired by the Devourer of Gods from Terraria's Calamity Mod. It adds a colossal armored worm, a two-phase encounter, spatial rifts, laser formations and an animated boss bar to Minecraft.

**Version: 0.3.0beta · Minecraft Java 26.3 · NeoForge 26.3.0.92 · Java 25**

[Downloads](https://github.com/ZXWuSheng/WSDoG-Minecraft-26.3/releases) · [Changelog](../CHANGELOG.md) · [Validation](repository-validation-0.3.0beta.md) · [Attribution](../THIRD_PARTY_NOTICES.md)

## Installation and standalone use

| Component | Requirement |
| --- | --- |
| Minecraft Java | **26.3** |
| NeoForge | **26.3.0.92**, matching the exact metadata dependency |
| Java | **25** |
| Mod file | `WSDoG-0.3.0beta.jar` |
| Installation | Place in `mods/` on both the client and server |
| Other required mods | **None** |

Download the JAR from Releases. Close the game or stop the server, remove the old WSDoG JAR, and install the new one. Do not load two versions together. The registry namespace is lowercase `wsdog`; the display brand is WSDoG.

**WSDoG works as a standalone addition to NeoForge.** WSEE, WSET, TimeAdventure (TEA), GeckoLib and Iris are not mandatory dependencies. Compatibility such as WSET starlight-bolt handling applies when those mods are present. The default balance targets endgame characters with **100 or more HP**; standalone availability does not imply that the encounter is balanced for vanilla 20-HP characters.

## Obtaining and using the summon

1. Defeat the Ender Dragon. Each player-credited defeat, including a respawned dragon, has a default **25% chance** to award one **Devourer of Gods Summon**.
2. The item goes directly into the killer's inventory, or drops at their feet if full. Each dragon defeat performs one roll, not one roll per participant.
3. The item is reusable. There is no crafting recipe or Sentinel/other-boss prerequisite. Its registry ID is `wsdog:cosmic_worm`.
4. Right-click in a spacious outdoor area **in the End**. Peaceful difficulty, invalid space, a nearby world border, or an existing ritual/boss in that dimension prevents summoning and displays the reason.
5. A **410-tick ritual, approximately 20.5 seconds at 20 TPS**, raises the summon item, tears open the sky and forms a rift before the boss arrives.

The administrator summon command follows the same End-only rule. Concurrent use cannot create multiple rituals or Devourers in one dimension.

## Encounter and rewards

- **Segmented worm:** a head, 24 body segments and a tail follow a shared path and health pool. Head and tail receive full damage; body segments receive 40% by default. Only the struck segment flashes red.
- **Two phases:** circling and aggression alternate, with phase two at 65% health and intensified rift ambushes below 25%. Attacks include fireballs, CAGE / CHAOS / FAN / GRID laser formations, triple volleys and a phase-two large beam.
- **Charge warnings:** all three charge types show a locked route **35 ticks / 1.75 seconds** in advance. Thin edges and sparse arrows leave the center transparent and fade near the camera. The charge follows the announced route.
- **Presentation:** cyan-purple dialogue, rifts, a transition vortex, sequential death disintegration and an animated HUD with delayed damage trails, frame highlights, phase colors and low-health cracks.
- **Atmosphere:** client-side sky and fog effects do not change world time, daylight rules or celestial positions. Low-flash and atmosphere-strength controls are available.
- **Targeting:** valid players can be acquired across the same dimension. If nearby targets disappear, a target beyond 512 blocks can be approached through a rift with separation and a contact grace period. The boss does not pursue across dimensions; combatants temporarily leaving have a default 60-second return window.
- **Reward:** exactly **one Devourer trophy**, which can be placed, recovered by breaking, or worn on the head, plus participant advancements. No weapons or ingots drop.

## Current defaults

These values describe the **0.3.0beta source defaults**. One heart equals two HP. Attack values below are raw base damage, before armor, enchantments, resistance and other mitigation.

| Property | Default |
| --- | ---: |
| Solo maximum health | 6000 HP |
| Maximum health for 2 / 3 / 4 players | 9600 / 13200 / 16800 HP |
| Multiplayer scaling cap | 4 players |
| Head / tail damage received | 100% |
| Body damage received | 40% |
| Maximum base armor wear per piece per boss hit | 2, before Unbreaking |

Player scaling is locked during initialization using eligible players within 96 blocks. Joining or leaving mid-fight does not recalculate health. Native maximum health, actual health and the HUD agree; percentage-based weapons read the real health value.

| Attack | Phase one | Phase two |
| --- | ---: | ---: |
| Head contact / charge | 100 | 150 |
| Body and tail contact | 12 | 18 |
| Direct fireball hit | 40 | 60 |
| Normal laser | 60 | 90 |
| Large laser | — | 157.5 |
| God Slayer burn, every 10 ticks | 3 | 3 |

Burn lasts 100 ticks; additional hits refresh its duration without unlimited stacking. Direct damage is affected by phase, world difficulty and challenge settings; burn has no phase/challenge multiplier. Contact and lasers share a per-player hit interval and retain damage cooldowns, preventing overlapping segments from multiplying a single hit by segment count.

The **12 body contact / 3 burn** defaults are provisional changes retained when the previous automated survival run was stopped. **A complete survival victory has not validated this balance.** Historical 0.2.8 reports and `config-presets/` retain body 20 / burn 6. Existing instance configuration is not reset by a JAR update; merge settings deliberately when upgrading.

## Configuration and commands

First launch creates `config/wsdog-synced.toml` for server-controlled gameplay and `config/wsdog-client.toml` for local presentation. Stop the server before manually editing its settings.

| Setting | Default | Purpose |
| --- | --- | --- |
| `dragonSummonDropChance` | `0.25` | Summon drop chance per credited dragon defeat, 0–1 |
| `boss.health` | `6000.0` | Real base solo health |
| `boss.bodyDamageTaken` | `0.4` | Body damage received multiplier |
| `boss.armorWearLimit` | `2.0` | Armor wear cap per piece per boss hit; does not reduce health damage |
| `boss.laserDensity` | `0.25` | Actual beam density shared by rendering and collision |
| `boss.challenge` | `false` | Faster custom challenge with 25% more direct damage; not Infernum |
| `boss.abandonTicks` | `200` | Ordinary retreat delay without valid targets |
| `boss.dimensionReturnTicks` | `1200` | Return window for combatants leaving the dimension |
| `customBossBar` | `true` | Custom HUD toggle |
| `bossMusic` / `bossMusicVolume` | `true` / `0.8` | Boss music toggle and volume multiplier |
| `lowFlash` | `false` | Disable camera shake, flashes and decorative pulses while retaining warnings |
| `atmosphereStrength` | `1.0` | Atmosphere intensity, 0–1 |

Administrator commands: `/devourer summon`, `/devourer clear`, `/devourer status`, `/devourer hitboxes`. Use client F3+B to display actual hitboxes.

## Music and sound

Boss tracks use **Hostile Creatures** and **Master** volume, independently of the vanilla Music slider. A true single-player pause pauses and resumes the tracks; phases crossfade over approximately 3.5 seconds. Opening a menu does not pause an actively running multiplayer encounter.

Original Calamity music and sound files are **not included in this repository or release JAR**. They are provided separately by an optional local resource pack; without it, Minecraft sound fallbacks are used. If you already have the local `WSDoG-Calamity-Audio-26.3.zip`, enable it in the client's `resourcepacks/`. Servers do not need the audio pack. Public redistribution permission has not been established, so it is not supplied as a release asset.

## Building and project layout

Install JDK 25 and configure Gradle to use it. From the project root:

```powershell
.\gradlew.bat test build --console=plain
.\gradlew.bat runClient --console=plain
```

On Linux/macOS, use `./gradlew test build` and `./gradlew runClient`. The output is `build/libs/WSDoG-0.3.0beta.jar`. The Gradle Wrapper is included; JDKs, caches, worlds and third-party test mods are not.

On the existing development machine, `scripts/gradle.ps1` prefers a JDK under `.tools/jdk25/` without changing global Java settings. `.run/` contains IDEA entries; configure your own Gradle JDK 25 after cloning and adjust machine-specific debugger paths. See the [IDE notes, in Chinese](../IDE启动说明.md).

| Directory | Contents |
| --- | --- |
| `src/main/java` | Boss, items, server logic, client presentation and optional integration |
| `src/main/resources` / `src/main/templates` | Runtime assets, translations and metadata |
| `src/test` / `src/gameTest` | Unit tests and isolated QA fixtures, excluded from the release JAR |
| `art/` | Adopted editable models, HUD projects and licensed source assets |
| `docs/` | English README and repository validation notes |
| `scripts/` | Local build, asset and development-server helpers |
| `config-presets/` | Historical 0.2.8 presets; see the differences above |

Manual clients and automated QA use separate directories. Assistant-run clients remain muted. `runQaClient` automates and exits its QA world; it is not the normal play entry point. `scripts/start-test-server.ps1` requires a separately installed local `.tools/production-server/` and does not bootstrap a fresh clone.

## Validation and limitations

- The 0.3.0beta build, four unit tests, packaged metadata and both menu descriptions passed checks.
- On 2026-10-22, a dedicated server with only **Minecraft + NeoForge + WSDoG** reached `Done` and saved/stopped normally, verifying that WSEE/WSET/TEA are not required.
- Earlier targeted checks covered WSET starlight-bolt head/body/tail hits and armor wear. They do not guarantee every third-party item or future version.
- A complete automated survival victory, a full encounter with 2–4 real clients, and screenshots of the new mod-menu description remain unverified. Automated survival was stopped at the author's request; interruption was not recorded as a pass.
- The Windows test environment reports performance-counter/native-Netty diagnostics. An absent WSET target also produces an optional-Mixin class warning, without preventing standalone startup. See [repository validation](repository-validation-0.3.0beta.md).
- Historical Iris/shader checks cover specific combinations, not arbitrary versions or packs.

## Author, references and assets

Project author: **ZX_Wu_Sheng**. WSDoG is an independent fan project, not an official Calamity release. The original creators below are credited for their work, not as co-authors of this mod.

| Source | Creator and use |
| --- | --- |
| [Terraria Calamity Mod](https://github.com/CalamityTeam/CalamityModPublic) | **Calamity Team**: character, setting and original sound-effects reference |
| [MC Calamity](https://modrinth.com/datapack/mc-calamity) | **[Scourge Nerds](https://modrinth.com/organization/calamity-mc)**: head/body/tail models and shared texture from 0.2.5, under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); adapted for scale, animation and segment organization, with the trophy derived from its head |
| [Devourer of Gods / DoG](https://www.curseforge.com/minecraft/mc-mods/dog) | **Yuruni**: attack behavior, summon choreography and effects timing, reference 1.2.0 / 1.21.1 NeoForge hotfix1; its code and artwork are not included |
| [Calamity Music](https://github.com/CalamityTeam/CalamityModMusicPublic) | **DM DOKURO**: Scourge of the Universe / Universal Collapse, for the separate optional local audio pack |

**Original project work: the UI artwork, boss-bar artwork and runtime visual effects were created by ZX_Wu_Sheng / the WSDoG project.** The encounter and presentation references above do not mean that their UI or effects assets were reused.

**Original Calamity asset: the summon icon is an existing icon from Terraria's Calamity Mod, credited to Calamity Team.** The project author supplied that original image for use here. Boss models and their shared texture are credited separately in the table above. The approved model retains the original 99 cubes; withdrawn layered-model experiments are not shipped.

Original project material is [All Rights Reserved](../LICENSE). Third-party assets retain their own licenses. See [complete attribution, hashes and modification history](../THIRD_PARTY_NOTICES.md), and the [NeoForge template license](../TEMPLATE_LICENSE.txt).
