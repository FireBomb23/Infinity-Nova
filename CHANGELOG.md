# Infinity Nova — Changelog

> Banner oficial para CurseForge / Modrinth: `docs/brand/banner_changelog.png`

## 7.0.0 — Progression Overhaul, Receptacle Crafting & VFX Stability

### Progressão, Receitas & Advancements
- **Receitas dos Receptáculos Cósmicos**: adicionada receita própria para o **Cetro de Loki** (`loki_scepter.json`) e atualizadas as receitas de **Eye of Agamotto**, **Power Orb** e **The Aether** para não exigirem a Joia prévia.
- **Joias Exclusivas de Exploração/Extração**: removidas as receitas das 5 Joias com receptáculo (`mind_stone`, `power_stone`, `reality_stone`, `space_stone`, `time_stone`), mantendo apenas a receita da **Soul Stone** (`soul_stone.json`).
- **Árvore de 20 Advancements em 3 Ramos**:
  - Ramo *Receptáculos Cósmicos* (`first_receptacle` + 5 receptáculos + `all_receptacles`).
  - Ramo *Joias do Infinito* (`first_stone` + 6 joias + `all_stones`).
  - Ramo *Manopla & Estalo* (`gauntlet` em `root` → `socket_stone` → `first_cast` → `snap`).

### Correções
- **VFX (`GauntletVfxRenderer`)**: restaurado `hasVerts` antes de `bb.build()` para evitar crash de buffer vazio quando não houver vértices desenhados.

---

## 6.0.0 — Cosmic Receptacles, Curios Integration & 2-Pass 3D Models

### Receptáculos Cósmicos (5 Artefatos Jogáveis)
- **Sistema Unificado (`AbstractReceptacleItem`, `ReceptacleType`, `ReceptacleEventHandler`)**:
  - Todos os 5 receptáculos possuem **4 habilidades** (`[R]` arma `LMB` / `RMB` / `F` no HUD Hwei + `[G]` especial) e **extração segura** (`Shift + Segurar RMB`) da respetiva Jóia do Infinito.
  - **Loki's Scepter (Mente):** *Subjugation Beam*, *Mind Control*, *Telekinetic Slam* e *Illusion Decoy* (`[G]`), com modelo 3D (`loki_scepter.geo.json`) e animações.
  - **The Tesseract (Espaço):** *Rift Blink*, *Cosmic Bolt*, *Spatial Rift Pull* e *Bifrost Anchor* (`[G]`).
  - **Eye of Agamotto (Tempo):** *Temporal Bolt* (estase temporal), *Time Loop* (teleporte/save de morte pós-mitigação), *Chrono Field* e *Age Manipulation* (`[G]`).
  - **Power Orb (Poder):** *Cosmic Blast*, *Gravity Crush*, *Power Surge* e *Orbital Cataclysm* (`[G]`).
  - **The Aether (Realidade):** *Crimson Tendrils*, *Reality Distortion*, *Aether Phase* (50% esquiva) e *Dark Matter Convergence* (`[G]`).

### Integração Curios API (`9.4.2+`)
- **Eye of Agamotto no Slot de Colar (`CuriosCompat`, `CuriosClientCompat`, `EyeOfAgamottoCurioRenderer`)**:
  - Requer o slot `necklace` do Curios para usar habilidades e partículas passivas, renderizando o amuleto em 3D no peito do jogador.

### Modelos 3D, Loot, Receitas & Estabilidade
- **Renderer 2 Passes (`TwoPassReceptacleRenderer`)**: camadas opacas com glowmask (`AutoGlowingGeoLayer`) + aura translúcida fullbright sem Z-fighting.
- **Sobrevivência & Progressão**:
  - Receitas de crafting próprias para todos os **5 Receptáculos Cósmicos** (`loki_scepter`, `tesseract`, `eye_of_agamotto`, `power_orb`, `aether`) sem exigir a Joia prévia.
  - Removidas as receitas das 5 Joias com receptáculo (mantida apenas a receita da `soul_stone`); Joias obtidas via loot ou extração (`Shift + Segurar RMB`).
  - Árvore de **20 advancements** organizada em 3 ramos (`first_receptacle` + 5 receptáculos + `all_receptacles`, `first_stone` + 6 joias + `all_stones`, `gauntlet` → `socket_stone` → `first_cast` → `snap`).
- **Correções & Rede**: isolamento de payloads client (`ClientPayloadHandler`), correção de nomes de animação GeckoLib (`EyeOfAgamottoItem`, `PowerOrbItem`), proteção contra reset de cooldown ao relogar, fallback seguro de blink e proteção contra buffer vazio em `GauntletVfxRenderer`.

---

## 5.0.0 — Major Evolution: Visual Rework, 3D Models, Tesseract, Hwei Ability System & Socketing UX

