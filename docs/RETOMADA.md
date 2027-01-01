# Retomada do BigBangMachines

**Ponto de partida em 01/01/2027.** Existe uma beta funcional para Fabric 1.21.1. O próximo trabalho recomendado é [E01 · recuperação de Pokémon](EVOLUCAO.md). Não há evidência de implantação na rede. O [plano inicial](PLANO.md) guarda as decisões de produto e o [plano de evolução](EVOLUCAO.md) separa as propostas futuras.

## Qual versão está onde

| Referência | Situação nesta data |
|---|---|
| [Repositório público](https://github.com/BigBangcraft-server/BigBangMachines) | Branch `main`. Base validada `99a37d0`. Registro da submissão e ícone em `32801c0` |
| `bigbangmachines-0.1.0-dev.jar` | Beta para cliente e servidor. SHA-256 `54884e45e23fd9a614600ace1e8c47b7bc843f4575f0361ab18bedd67dd7874d` |
| [CurseForge](https://www.curseforge.com/minecraft/mc-mods/bigbangmachines) | Projeto 1927699, arquivo 10803152 enviado com publicação automática após aprovação. Última consulta em 01/01/2027, ainda em análise. O link pode estar indisponível durante a moderação |
| Rede de jogo | Homologação com o pack completo pendente. A publicação do arquivo e a ativação no servidor são operações independentes |

Na retomada, verificar o estado do arquivo existente antes de considerar outro envio. Se aprovado, conferir a página pública, a versão Fabric, as dependências e o SHA-256 do download. Se houver ressalvas da moderação, registrar o motivo e tratar a submissão existente. Atualizar o [histórico](../CHANGELOG.md) e o [README](../README.md) com o que foi observado.

## O que o jogador já encontra

São 32 blocos, 34 itens, 39 receitas de bancada e 93 industriais. Há cinco geradores, 19 máquinas de processamento e serviço, sete blocos de infraestrutura passiva e um controlador avançado. A [primeira fábrica](GUIA.md) ensina a ligar a linha. O [catálogo](RECEITAS.md) contém as receitas e os combustíveis. Para versões das dependências, configuração e limites, consultar [operação](SERVIDOR.md).

| Decisão a manter | Consequência para a próxima mudança |
|---|---|
| Um operador por máquina ativa, inclusive gerador e controlador | Tipo primário ou secundário basta. Nível, IVs e habilidade afetam o desempenho, amizade reduz desgaste. O cliente desenha o parceiro e o servidor mantém a custódia |
| Disposição manual | Padrões de 8, 4 e 2 horas de atividade leve, moderada e pesada. Gasto por trabalho efetivo. Espera não recupera. Tubos podem transportar ingredientes, nunca alimentar o parceiro |
| Acesso por FTB Chunks e Teams | Área livre permite intervenção de qualquer jogador. Retirada e perda de acesso devolvem ao PC do depositante. PC cheio gera pendência e libera a máquina. Seguir o [protocolo de custódia](CUSTODIA.md) |
| Máquina imune a explosões e transportável | Preservar conteúdo industrial na quebra. O parceiro segue o fluxo de devolução, sem transferência de propriedade |
| Simulação por chunk em processamento | Sem forçar carregamento ou compensar tempo ausente. Regras no servidor em `config/bigbangmachines/config.toml`, com `/bigbangmachines reload` de nível 2 |
| Gerador requer parceiro e insumo | Demanda efetiva determina consumo. Sem influência ambiental. Hidráulico usa água e desgaste pesado. Bomba requer energia, parceiro e fonte 2 × 2 |
| Tubos próprios e baús | Sentido automático com ajuste por chave. Distribuição equilibrada e uma prioridade por máquina, modo proporcional ou absoluto. Manter os limites de proteção entre áreas |
| Controle opcional | Contar apenas estoques selecionados, iniciar no mínimo e parar no máximo. Falta de estoque acessível pausa só a meta afetada. Sem controlador ativo, suspender metas e manter infraestrutura básica. Avisos no painel, histórico de 1 h e 24 h |
| Ferro, ouro e cobre brutos | Triturador entrega 3 pós por 2 brutos. Purificador e triturador entregam 2 por 1. Nenhum módulo eleva o teto de 2× |

## Onde trabalhar

Os nomes a seguir se referem ao [pacote principal](../src/main/java/com/bigbangcraft/machines). Comece pela linha correspondente à tarefa.

| Assunto | Entradas no código | Testes a consultar |
|---|---|---|
| Inicialização e parâmetros | `Machines`, `Kind`, `Parts`, `Rules` e [TOML padrão](../src/main/resources/bigbangmachines.toml) | `registry` e `recipes` |
| E01 · Depósito e devolução | [Workers](../src/main/java/com/bigbangcraft/machines/Workers.java) em `assign`, `release` e `review`, com `Access` e `Plant` | `custody`, `pending`, `withdrawalByVisitor` e `claims` |
| E02 · Transporte | `MachineBlock`, `Plant` e `Shipments` | `receipt` e `blastAndBreak` |
| E03 · Chunks e controle | `Grid`, `Access`, `Control`, `Progress` e `ConsoleMenu` | `controller`, `claims`, `stockLoss` e `window` |
| E04 · Energia e rotas | `Grid.sweep`, `Dispatch` e `Operations` | `scale`, `idleAndPower`, `filters`, `closedLoop` e [DispatchTest](../src/test/java/com/bigbangcraft/machines/DispatchTest.java) |
| E05 · Seleção e salvamento | `Book`, `Operations.prepare`, `Plant`, `Rules` e `ConsoleMenu` | `recipes` e `advancedLine`, mais mundo de migração a criar |
| E06 · Interface | `ConsoleMenu` no servidor, `FactoryClient`, `ConsoleScreen` e `WorkerRenderer` no cliente | [Showroom](../src/qa/java/com/bigbangcraft/machines/Showroom.java) e [capturas](imagens) |
| E07 e E08 · Conteúdo | `Book`, `Kind`, `Parts`, `Rules` e [gerador de recursos](../tools/art.py) | [FactoryTests](../src/qa/java/com/bigbangcraft/machines/FactoryTests.java) gera o catálogo na suíte |

## O que foi medido e o que falta

- A [validação anterior](VALIDACAO.md) registrou build limpo, seis testes unitários, [20 GameTests](evidencias/gametest.xml), as 93 receitas e dois processos gráficos consecutivos sobre o mesmo mundo. São evidências da beta. Conferir o commit atual antes de reutilizá-las.
- O cliente integrado reabriu após encerramento normal. `pending` cobre PC cheio e substituição sem reinício. Falta combinar os dois e exercitar interrupções abruptas. Dois processos sucessivos não testam dois clientes simultâneos.
- `stockLoss` retirou a referência ao estoque. Falta descarregar fisicamente o chunk. A média de 0,102 ms por varredura em 64 nós ociosos não mede o custo do servidor em produção.

## Roteiro da próxima sessão

1. Ler as instruções do ambiente e conferir branch, alterações locais e diferenças desde `32801c0`. Preservar trabalho em andamento. Usar Java 21 e conferir `BBM_MODS` conforme o [build](../build.gradle).
2. Se a tarefa for E01, começar com o caminho de encerramento normal e as duas reaberturas. Estender o [coordenador de QA](../tools/lab.py) para a variante de interrupção controlada somente em laboratório descartável. Não executar em um mundo real.
3. Para cada caso, registrar commit, versões, cenário inicial, marcador alcançado, estado antes e depois, resultado e localização da evidência sanitizada. Tratar um cenário sem a pré-condição como teste inválido. Manter os artefatos de QA separados do JAR de distribuição.
4. Antes de concluir, documentar falhas reproduzidas, limites e próximo item do [plano](EVOLUCAO.md). Se houver alteração funcional, atualizar histórico, guia afetado e validação. Em caso de regressão, preservar evidência e restaurar mundo, dados Cobblemon, configuração e mods do mesmo backup.

### Texto para iniciar uma sessão de implementação

> Retome BigBangMachines pela documentação em docs/RETOMADA.md e docs/EVOLUCAO.md. Confira o estado atual e comece por E01. Primeiro reproduza PC cheio, retirada por visitante, substituição do operador e duas reaberturas com contagem por UUID. Depois cubra interrupções controladas e registre casos ambíguos. Preserve as regras do plano original. Separe a evidência de teste de qualquer correção. Não instale em produção nem envie uma nova versão nesta etapa.
