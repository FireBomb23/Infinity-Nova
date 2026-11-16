# Design Doc: Reformulação da Manopla (Sistema Hwei + 18 Poderes + Animações)

**Data:** 2026-11-15  
**Stack:** Minecraft 1.21.1 · NeoForge 21.1.86 · Java 21 · GeckoLib 4.7.4  
**Escopo:** Somente **Manopla do Infinito (`GauntletItem`)** — `LokiScepterItem` permanece intacto/fora deste escopo *(escolha nossa; fácil remover depois se desejado)*.

---

## 1. Visão Geral & Objetivos

1. **Sistema Hwei em 2 Passos:** Substituir o excesso de teclas (`Numpad 1–6` em `ModKeyBindings`) por seleção em duas etapas:
   - **Passo 1 (`R`):** Roda Radial central escolhe 1 das **6 Joias** inseridas na Manopla.
   - **Passo 2 (HUD Hwei):** Enquanto a Joia está **armada**, o jogador vê uma barra com **3 poderes ativos** dessa Joia (`[Clique Esq]`, `[Clique Dir]`, `[F]`) e seus cooldowns.
2. **Poderes Fiéis ao Canon em Escala Vanilla OP:**
   - **6 Passivas** (ligadas/desligadas individualmente no menu `X`) + **18 Ativos** (3 por Joia) + **Estalo (`G`)**.
   - Dano calibrado para endgame vanilla: mais forte que Netherite Prot IV / Sharpness V (`18`–`100` dano total em momentos de pico), nunca números infinitos (`1000` continua exclusivo do `SnapPacket`).
3. **Animações 3D & VFX Próprios:**
   - Gestos dedicados na Manopla em `manopla.animation.json` usando os 17 ossos existentes (`finger_*`, `thumb_*`, `gauntlet`, etc.).
   - Efeitos aditivos 3D no mundo (`GauntletVfxRenderer` + `StoneVfxPacket`) e partículas de `ModParticles`.

---

## 2. Arquitetura de Input & UX (Estilo Hwei)

### 2.1 Teclas (`ModKeyBindings`)
- **Mantidas:**
  - `X` (`OPEN_GAUNTLET`): abre `GauntletScreen` (inventário das 6 Joias + toggles de passivas).
  - `G` (`SNAP_GAUNTLET`): dispara o Estalo (requer 6 Joias).
- **Nova:**
  - `R` (`STONE_WHEEL`): abre/alterna a Roda Radial enquanto segura a Manopla (mão principal ou secundária).
- **Removidas:**
  - `USE_MIND`..`USE_TIME` (`Numpad 1–6`) são removidas.

### 2.2 Passo 1 — Roda Radial (`StoneWheelOverlay` / `StoneWheelScreen`)
- Pressionar/segurar `R` exibe uma roda circular no centro da tela dividida em **6 setores** (cor e ícone de cada Joia: Poder, Espaço, Realidade, Alma, Tempo, Mente) alinhados aos slots `0..5` de `GauntletMenu`.
- **Movimento preservado:** implementado sem pausar o jogo e sem travar WASD; ao soltar `R` (ou clicar no setor), se o cursor apontou para um setor com Joia presente na Manopla, aquela Joia fica **armada** (`armedSlot = 0..5`).
- Setores sem Joia equipada na Manopla aparecem apagados e não podem ser armados.

### 2.3 Passo 2 — Estado Armado & HUD Hwei (`HweiHudOverlay`)
- Quando `armedSlot != -1` e o jogador segura a Manopla:
  - Renderiza barra limpa acima da hotbar com nome da Joia armada na cor temática + **3 cartões de poder**:
    - **Slot 0 — `[Clique Esq]`:** Poder Ofensivo / Principal
    - **Slot 1 — `[Clique Dir]`:** Poder Tático / Controle / Terreno
    - **Slot 2 — `[F]`:** Poder Utilitário / Mobilidade / Buff *(escolha nossa: interceptar `keySwapOffhand` somente enquanto uma Joia estiver armada para nunca trocar a Manopla de mão por acidente)*
  - Cada cartão mostra ícone/cor, nome curto, e overlay numérico de cooldown restante (`2.4s`) quando em recarga.
