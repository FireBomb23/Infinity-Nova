# Organized Slots, Gauntlet & MCU Tesseract Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove `loki_scepter`, unify 2D GUI item icons (`manopla` from official sculpted GUI+gems with golden aura/sparkles, 6 crisp `16x16` stones, and MCU `16x16` Tesseract), and build an animated translucent MCU/Comics 3D Tesseract with cosmic glow, electric arcs, and `SPACE_WARP` particles.

**Architecture:** Extract a shared `GuiIconGeoItemRenderer<T extends Item & GeoAnimatable>` base class so `GauntletRenderer`, `StoneRenderer`, and the new `TesseractRenderer` all draw fullbright 2D sprites in GUI slots cleanly, while adding animated GUI shimmer/sparkles and 3D world/hand VFX (translucent crystal pass + `AutoGlowingGeoLayer` glowmask + additive halo/arcs + passive `SPACE_WARP`/stone particles).

**Tech Stack:** Minecraft 1.21.1, NeoForge 21.1.86, GeckoLib 4.7.4, Java 21, Python PIL texture generation.

## Global Constraints
- Minecraft 1.21.1, NeoForge 21.1.86 (MDK 7.0.153), Java 21, GeckoLib 4.7.4 (`software.bernie.geckolib`).
- Preserve 3D `.geo.json` geometry and `display` hand transforms of `manopla` and all 6 `*_stone` items.
- Do not break `kubejs/` or `config/ftbquests/` (`infinitynova:manopla`, `infinitynova:tesseract`, 6 stones remain intact).
- Build & deploy final JAR to `C:\Users\fireo\curseforge\minecraft\Instances\Infinity Nova Reforged\mods\infinitynova-1.0.0.jar` and verify SHA256.

## Review Focus
- GUI slot depth/blend state leak after `renderInGui` custom additive shimmer/halo (must restore `RenderSystem.setShaderColor(1,1,1,1)`, `disableBlend()`, `enableDepthTest()`, and `Lighting.setupFor3DItems()`).
- First-person / third-person `RenderType.entityTranslucent` + `AutoGlowingGeoLayer` ordering so inner blinding Space core renders cleanly inside outer translucent crystal without Z-fighting.
- Zero leftover references or dangling texture/recipe/lang errors for removed `loki_scepter`.
- Passive particle throttling in `GauntletItem.inventoryTick` and `TesseractItem.inventoryTick` / entity updates so world does not spam particles at 20 Hz per player.
- GUI icon framing: uniform padding, crisp nearest/clean alpha edges, zero clipped corners on high GUI scales.

---

### Task 1: Remove `loki_scepter` Completely
**Files:**
- Modify: `src/main/java/com/exemplo/meumod/registry/ModItems.java`
- Modify: `src/main/java/com/exemplo/meumod/registry/ModCreativeTabs.java`
- Modify: `src/main/resources/assets/infinitynova/lang/en_us.json`
- Modify: `src/main/resources/assets/infinitynova/lang/pt_br.json`
- Modify: `src/main/resources/META-INF/neoforge.mods.toml`
- Delete: `LokiScepterItem.java`, `LokiScepterModel.java`, `LokiScepterRenderer.java`, `loki_scepter.geo.json`, `loki_scepter.animation.json`, `models/item/loki_scepter.json`, `textures/item/loki_scepter.png`, `data/infinitynova/recipe/loki_scepter.json`, `textures/item/varinha_magica.png`

- [ ] Remove Java registration, creative tab entry, lang keys, and `mods.toml` comment.
- [ ] Delete all `loki_scepter` Java/resource/recipe files and unused `varinha_magica.png`.