### Manopla do Infinito (3D, HUD, Animações, VFX & Socketing)
- **Melhorias de Usabilidade nos Encaixes (Socketing UX)**:
  - Tooltips dinâmicos e coloridos ao passar o cursor sobre encaixes vazios da Manopla, indicando qual Jóia pertence àquele slot específico.
  - Efeito visual de contorno pulsante colorido no slot correspondente ao segurar uma Jóia do Infinito com o cursor.
  - Suporte completo para Manopla mantida na mão secundária (offhand) ou em qualquer slot de inventário ao abrir GUI, acionar toggles e executar habilidades.
- **Mecânica do Estalar de Dedos (Snap Balance & VFX)**:
  - Eliminação agora dividida balanceadamente em 50% dos mobs no campo visual do jogador e 50% dos mobs distantes (garantindo impacto visual perceptível na tela).
  - Onda expansiva do Snap ampliada (raio de 120 blocos) com flash cósmico dourado e partículas `snap_ash` personalizadas.
- **Pixel Art 2D nos Slots (`manopla.png`)**:
  - Nova arte nativa `32×32` desenhada artesanalmente em escala 1:1 com alfa binário (sem perda de definição ou borrões com `GL_NEAREST`).
  - Anatomia em 4 dedos arredondados, antebraço chanfrado em ouro/bronze Uru e as 6 Jóias destacadas com brilhos especulares.
  - Removido `manopla_aura.png` para evitar halos esbranquiçados na interface.
- **Sistema Hwei / Roda de Jóias**:
  - Implementado `StoneWheelScreen.java`, `HweiClientState.java` e `HweiHudOverlay.java` para seleção e conjuração de habilidades.
  - Sincronização de cooldowns e efeitos com `CooldownSyncPacket.java`, `StoneVfxPacket.java` e `AbilityCooldownTracker.java`.
- **Renderer & Animações GeckoLib**:
  - `GauntletModel.java`, `GauntletRenderer.java` e `GauntletVfxRenderer.java`.
  - Modelo `manopla.geo.json`, animações `manopla.animation.json` e textura `manopla_3d.png`.

### Jóias do Infinito (Correção de Slots & 3D)
- **Correção da Proporção nos Slots**:
  - Identificada e corrigida a rotação/escala isométrica `[30, 45, 0], 1.8x` que esticava os ícones em todos os 6 modelos de item (`mind_stone.json`, `power_stone.json`, etc.).
  - Definida transformação de GUI 2D como identidade (`0,0,0`), mantendo encaixe 3D correto em mãos e no chão.
- **Renderizador & Modelos 3D**:
  - Criados `StoneModel.java`, `StoneRenderer.java` e `GuiIconGeoItemRenderer.java` com separação de renderização 2D/3D.
  - Modelos `.geo.json` e animações `.animation.json` dedicados para cada jóia.

### Tesseract (Cubo Cósmico MCU/HQs)
- **Item e Renderer 3D em 2 Passes**:
  - Criados `TesseractItem.java`, `TesseractModel.java` e `TesseractRenderer.java`.
  - Geometria em camadas (`tesseract.geo.json` e `tesseract.animation.json`): núcleo singular opaco `inner_core`, gaiolas de energia contra-rotativas `mid_energy`/`mid_ring` e casca de safira translúcida `outer_glass`.
  - Texturas mapeadas por face: `tesseract_3d.png` e `tesseract_3d_glowmask.png`.
  - Correção de Z-fighting e lavagem de textura através de renderização em 2 etapas controladas com `bs.endBatch(coreType)`.
- **Prevenção de Crash**:
  - Adicionado `suppressPostCleanup` para evitar que `doPostRenderCleanup()` zere o `currentItemStack` antes da conclusão do segundo passe, prevenindo `NullPointerException` ao carregar o mundo.
- **Ícone e Partículas**:
  - Novo ícone isométrico nítido `tesseract.png` `32×32`.
  - Emissão de partículas cósmicas `SPACE_WARP` e `ELECTRIC_SPARK` em mãos e no chão.

### Sistema de Partículas Personalizadas
- Registrado `ModParticles.java` com 7 novos tipos de partículas: `mind_mote`, `power_spark`, `reality_shard`, `snap_ash`, `soul_wisp`, `space_warp` e `time_rune`.
- Adicionado `InfinityGlowParticle.java` para renderização visual das habilidades do mod.

### Removido
- Excluído completamente o Cetro de Loki (`loki_scepter`):
  - Classes Java: `LokiScepterItem.java`, `LokiScepterModel.java`, `LokiScepterRenderer.java`.
  - Recursos: `loki_scepter.animation.json`, `loki_scepter.geo.json`, `loki_scepter.json`, texturas `loki_scepter.png`, `varinha_magica.png` e receita `loki_scepter.json`.
  - Removidos registros em `ModItems`, `ModCreativeTabs`, `neoforge.mods.toml` e localizações (`en_us.json` / `pt_br.json`).

---

## 1.0.1 — Bug Fixes & Cleanup

### Mind Stone
- **Passive**: removed passive damage — now only applies Glowing to nearby mobs (no longer deals damage on its own)