- **Disparo (`ClientEventHandler`):**
  - Quando armada, `InputEvent.InteractionKeyMappingTriggered` cancela o ataque/uso/swap-offhand vanilla e envia `UseActivePacket(armedSlot, abilityIndex)` (`0`, `1` ou `2`) ao servidor.
  - **Desarmar:** pressionar `Esc` ou `Q` (quando armada), ou guardar a Manopla de volta fora das mãos, limpa `armedSlot = -1` e devolve cliques/hotbar normais imediatamente.
  - Pressionar `R` novamente com uma Joia já armada reabre a Roda Radial para trocar direto de Joia.
- **Mudança em `GauntletItem.useOn`:** remover o antigo disparo em massa ao clicar com botão direito em bloco para não conflitar com `[Clique Dir]` armado nem disparar cooldown global acidental.

---

## 3. Rede, Cooldowns & Estado

1. **`UseActivePacket(int stoneOrdinal, int abilityIndex)`:**
   - Identifica a Joia por `InfinityStoneType` (`0..5`), localiza qualquer slot em `GauntletMenu` contendo essa `StoneItem` (mantendo colocação livre nos 6 encaixes sem quebrar saves) e valida `abilityIndex` em `0..2`.
2. **Cooldown Independente por Poder (`AbilityCooldownTracker`):**
   - Guarda expiração por `(UUID, InfinityStoneType, AbilityIndex)` (mover Joias de slot não reseta recarga) e envia `CooldownSyncPacket(int stoneOrdinal, int abilityIndex, int ticks, boolean disarmClient)` ao cliente dono sempre que entra em recarga (ou ao auto-desarmar na *Sobrecarga Cósmica*).
   - O cliente decrementa os ticks localmente para exibir a barra Hwei suave em tempo real.
3. **Passivas Individuais & Mão Oposta:**
   - Mantém `ToggleStonePacket(int slotIndex)` e `stone_active_mask` em `GauntletScreen`.
   - Passivas exigem a Manopla **em uma das mãos** (principal ou secundária). `Alterar Matéria` lê o bloco na mão oposta à da Manopla.
4. **PvP & Aliados:**
   - Jogadores aliados via `/team` (`isAlliedTo`) não são atingidos pelos poderes de controle e recebem cura da Joia da Alma `[F]`; jogadores não-aliados podem ser afetados respeitando equilíbrio vanilla.

---

## 4. Kit Completo das 6 Joias (6 Passivas + 18 Ativos)

> Todas as passivas só aplicam enquanto a Manopla está na mão (ou inventário? *manter regra atual do mod: na mão ou equipada conforme `StoneEventHandler` atual*) e com o toggle daquela Joia ligado no menu `X`.

### 🟣 Joia do Poder (`POWER_STONE`)
- **Passiva:** `Força IV` + `Resistência II` + Imunidade a Knockback (atributo `KNOCKBACK_RESISTANCE` / cancelamento enquanto ativa).
- **1 `[Esq]` — Shockwave Cósmica** *(CD `6s`)*: Mantém os 5 pulsos em `30` blocos (`20` dano mágico por pulso = `100` máx) + empurrão radial.
- **2 `[Dir]` — Raio Sísmico** *(CD `4s`)*: Dispara feixe/impacto até `24` blocos; causa `35` de dano em raio `3.5` blocos e quebra uma área `3×3×3` dropando os blocos (respeitando `destroySpeed >= 0`, nunca quebra Bedrock/End Portal).
- **3 `[F]` — Sobrecarga Cósmica** *(CD `15s`)*: Buff de `8s` que garante acerto crítico + onda de choque pequena (`+15` dano mágico em `3` blocos) em ataques corpo a corpo com a Manopla.

### 🔵 Joia do Espaço (`SPACE_STONE`)
- **Passiva:** `Velocidade III` + Imunidade a dano de queda + `STEP_HEIGHT` aumentado (sobe blocos de `1` de altura sem pular).
- **1 `[Esq]` — Salto Espacial** *(CD `2s`)*: Teleporte preciso na linha de visão até `200` blocos com portal azul na origem e destino.
- **2 `[Dir]` — Singularidade** *(CD `10s`)*: Cria vórtice no ponto mirado (até `30` blocos) por `4s` que puxa mobs, itens e projéteis próximos para o centro e aplica `Slowness V`.
- **3 `[F]` — Passo Dimensional** *(CD `10s`, escolha nossa sobre o domo)*: Atravessa paredes/obstáculos sólidos (não-Bedrock) até `5` blocos na direção do olhar, parando no primeiro espaço livre seguro (`2` blocos livres de altura), com rastro azul.

