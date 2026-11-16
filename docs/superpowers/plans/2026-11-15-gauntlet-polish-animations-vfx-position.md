# Gauntlet Polish (Animations, Hand Position, VFX & Audio) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Polish the Infinity Gauntlet's animations (trigger wireup + living idle + punchy cast clips), hand display alignment in 1st/3rd person, and ability VFX/audio (SFX on all 18 powers, particles, and 3D additive visuals).

**Architecture:** Connect GeckoLib's `triggerAnim` on both server and client to execute synchronized hand animations when abilities/snap are fired; update `manopla.json` item display transforms for clean perspective and crosshair visibility; upgrade `manopla.animation.json` keyframes; add comprehensive vanilla `SoundEvents` audio and particle emissions in `StoneEventHandler.java`; enhance 3D geometry and screen shake in `GauntletVfxRenderer.java`.

**Tech Stack:** Minecraft 1.21.1, NeoForge 21.1.86, GeckoLib 4.7.4, Java 21, OpenGL / Blaze3D.

**Spec:** `docs/superpowers/specs/2026-11-15-gauntlet-hwei-rework-design.md`

## Global Constraints
- Target loader: NeoForge 21.1.86, Java 21 (`C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot`).
- Strict API: Only official Mojang / NeoForge 1.21.1 mappings and GeckoLib 4.7.4.
- Zero network lag on cast: trigger client-side animation immediately upon key press in `ClientEventHandler`, server confirms and broadcasts to other tracking players.
- Retain all 18 Hwei abilities, cooldown tracking, and HUD intact.

## Review Focus
1. `triggerAnim` called on non-Gauntlet item or null level (must guard `instanceof GauntletItem` and null check).
2. Offhand vs Mainhand gauntlet: `GeoItem.getOrAssignId` correctly assigns stack component ID.
3. Audio volume & pitch: balanced around 0.8 - 1.2f, localized to caster coordinates.
4. First-person view obstruction: gauntlet must not block crosshairs or center screen at FOVs 70 to 110.
5. Third-person glove alignment: must sleeve naturally over player arm bone without Z-fighting or floating off the wrist.

---

### Task 1: Fine-Tune Gauntlet Display Transforms in `manopla.json`

**Files:**
- Modify: `src/main/resources/assets/infinitynova/models/item/manopla.json`

**Interfaces:**
- Consumes: Minecraft `ItemTransforms` format (`firstperson_righthand`, `firstperson_lefthand`, `thirdperson_righthand`, `thirdperson_lefthand`, `gui`, `ground`, `fixed`).
- Produces: Correctly positioned and scaled 3D gauntlet model in all player perspectives.

- [ ] **Step 1: Update `firstperson_righthand` and `firstperson_lefthand`**
  - Elevate Y translation from -2.4 to -1.7 so the knuckles and 6 Infinity Stones are clearly visible in the lower-right quadrant.
  - Set rotation to `[-10, -22, 10]` (right hand) and `[-10, 22, -10]` (left hand).
  - Set translation to `[1.0, -1.7, 0.4]` (right hand) and `[-1.0, -1.7, 0.4]` (left hand).
  - Set scale to `[0.78, 0.78, 0.78]`.

- [ ] **Step 2: Update `thirdperson_righthand` and `thirdperson_lefthand`**
  - Set rotation to `[90, -90, 0]` (right hand) and `[90, 90, 0]` (left hand).
  - Set translation to `[0.0, -0.2, 0.2]` to align snugly with player arm bone.
  - Set scale to `[0.70, 0.70, 0.70]`.

- [ ] **Step 3: Verify JSON syntax and schema validity**
  - Run python script to parse and validate `manopla.json`.

---

### Task 2: Wire GeckoLib Animation Triggers & Polish Clips

**Files:**
- Modify: `src/main/java/com/exemplo/meumod/event/StoneEventHandler.java`
- Modify: `src/main/java/com/exemplo/meumod/client/ClientEventHandler.java`
- Modify: `src/main/resources/assets/infinitynova/animations/manopla.animation.json`

**Interfaces:**
- Consumes: `GauntletItem.triggerAnim(player, id, "gauntlet_controller", animName)`, `GeoItem.getOrAssignId(stack, serverLevel)`, `GeoItem.getId(stack)`.
- Produces: Instant client-side and synchronized server-side animation playback for all 18 cast clips, snap, and dynamic idle.

- [ ] **Step 1: Wire `triggerAnim` in `StoneEventHandler.java`**
  - In `executeStoneAbility(ServerPlayer, InfinityStoneType, int)`: check if player is holding `GauntletItem` in main/offhand, retrieve `getOrAssignId`, call `gauntlet.triggerAnim(player, id, "gauntlet_controller", ability.animationName())`.
  - In `handleSnap(ServerPlayer)`: call `gauntlet.triggerAnim(player, id, "gauntlet_controller", "snap")`.