### Reality Stone
- **Active**: mobs are now silently removed on transformation — no drops appear at the moment of transformation
- **Active**: killing a transformed sheep now drops the **original mob's loot** (pre-generated from the mob's real loot table), not sheep loot
- **Active**: transformed sheep can no longer be re-transformed by a second Reality activation (prevents loot duplication)
- **Active (Ender Dragon)**: Dragon now dies properly — the **Dragon Egg spawns**, the **"Free the End" achievement** fires, and the **end portal activates** exactly as in a normal kill; a cosmetic sheep spawns at the Dragon's position with no item drops

### Soul Stone
- **Active**: Endermen no longer teleport when drained (damage source now carries the player entity, bypassing the Enderman teleport condition)
- **Active**: now correctly deals damage to the **Ender Dragon**

### Power Stone
- **Active**: now correctly deals damage to the **Ender Dragon** (pulses routed through Dragon head part with player-source damage)

### Passive System
- Passive effects now activate from **anywhere in the inventory**, not only when holding the Gauntlet in hand

### Removed
- Removed all **Smeltery / Forge** content (blocks, block entities, recipes, loot tables, assets, lang entries)
- Removed **tooltips** from all stone items
- Removed `ModBlocks` and `ModBlockEntities` classes

### Technical
- `hurtEntity()` helper: uses `EnderDragon.hurt(dragon.head, src, amount)` for direct Dragon damage; all stones use `indirectMagic(player, player)` as damage source so the player entity is always carried (required for Dragon's damage gate)
- `getNearbyMobs()` now filters `isAlive()` — excludes mobs in death animation to prevent double-drop interactions
- `activeReality()` skips entities already tagged as `CosmeticSheep` or `RealityDrops`
- Removed `LivingDropsEvent` + NBT loot transfer approach from previous version; replaced with pre-generation via `LootParams` + direct `discard()`

---

## 1.0.0 — Initial Release

### Gauntlet
- Added the Infinity Gauntlet item (`manopla`) — holds up to 6 Infinity Stones in a custom GUI (open with **X**)
- Stones only function when placed inside the Gauntlet, not standalone
- **Snap mechanic**: press **G** with all 6 stones equipped to kill half of all living entities in the world, return the stones to your inventory, remove the Gauntlet, and broadcast *"I am inevitable."* in chat
- Snap plays a custom sound effect

### Passive / Active System
- Each stone has an independent **passive** (toggled ON/OFF via button in the Gauntlet GUI) and an **active** (fired with **Numpad 1–6**)
- Passive state is stored per-stone via a bitmask on the Gauntlet item — survives relog and world restart
- Active abilities have a **2-second cooldown** per stone

### Mind Stone — Numpad 1
- **Passive**: applies Glowing and Weakness V to all mobs within 60 blocks continuously
- **Active**: forces all mobs within 50 blocks to attack each other; applies Weakness V and Slowness III for 10 seconds; spawns yellow particle burst

### Power Stone — Numpad 2
- **Passive**: grants the player Strength V continuously
- **Active**: fires 5 pulses of 300 magic damage (armor-bypassing) in a 30-block radius, one pulse every 4 ticks; spawns purple particles on each hit mob and on the player

### Reality Stone — Numpad 3
- **Passive**: 70% chance to dodge any incoming attack automatically; spawns red particles on dodge
- **Active**: transforms all mobs within 40 blocks into sheep; spawns red particles at each transformation

### Soul Stone — Numpad 4
- **Passive**: 50% omnivamp — heals the player for 50% of all damage dealt to mobs
- **Active**: locks onto the mob in the player's crosshair within 8 blocks and begins an exponential life drain — starts at 10 HP/tick, doubles every 5 ticks, capped at 500 HP/tick; player heals for every point drained; drain continues until the mob dies or the player dies (no time limit); spawns orange soul particles streaming from mob to player

### Space Stone — Numpad 5
- **Passive**: grants the player Speed V continuously
- **Active**: teleports the player up to 200 blocks in the direction they are looking, stopping at the first solid block

### Time Stone — Numpad 6
- **Passive**: grants the player Haste V continuously
- **Active**: freezes all mobs within 60 blocks in place for 20 seconds — mobs cannot move but can still be attacked and killed; when the freeze expires mobs resume normal behavior; green particles orbit frozen mobs each second and burst on unfreeze

### Technical
- NeoForge 1.21.1
- Custom C2S packets: `OpenGauntletPacket`, `SnapPacket`, `ToggleStonePacket`, `UseActivePacket`
- Server-tick driven systems for Power Stone pulses, Time Stone freeze, and Soul Stone drain (no `TickTask` dependency)
- Per-stone colored `DustParticleOptions` particles: yellow (Mind), purple (Power), red (Reality), orange (Soul), cyan (Space), green (Time)
- Stones stored via `DataComponents.CONTAINER`; passive mask stored via `DataComponents.CUSTOM_DATA`