### 🔴 Joia da Realidade (`REALITY_STONE`)
- **Passiva:** `70%` de chance de desfazer ataque/projétil recebido em estilhaços vermelhos (`LivingIncomingDamageEvent`).
- **1 `[Esq]` — Transmutar Ser** *(CD `10s`)*: Converte mobs não-boss num raio de `25` blocos em ovelhas coloridas *(mantendo geração de loot ou transformação pura limpa, nunca matando bosses instantaneamente)*.
- **2 `[Dir]` — Alterar Matéria** *(CD `4s`)*: Em um raio de `3` blocos ao redor do bloco mirado (até `24` blocos): Lava → Obsidiana, Água → Gelo Compactado, Fogo → Ar; se houver bloco sólido na `offhand` e o jogador segurar `Shift`, substitui blocos comuns (pedra/terra/grama) pelo bloco da `offhand` consumindo do inventário criativo/normal ou temporariamente? *(Escolha nossa para vanilla OP balanceado: conversões elementais Lava/Água/Fogo sempre funcionam grátis; troca de bloco sólido usa `stone/cobblestone/dirt/sand/netherrack` no ponto em área `3×3×3` por bloco decorativo se o jogador estiver com ele na offhand — consome `1` bloco por troca em Survival para evitar dup infinito).*
- **3 `[F]` — Véu de Miragem** *(CD `14s`)*: Aplica `Invisibility` por `8s`, limpa `target` de todos os `Mob` hostis num raio de `32` blocos e deixa um clone visual de partículas vermelhas no ponto original.

### 🟠 Joia da Alma (`SOUL_STONE`)
- **Passiva:** `50%` Roubo de Vida em dano causado + **Pacto da Alma** (evita morte letal restaurando `50%` HP + Absorção II sem consumir a Joia, cooldown interno `120s`).
- **1 `[Esq]` — Dreno Vital** *(CD `8s`)*: Marca alvo até `16` blocos por `2.5s` (`5` ticks de dreno a cada `0.5s`: `2 → 4 → 8 → 16 → 32` dano mágico) curando o jogador em `100%` do dano.
- **2 `[Dir]` — Golpe Astral** *(CD `6s`)*: Impacto direto no alvo mirado até `12` blocos: `24` de dano verdadeiro (`BYPASSES_ARMOR` / magic) + empurrão leve + `Levitation` `0.5s` e `Weakness III` por `5s`.
- **3 `[F]` — Despertar Espiritual** *(CD `12s`)*: Num raio de `15` blocos: cura `+16` HP e remove efeitos negativos de você, jogadores aliados e mobs domesticados (`TamableAnimal`), enquanto causa `30` de dano sagrado em mortos-vivos (`EntityTypeTags.UNDEAD`).

### 🟢 Joia do Tempo (`TIME_STONE`)
- **Passiva:** `Pressa V` (`HASTE` amp 4) + projéteis hostis num raio de `4.5` blocos têm velocidade reduzida em `50%` a cada tick.
- **1 `[Esq]` — Parar o Tempo** *(CD `20s`)*: Congela mobs (`FROZEN_ENTITIES`) **e projéteis no ar** num raio de `60` blocos por `15s` (`300` ticks) e exibe mandala verde de Strange.
- **2 `[Dir]` — Rebobinar** *(CD `18s`)*: Snapshot automático contínuo (buffer circular dos últimos `5s` de posição, rotação, HP e fome do jogador); ao ativar, retorna o jogador exatamente para o estado de `5s` atrás restaurando a vida daquele momento e limpando efeitos negativos.
- **3 `[F]` — Acelerar Era** *(CD `8s`)*: Em raio de `10` blocos acelera crescimento de plantações/árvores (`BonemealableBlock`) e dá boost de ticks (`BlockEntityTicker`) por `6s` em fornalhas/suportes de poção; se segurar `Shift`, avança a hora do mundo (`dayTime += 2000` ticks suavemente) com anéis verdes.