- [ ] **Step 2: Wire zero-latency client-side `triggerAnim` in `ClientEventHandler.java`**
  - When LMB, RMB, or F key is intercepted while armed, call `gauntlet.triggerAnim(player, GeoItem.getId(stack), "gauntlet_controller", ability.animationName())` before/alongside sending `UseActivePacket`.

- [ ] **Step 3: Upgrade `idle` in `manopla.animation.json`**
  - Add smooth breathing keyframes: finger base & tips curling gently (0° to 12° over 2.5s loop), gauntlet bone subtle sway, 6 stones pulsing slightly in scale.

- [ ] **Step 4: Upgrade `snap` and 18 cast animations in `manopla.animation.json`**
  - Enhance `snap`: thumb sliding across index/middle finger, sharp snap contraction, wrist recoil back.
  - Enhance 18 casts: add distinctive punches, claw gestures, mystic rotations, and hand thrusts with smooth eases.

---

### Task 3: Comprehensive SFX Audio & Particle Overhaul

**Files:**
- Modify: `src/main/java/com/exemplo/meumod/event/StoneEventHandler.java`

**Interfaces:**
- Consumes: `level.playSound(null, x, y, z, SoundEvent, SoundSource.PLAYERS, volume, pitch)`.
- Produces: Immersive audio and visual particle feedback for every active ability and passive effect.

- [ ] **Step 1: Implement audio mapping helper in `StoneEventHandler.java`**
  - Define appropriate vanilla `SoundEvent` pairs (cast sound + impact sound) for all 6 stones and their 18 abilities:
    - Power: `SoundEvents.WARDEN_SONIC_BOOM` (low pitch), `SoundEvents.GENERIC_EXPLODE`, `SoundEvents.LIGHTNING_BOLT_THUNDER`.
    - Space: `SoundEvents.ENDERMAN_TELEPORT`, `SoundEvents.RESPAWN_ANCHOR_DEPLETE`, `SoundEvents.PORTAL_TRAVEL`.
    - Reality: `SoundEvents.AMETHYST_BLOCK_RESONATE`, `SoundEvents.EVOKER_CAST_SPELL`, `SoundEvents.ENCHANTMENT_TABLE_USE`.
    - Soul: `SoundEvents.SOUL_ESCAPE`, `SoundEvents.BEACON_ACTIVATE`, `SoundEvents.WARDEN_HEARTBEAT`.
    - Time: `SoundEvents.BELL_RESONATE`, `SoundEvents.CONDUIT_ACTIVATE`, `SoundEvents.EXPERIENCE_ORB_PICKUP`.
    - Mind: `SoundEvents.BEACON_POWER_SELECT`, `SoundEvents.ELDER_GUARDIAN_CURSE`, `SoundEvents.WARDEN_SONIC_CHARGE`.
    - Snap: `SOUND_SNAP` + `SoundEvents.LIGHTNING_BOLT_THUNDER` + `SoundEvents.ENDER_DRAGON_GROWL`.

- [ ] **Step 2: Add audio and particle triggers to each of the 18 abilities in `StoneEventHandler.java`**
  - Play sounds at player position on cast, and at target impact point.
  - Spawn dense directional particle bursts for each cast.

---

### Task 4: 3D World VFX & Camera Shake Polish (`GauntletVfxRenderer.java`)

**Files:**
- Modify: `src/main/java/com/exemplo/meumod/client/GauntletVfxRenderer.java`

**Interfaces:**
- Consumes: `StoneVfxPacket` types, `RenderLevelStageEvent`, `ViewportEvent.ComputeCameraAngles`.
- Produces: Polished additive 3D geometric visuals with smooth fade-out and tuned camera shakes.

- [ ] **Step 1: Refine 3D geometry rendering and blend modes**
  - Add pulsating outer rings and energy cores for Power Seismic, Space Singularity, and Time Mandala.
  - Tune duration and camera shake amplitudes to feel impactful without inducing motion sickness.

- [ ] **Step 2: Update WebGL simulator `manopla_viewer.html`**
  - Sync the web visualizer with the new display transform angles and refined clips so the user can preview in-browser.

---

### Task 5: Compilation & In-Game Verification

**Files:**
- All modified files above.

- [ ] **Step 1: Execute Gradle build**
  - Run `$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot'; .\gradlew.bat build --no-daemon`
  - Verify `BUILD SUCCESSFUL`.

- [ ] **Step 2: Log completed improvements in Obsidian vault `Antigravidade`**
  - Update `Infinity Nova.md` with final animation, position, and SFX/VFX improvements.