### Task 2: Generate Final Pixel-Art Icons & MCU Tesseract 3D Textures + Geo/Anim
**Files:**
- Overwrite: `textures/item/manopla.png` (128x128 composited from `gauntlet_gui.png` + `gauntlet_gems.png`, zero background, centered)
- Create: `textures/item/manopla_aura.png` (128x128 emissive sparkle/aura mask for GUI/VFX shimmer)
- Overwrite: `textures/item/{mind,power,reality,soul,space,time}_stone.png` (16x16 faceted centered sprites)
- Overwrite: `textures/item/tesseract.png` (16x16 crystalline MCU isometric cube)
- Create: `textures/item/tesseract_3d.png` (64x64 translucent sapphire/ice-blue crystal + inner core texture)
- Create: `textures/item/tesseract_3d_glowmask.png` (64x64 AutoGlowingGeoLayer emissive core + crystal edge veins)
- Create: `geo/tesseract.geo.json` (smooth outer crystal cube + thin luminous edge highlight + inner nested nebula cube + blazing plasma core)
- Create: `animations/tesseract.animation.json` (majestic slow core drift & breath)
- Overwrite: `models/item/tesseract.json` (`builtin/entity` + tuned 1st/3rd person/ground/fixed/gui `display` transforms)

- [ ] Run generator script in scratch dir to write all PNGs cleanly and validate alpha bounding boxes.
- [ ] Write `tesseract.geo.json`, `tesseract.animation.json`, and `models/item/tesseract.json`.

### Task 3: Extract `GuiIconGeoItemRenderer`, Wire `StoneRenderer`, Upgrade `GauntletItem`/`GauntletRenderer`, Create `TesseractItem`/`TesseractModel`/`TesseractRenderer`
**Files:**
- Create: `src/main/java/com/exemplo/meumod/client/GuiIconGeoItemRenderer.java`
- Modify: `src/main/java/com/exemplo/meumod/client/GauntletRenderer.java`
- Modify: `src/main/java/com/exemplo/meumod/client/StoneRenderer.java`
- Modify: `src/main/java/com/exemplo/meumod/item/GauntletItem.java`
- Create: `src/main/java/com/exemplo/meumod/item/TesseractItem.java`
- Create: `src/main/java/com/exemplo/meumod/client/TesseractModel.java`
- Create: `src/main/java/com/exemplo/meumod/client/TesseractRenderer.java`
- Modify: `src/main/java/com/exemplo/meumod/registry/ModItems.java`

- [ ] Implement `GuiIconGeoItemRenderer<T extends Item & GeoAnimatable>` with shared fullbright `renderInGui` + optional pulsed aura/glint overlay cleanly restoring GL state.
- [ ] Refactor `GauntletRenderer` and `StoneRenderer` to extend `GuiIconGeoItemRenderer`.
- [ ] Add subtle throttled orbiting stone/gold particle ambiance to `GauntletItem.inventoryTick`.
- [ ] Implement `TesseractItem` (GeoItem idle loop + `inventoryTick`/`onEntityItemUpdate` spawning `ModParticles.SPACE_WARP` & `ParticleTypes.END_ROD` wisps), `TesseractModel`, and `TesseractRenderer` (extends `GuiIconGeoItemRenderer<TesseractItem>`, adds `AutoGlowingGeoLayer`, returns `RenderType.entityTranslucent(texture)`, renders subtle additive cyan corona & crackling electric arcs in 3D).
- [ ] Register `TESSERACT` as `TesseractItem` in `ModItems.java`.

### Task 4: Build, Deploy, Verify Visuals & Log to Obsidian
- [ ] Run `./gradlew.bat build --no-daemon` and confirm `BUILD SUCCESSFUL`.
- [ ] Check built JAR contains expected new assets/classes and zero `loki_scepter` files.
- [ ] Deploy JAR to `C:\Users\fireo\curseforge\minecraft\Instances\Infinity Nova Reforged\mods\infinitynova-1.0.0.jar` and verify matching SHA256.
- [ ] Render final verification check from actual mod PNGs + `tesseract.geo.json` + `tesseract.json` transforms and inspect via `read_file`.
- [ ] Update `Infinity Nova` Obsidian note in vault `Antigravidade`.