### 🟡 Joia da Mente (`MIND_STONE`)
- **Passiva:** Aplica `Glowing` em entidades vivas num raio de `60` blocos + **+100% XP** ganho (dobra `LivingExperienceDropEvent` / orbs).
- **1 `[Esq]` — Subjugar Mente** *(CD `10s`)*: Mobs num raio de `35` blocos param de atacar o jogador e lutam entre si (`0` dano direto causado pelo poder) por `15s`.
- **2 `[Dir]` — Raio Psíquico** *(CD `5s`)*: Feixe amarelo na direção do olhar até `30` blocos causando `18` de dano mágico no primeiro alvo + raio `2` blocos ao redor, aplicando `Blindness` `3s` e `Slowness III` `4s`.
- **3 `[F]` — Telecinese** *(CD `6s`)*: Prende o mob mirado (até `24` blocos) por `2s` suspenso na frente da mira (não afeta Bosses) e ao término — ou ao apertar `[F]` novamente — arremessa o mob com impulso forte na direção do olhar.

---

## 5. Animações (GeckoLib + VFX 3D)

### 5.1 Clipes em `manopla.animation.json` & `GauntletItem`
Manter `idle` (`loop: true`) e `snap`, substituindo/expandindo os gatilhos de uso para **18 animações distintas** (`cast_<joia>_<1|2|3>` — duração `0.55s`–`1.0s`, `loop: false`), usando os ossos reais de `manopla.geo.json` (`gauntlet`, 4 dedos × 3 segmentos, `thumb_*`):

| Joia | Poder 1 `[Esq]` | Poder 2 `[Dir]` | Poder 3 `[F]` |
|---|---|---|---|
| **Poder** | `cast_power_1` (punho fecha e desce forte) | `cast_power_2` (soco frontal reto) | `cast_power_3` (punho fecha vibrando em sobrecarga) |
| **Espaço** | `cast_space_1` (2 dedos estendidos abrindo fenda) | `cast_space_2` (mão espalmada fechando em garra) | `cast_space_3` (palma para frente deslizando lateral) |
| **Realidade** | `cast_reality_1` (movimento de pinça/estalinho) | `cast_reality_2` (palma aberta varrendo horizontal) | `cast_reality_3` (dedos fechando em leque) |
| **Alma** | `cast_soul_1` (garra puxando energia pra palma) | `cast_soul_2` (empurrão seco com palma aberta) | `cast_soul_3` (mão erguida aberta emanando) |
| **Tempo** | `cast_time_1` (giro horário abrindo mandala) | `cast_time_2` (giro anti-horário rebobinando) | `cast_time_3` (rotação rápida do pulso/dedos) |
| **Mente** | `cast_mind_1` (indicador/médio em foco frontal) | `cast_mind_2` (palma + dedos apontando feixe) | `cast_mind_3` (mão aberta erguendo e jogando) |

*(Fallback visual limpo: enquanto `armedSlot != -1`, a animação `idle` continua rodando suavemente sem travar a transição dos gatilhos `triggerAnim`.)*

### 5.2 VFX 3D no Mundo (`StoneVfxPacket` & `GauntletVfxRenderer`)
Manter os 9 tipos existentes (`0..8`) e adicionar novos tipos para os poderes novos:
- `TYPE_POWER_SEISMIC (9)` & `TYPE_POWER_OVERDRIVE (10)`: feixe roxo de impacto + aura pulsante roxa.
- `TYPE_SPACE_SINGULARITY (11)` & `TYPE_SPACE_PHASE (12)`: anéis concêntricos girando para dentro + flash ciano linear.
- `TYPE_REALITY_MATTER (13)` & `TYPE_REALITY_MIRAGE (14)`: cubos vermelhos girando na área + silhueta de partículas no ponto original.
- `TYPE_SOUL_ASTRAL (15)` & `TYPE_SOUL_AWAKEN (16)`: onda dourado-laranja de impacto + pilar/halo curativo.
- `TYPE_TIME_REWIND (17)` & `TYPE_TIME_ACCEL (18)`: mandala girando em sentido inverso + anéis acelerados.
- `TYPE_MIND_BEAM (19)` & `TYPE_MIND_TELEKINESIS (20)`: feixe contínuo amarelo brilhante + anel psíquico prendendo o alvo.
