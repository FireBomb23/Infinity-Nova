# Design: Polimento dos Slots 2D, Remoção do Cetro do Loki e Tesseract 3D

**Data:** 2026-11-15  
**Stack:** Minecraft 1.21.1 | NeoForge 21.1.86 | Java 21 | GeckoLib 4.7.4

---

## 1. Intenção e Porquê
Fechar a apresentação visual de todos os 8 itens do mod (`manopla`, `tesseract` e as 6 Joias do Infinito):
- Hoje as pixel arts existentes estão com resoluções quebradas/assimétricas (`42×45`, `44×45`, `88×88`, `1200×1200`), deslocadas do centro e borradas ao serem reduzidas para o slot `16×16`; além disso `StoneRenderer` ainda renderizava blocos 3D gigantes no slot em vez das pixel arts.
- O `tesseract` era apenas um sprite 2D estático (`item/generated`), enquanto todos os demais itens têm modelo 3D animado na mão.
- O `loki_scepter` não faz mais parte do escopo do mod e deve ser removido por completo.

## 2. Escopo, Metas e Não-Metas
- **Metas:**
  1. Remover completamente o item `loki_scepter` (código Java, receita, registro, assets e traduções).
  2. Elevar a qualidade e padronizar as pixel arts 2D dos 8 itens num grid nítido (centradas, margem uniforme, sombreado/brilho polido) e exibi-las em `renderInGui` via um helper compartilhado sem duplicação.
  3. Transformar o `tesseract` num item `GeoItem` 3D animado (cubo cósmico azul com núcleo energético interno giratório) com encaixe validado na mão em 1ª/3ª pessoa e ícone 2D nítido no slot GUI.
- **Não-Metas / Restrições:**
  - Não alterar a geometria `.geo.json` nem o posicionamento 3D na mão da `manopla` nem das 6 pedras (já validados).
  - Não quebrar receitas KubeJS do modpack (`infinitynova:tesseract` é usado em `Space.js` e `Tesseract.js` — o ID registado `infinitynova:tesseract` permanece idêntico).

---

## 3. Abordagens Consideradas
- **Abordagem escolhida — Ícones 2D Pixel-Art Nítidos no Slot + Modelos 3D Animados na Mão/Chão (Manopla, 6 Pedras e Tesseract):**
  - **Porquê:** Sprites pixel-art nativos (grid limpo sem escalonamento quebrado `42×45`) ficam nítidos no slot `16×16` como itens vanilla, sem sombreamento escuro de cubos 3D pequenos, mantendo coerência visual entre Manopla, Tesseract e Joias — enquanto o mundo/mão exibe os modelos 3D animados via GeckoLib.
  - **Alternativa descartada (Tudo 3D no Slot):** Cubos pequenos em `16×16` perdem nitidez/cor devido à iluminação direcional de GUI e UVs estreitas de `manopla_3d.png`.

---

## 4. Arquitetura e Mudanças Detalhadas

### 4.1. Remoção Completa do `loki_scepter`
- Deletar classes Java: `LokiScepterItem.java`, `LokiScepterModel.java`, `LokiScepterRenderer.java`.
- Remover `LOKI_SCEPTER` de `ModItems.java` e `ModCreativeTabs.java`.
- Deletar receita `data/infinitynova/recipe/loki_scepter.json`.
- Deletar assets: `models/item/loki_scepter.json`, `geo/loki_scepter.geo.json`, `animations/loki_scepter.animation.json`, `textures/item/loki_scepter.png` (e `varinha_magica.png` se não usado — verificar antes de apagar).
- Remover `"item.infinitynova.loki_scepter"` de `lang/en_us.json` e `lang/pt_br.json`, e atualizar comentário em `META-INF/neoforge.mods.toml`.

### 4.2. Pixel Arts Melhoradas e Padronizadas (Slots GUI)
- **Resolução e grid:**
  - **6 Joias (`mind_stone.png`, `power_stone.png`, `reality_stone.png`, `soul_stone.png`, `space_stone.png`, `time_stone.png`)** e **`tesseract.png`**: redesenhar/limpar em **`16×16` pixels nítidos** (potência de 2 exata, 1:1 com slot vanilla, margem uniforme de 1–2 px nas bordas), com silhueta distinta de gema lapidada/cubo cósmico, contorno escuro contrastante, degradê rico e ponto especular branco fiel às cores de cada pedra.
  - **`manopla.png`**: ajustar para grid limpo **`32×32`** (para preservar o detalhe dos dedos e das 6 joias engastadas) com margem simétrica de `2 px` e nitidez pixel-perfect (sem precisar reduzir escala no `manopla.json`, ou com `gui.scale` `1.0`).
- **Renderização compartilhada no Slot (`GuiIconGeoItemRenderer<T>`):**
  - Extrair base `GuiIconGeoItemRenderer<T extends Item & GeoAnimatable>` estendendo `GeoItemRenderer<T>`, parametrizando o `ResourceLocation` do ícone 2D GUI (por função `Function<T, ResourceLocation>` ou método abstrato `getGuiIcon(T)`).
  - `GauntletRenderer`, `StoneRenderer` e `TesseractRenderer` passam a herdar dessa base — eliminando duplicação de código de vértices em `renderInGui`.

### 4.3. Tesseract 3D (`GeoItem`)
- **Classes Java:**
  - `TesseractItem extends ColoredItem implements GeoItem`: controlador de animação em loop `"idle"` (mesmo padrão de `StoneItem`).
  - `TesseractModel extends GeoModel<TesseractItem>`: aponta para `geo/tesseract.geo.json`, `textures/item/tesseract_3d.png`, `animations/tesseract.animation.json`.
  - `TesseractRenderer extends GuiIconGeoItemRenderer<TesseractItem>`: renderiza `textures/item/tesseract.png` no GUI e o cubo 3D na mão/chão.
  - Registrar `TESSERACT` em `ModItems.java` usando `TesseractItem`.
- **Modelo 3D (`geo/tesseract.geo.json`) & Textura (`tesseract_3d.png` `64×64`):**
  - Bone `"outer_cube"`: cubo cósmico `6×6×6` centrado em `(0, 4, 0)` com faces emolduradas azul-cobalto/ciano luminoso e centro translúcido/energético.
  - Bone `"inner_core"`: núcleo interno `3.2×3.2×3.2` concêntrico em ciano/branco intenso (Space-energy).
- **Animação (`animations/tesseract.animation.json`):**
  - `"idle"` (loop 4s): `"outer_cube"` flutua suavemente; `"inner_core"` gira nos eixos X/Y em contrarrotação + leve pulso de escala (`0.95 → 1.12`).
- **Posição na mão (`models/item/tesseract.json`):**
  - `thirdperson_righthand` / `thirdperson_lefthand`: segurado/repousado na frente da palma do player (validado por render 3D em jogador, sem voar nem enterrar).
  - `firstperson_righthand` / `firstperson_lefthand`: isométrico `[0, 45, 0]` / `[0, 225, 0]` nítido no canto da mão.
  - `ground`: flutuando e girando sobre o chão.

## 5. Verificação / Critério de Pronto
1. Build completo `./gradlew.bat build --no-daemon` com zero erros.
2. Zero ocorrências residuais de `loki_scepter`.
3. Preview visual gerado em imagem única mostrando:
   - Todos os 8 ícones simulados lado a lado dentro de slots Minecraft `16×16` reais.
   - Render 3D do player segurando o Tesseract na mão (vista frontal, lateral e zoom).
4. JAR copiado para `CurseForge\mods\infinitynova-1.0.0.jar` com SHA-256 idêntico e Obsidian atualizado.
