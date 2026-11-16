# Design: Manopla do Infinito 3D (Estilo Blockbench / Sketchfab Reference)

## 1. Intenção e Porquê
Replicar a estrutura blocuda e texturizada em pixel-art da referência do Sketchfab (`Chi Blocker Glove`), adaptando-a para a **Manopla do Infinito** do mod *Infinity Nova* em formato 3D de cubos (`manopla.geo.json` + textura pixel-art `64x64`), com preview 3D fiel às texturas pixeladas.

## 2. Objetivos, Não-Objetivos e Anti-Objetivos
- **Objetivos:**
  - Proporção fiel ao braço do Minecraft (`4x10x4` de base), com punho compacto (sem dedos finos separados) e polegar lateral blocudo.
  - Placas de armadura em camadas sobrepostas (caneluras no antebraço, placas laterais chanfradas em degraus, faixa de pulso e placa dorsal).
  - Sockets em cubos para as **6 Joias do Infinito** (4 nos nós do topo do punho: Poder, Espaço, Realidade, Alma; 1 grande no centro do dorso: Mente; 1 no bloco do polegar: Tempo).
  - Textura Pixel-Art `64x64` real (paleta de ouro sombreada pixel a pixel igual a `manopla.png` + brilho nas joias).
  - Preview 3D interativo renderizando as texturas pixel-art (`nearest-neighbor`) diretamente nas faces dos cubos.
- **Não-Objetivos:**
  - Alterar as mecânicas existentes de poder das joias (`StoneEventHandler`).
- **Anti-Objetivos:**
  - Dedos compridos/separados tipo garra ou cores lisas chapadas sem textura pixel-art.

## 3. Restrições
- Minecraft 1.21.1 / NeoForge 21.1.86 / GeckoLib (`format_version: "1.12.0"`).
- Geometria 100% composta por cuboides com UV mapping pixel-perfect.

## 4. Abordagens Consideradas
- **Opção A (Escolhida): Modelo Blockbench/GeckoLib (`manopla.geo.json` + textura pixel-art `.png` + Preview 3D texturizado)** — Compatível diretamente com o mod (mesmo padrão do `loki_scepter.geo.json`) e exportável para Blockbench/Blender.
- **Opção B: Apenas script Blender procedural** — Descartada como principal pois não integra direto no mod e cores procedurais não têm a estética pixel-art do Minecraft.

## 5. Arquitetura da Geometria (Bones & Cubes)
- `gauntlet` (root bone)
  - `arm_core`: Bloco base do braço/punho (`4 x 10 x 4`), texturizado com ouro escuro e punho fechado no topo.
  - `cuff_flutes`: Camada do antebraço inferior (`4.5 x 4.5 x 4.5`) com listras verticais em pixel-art de ouro claro/escuro (igual à base da luva na referência).
  - `side_plates`: Placas laterais escalonadas (`left_guard`, `right_guard`) abraçando o antebraço.
  - `thumb_block`: Bloco lateral do polegar (`1.5 x 3.5 x 2`) + `socket_time` com a **Joia do Tempo (Verde)**.
  - `wrist_band` & `dorsal_plate`: Placa central no dorso da mão com moldura em relevo para a **Joia da Mente (Amarela)**.
  - `knuckle_sockets`: 4 cubos alinhados no topo do punho para **Poder (Roxa)**, **Espaço (Azul)**, **Realidade (Vermelha)** e **Alma (Laranja)**.
