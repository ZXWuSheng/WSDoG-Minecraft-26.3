# Third-party assets

WSDoG project author: **ZX_Wu_Sheng**. The names below credit the original creators of references and third-party assets; they are not listed as authors of this independent mod. The mod menu exposes these credits and source links in Chinese and English as of 0.3.0beta.

The Devourer head, body and tail models and their shared texture are from **MC Calamity**, by **Scourge Nerds**.

- Project: https://modrinth.com/datapack/mc-calamity
- Authors: https://modrinth.com/organization/calamity-mc
- License: Creative Commons Attribution 4.0 International (CC BY 4.0)
- License terms: https://creativecommons.org/licenses/by/4.0/
- Source release: MC Calamity 0.2.5, version ID UDrdjY4i
- Download: https://cdn.modrinth.com/data/y7VxdN7W/versions/UDrdjY4i/mc-calamity-0.2.5.jar
- Archive SHA-512: a756a2d1a50ca74e189196bc3c914ac5c55b396de7085c72dd0d60542e8a264fbbf47e050c456816894d29602988af7866bd484dab6c20e674b851f9867bf3bc
- Original entries: assets/mc_calamity/models/item/entity/devourer_of_gods_{head,body,tail}.json and assets/mc_calamity/textures/item/entity/devourer_of_gods.png.
- Unmodified copies: art/vendor/mc-calamity/.
- WSDoG isolated existing pixels of the MC Calamity texture for emissive masks on the two pairs of eyes, mouth markings, inner teeth, dorsal crystals, armor seams and fin tips. The masks copy the original RGBA values and UVs, and are licensed under CC BY 4.0. The head and each animated jaw use their original models and pivots.
- Adaptations: resource namespace changed, editor-only groups and item display transforms omitted from runtime boss models; jaw groups separated for animation; all three parts rendered at the same uniform scale of 6.3 in 0.2.2 (previously 4.2). The game defaults to 24 body parts. Version 0.2.7 restores the original 99 cubes across the five unique parts at the user's request; the 45 layered armour and bevel cubes introduced in 0.2.6 are no longer shipped. Original texture, proportions, spikes, teeth and jaw pivots are preserved. Editable source: art/devourer-original-restored.bbmodel; original part data: art/model-depth/baseline. The withdrawn relief experiment remains archived locally in art/archive/withdrawn-models/devourer-depth-v3.bbmodel.
- No MC Calamity code or sound files are included.

The character is inspired by the Devourer of Gods from Terraria's Calamity Mod, by the Calamity team. This is an independent fan project and is not endorsed by either team. The Calamity summon icon used in the JAR is credited separately below; other original Calamity reference images remain research-only.

Original WSDoG work by ZX_Wu_Sheng / the WSDoG project: UI artwork, the status-effect icon, v4/v5 boss-bar artwork and runtime visual effects. V5 preserves the approved head proportions, repairs the aperture and adds runtime animation. References to encounter behavior or presentation timing do not attribute these original UI/effects assets to the reference mod.

The WSDoG project generated the star-cloud material in `assets/wsdog/textures/effect/rift_interior.png` with the built-in ImageGen tool for the 0.3.2-beta arrival and phase transition. WSDoG code animates the opening, twisting funnel, branching exit cracks and sparks. The phase transition takes visual cues from Calamity Team’s DoGP1EndPortal and DoGTeleportRift. The material and geometry are included in the mod.

Attack behavior reference: Yuruni's DoG 1.2.0 (Minecraft 1.21.1 NeoForge hotfix1), https://www.curseforge.com/minecraft/mc-mods/dog . Its archive is All Rights Reserved. This 26.3 project reimplements observed attack timing and geometric specifications; its source and art assets are not redistributed in this JAR. Research/decompilation stays outside the runtime resources.

Version 0.2.1 also reimplements the reference's 410-tick summon choreography and cyan/purple quote presentation. Short Devourer title/taunt strings refer to the supplied reference and the Terraria Calamity character; As of 2026-10-29, Chinese combat taunts use CalamityCN / 灾厄维基汉化组 (Kcovin / Koibumi), commit d726ad2b6b98a4c347c7e9ef7ebb232c8794f5c8, keys DoGSpawn, DoGPhase2 and DoGPhase3; only line breaks are adapted. Source: https://github.com/Koibumi/CalamityCN/blob/d726ad2b6b98a4c347c7e9ef7ebb232c8794f5c8/Localization/CalamityMod/zh-Hans/Mods.CalamityMod.Status.Boss.hjson . The introductory title card and gradient rendering are separate from these translated taunts. No reference rendering source or texture was copied.

### Recordings bundled in WSDoG

- The 16 combat sound recordings come from Calamity Team / Azafure, LLC. [Calamity Mod source](https://github.com/CalamityTeam/CalamityModPublic/tree/1a8cebd27ec5615316b78f71973446b5528d2b78/Sounds)
- DM DOKURO composed *Scourge of the Universe* (phase one) and *Universal Collapse* (phase two). [Calamity Mod Music source](https://github.com/CalamityTeam/CalamityModMusicPublic/tree/cb64906735ad6ac58d55bd7fed2fc729925619dd/Sounds/Music)
- On 2026-11-19, the WSDoG maintainer confirmed separate permission to distribute both tracks and the effects with the WSDoG JAR on GitHub. The original rights holders retain ownership. The recordings are packaged byte-for-byte under lowercase Minecraft resource names. The upstream terms accompany the JAR in `META-INF/licenses/CalamityMod.md` and `META-INF/licenses/CalamityModMusic.md`.

0.2.2 summon icon: an original icon from Terraria's Calamity Mod, credited to Calamity Team, https://github.com/CalamityTeam/CalamityModPublic . ZX_Wu_Sheng confirmed this provenance on 2026-10-22. The exact transparent PNG supplied on 2026-10-21 is preserved at art/cosmic-worm-user-reference.png (38 x 44) and used in the runtime JAR. It is credited as Calamity artwork, separately from the original WSDoG UI and visual effects; its upstream rights remain with its creators. The independently drawn alternative remains in art/archive/summon/cosmic-worm-original-64.png and art/archive/summon/cosmic-worm-64.bbmodel but is not used in the runtime JAR. Trophy geometry derives from the licensed MC Calamity head above; user-authored display transforms are preserved in art/devourer-trophy-user-position.json.

Iris and Sodium are optional compatibility-test dependencies, not redistributed in this JAR. Integration uses IrisApi v0 assignPipeline. Shader packs were downloaded from their authors' Modrinth releases for local QA only and are not bundled in the delivery.

2026-10-23 difficulty selector: all panel, card, sigil and button textures in assets/wsdog/textures/gui/difficulty are original ZX_Wu_Sheng / WSDoG artwork drawn through MCP Blockbench. Editable project and drawing sources are in art/difficulty/. Runtime gradient text, armor highlights, sigil breathing and selection fades are original WSDoG code; no new external asset pack is required.
