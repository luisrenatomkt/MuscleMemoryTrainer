# Muscle Memory Trainer 1.8.9 (Forge)

Treinador de memória muscular, reflexos e PvP para **Minecraft 1.8.9 Forge** (Java 8, 100% cliente).
O mod **só observa, treina, mede e mostra informações**. Você executa tudo manualmente: não há auto-clicker,
macros, W-tap/S-tap/strafe/recraft automáticos, hitbox, alcance, pacotes ou qualquer cheat.

## Instalação
1. Instale Minecraft Forge 1.8.9 (11.15.1.2318).
2. Coloque `MuscleMemoryTrainer-1.8.9.jar` em `.minecraft/mods/`. Não precisa instalar nada no servidor.
3. Em jogo, abra o menu com **Shift direito** (configurável em Controles > Muscle Memory Trainer) ou `/mmt`.

## Como compilar pelo GitHub (sem instalar nada)
1. Crie um repositório no GitHub e envie todo o conteúdo desta pasta (incluindo `.github/`).
2. Abra a aba **Actions** > workflow **Build Muscle Memory Trainer** (roda sozinho a cada push; ou use *Run workflow*).
3. Ao terminar, baixe o Artifact **MuscleMemoryTrainer-1.8.9** (contém `MuscleMemoryTrainer-1.8.9.jar`).
4. Para publicar um Release: `git tag v1.0.0 && git push --tags` (o workflow anexa o JAR ao Release).

O workflow usa Java 8, Gradle 2.14.1 (compatível com ForgeGradle 2.1), `gradle setupCIWorkspace` e
`gradle build -x test`. Nenhum teste é criado ou executado.

## Módulos
- **Movement Memory**: W-Tap, S-Tap, A/D Strafing, W+A, W+D, Direction Switching, Sprint Control, Distance Control.
- **Aim Memory**: alvos estáticos, móveis, aleatórios, rastreamento, mudanças de direção, precisão, troca de alvos, horizontal e vertical (esferas virtuais desenhadas no cliente; não altera a sensibilidade).
- **Soup Memory**: troca espada/sopa, uso de sopa, sequência de 3 sopas, recuperação de vida (vida **simulada** só no treino), **recraft manual** (observa pegar, arrastar/colocar, retirar resultado) e organização de inventário.
- **Combat Memory**: ataque + strafe, troca de direção, controle de sprint (W-tap após o golpe), aproximação/afastamento, mira + movimentação, sequências (boneco virtual local).
- **Reflex Training**: estímulo visual, alternância de comandos, direções, atenção (GO/STOP), alvo relâmpago. Reação (primeira resposta física) e precisão são medidas separadamente.
- **Training Mode**: escolha módulo, exercício, dificuldade (5 níveis, manual), repetições, duração, objetivo e tipo (repetições / tempo / livre). Iniciar, pausar, encerrar.
- **Match Mode**: observação passiva em singleplayer/multiplayer (cliques, CPS, mira no alvo, taps, strafes, trocas de slot, sopas, inventário, vida própria). O que o cliente não vê aparece como "indisponível".

## Teclas e comandos
Teclas (todas reconfiguráveis): abrir menu (RShift), pausar (Home), encerrar (End), ativar/desativar menu, ativar/desativar HUD, Match Mode, repetir último.
Comandos: `/mmt menu [on|off]`, `/mmt hud [on|off]`, `/mmt pause`, `/mmt stop`, `/mmt repeat`, `/mmt match`.

Menu e HUD são independentes: desativar qualquer um não interrompe o treinador. Os avisos/estímulos do exercício
(ex.: "CLIQUE!") continuam aparecendo no centro da tela mesmo com o HUD desligado, pois fazem parte do treino.

## Métricas (0-100 salvo indicação)
- **Accuracy**: acertos / (acertos + erros de clique) x 100. Rastreio: % do tempo com a mira no alvo. Match: cliques com alvo na mira / cliques.
- **Reaction Time (ms)**: tempo do estímulo à primeira resposta física (ou do sinal ao primeiro passo correto).
- **Consistency**: 100 - (desvio padrão / média) x 100 das reações ou intervalos (mín. 3 amostras).
- **Movement Control**: passos corretos / (passos corretos + entradas erradas). Distância: % do tempo na faixa.
- **Aim Stability**: cliques: 100 com a mira parada no clique, 0 com >= 3° por frame; rastreio: 100 com erro angular médio 0°, 0 com >= 6°.
- **Input Timing**: % de passos dentro da janela de tempo da dificuldade.
- **Recraft Performance**: 100 com <= 2 s por recraft, 0 com >= 8 s, menos 10 por erro médio.
- **Combat Execution**: golpes que cumpriram a condição do exercício / golpes no alvo. Match: % dos golpes no alvo feitos em movimento.
Métricas que não puderem ser calculadas com confiança não são gravadas e aparecem como "indisponível".

## Dados locais (`.minecraft/config/musclememorytrainer/`)
`settings.json`, `statistics.json`, `history/sessions.json`, `history/records.json`, `backups/` (backup automático ao iniciar,
manual e restauração no menu Statistics), `export/` (exportar; para importar coloque `import.json` nessa pasta).
Arquivos corrompidos são movidos para `.corrupt-*` e recuperados do último backup. Nenhuma conexão externa.

## Estrutura
`com.musclememory`: `proxy`, `events`, `input`, `training` (`movement`, `aim`, `soup`, `combat`, `reflex`), `analysis`,
`statistics`, `sessions`, `gui`, `hud`, `config`, `storage`, `utils`.
