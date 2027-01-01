# Operação do servidor

## Dependências de referência

| Componente | Versão de laboratório |
|---|---|
| Minecraft e Java | 1.21.1 e 21 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.116.19+1.21.1 |
| Fabric Language Kotlin | 1.14.4+kotlin.2.5.0 |
| Cobblemon Fabric | 1.8.4+1.21.1 |
| Architectury Fabric | 13.0.12 |
| FTB Library, Teams e Chunks Fabric | 2101.1.41, 2101.1.12 e 2101.1.25 |

Verifique o manifesto do pack antes de instalar. Com cliente e servidor parados, inclua o JAR remapeado em ambos os lados e reinicie. O primeiro início cria [config/bigbangmachines/config.toml](../src/main/resources/bigbangmachines.toml). Edite o arquivo no servidor. O comando `/bigbangmachines reload` exige permissão 2 e só substitui as regras se a leitura e validação terminarem.

## Ajustes

- `stamina` contém a duração em segundos por intensidade. Uma seção `machines.<id>` aceita `types`, `tier`, `seconds` e `power`. Duração individual prevalece. A mudança de tipos pode recolher trabalhadores incompatíveis.
- `food.items` associa cada item ao percentual recuperado. `bonus` configura nível, amizade, IV, habilidades e teto.
- `fuels` usa recurso, quantidade, duração em ticks e potência em porcentagem. Os lotes avançados usam quatro unidades básicas, rendem 25% mais potência e duram 20% mais que quatro lotes básicos equivalentes.
- `recipes.metals` restringe a multiplicação a um subconjunto de iron, gold e copper. Para alterar o tempo de uma família, defina por exemplo `crusher_ticks = 100` dentro de `[recipes]`.
- `network` regula o período, os limites de nós e máquinas, o orçamento por mundo, o alcance do controlador e a vazão por linha. `energy` e `water` definem reservas, vazão da bomba e irrigação.
- O módulo de velocidade acrescenta 25 pontos percentuais à velocidade. O de economia reduz consumo em 20% ou prolonga a carga do gerador em 20%. O de capacidade duplica os reservatórios internos. As melhorias não aumentam o rendimento dos metais.

## Limites e segurança

A simulação usa o thread do servidor, sem entidades de trabalho nele. O cliente exibe o parceiro a até 28 blocos. A rede usa apenas chunks em processamento. Não há produção retroativa. Os limites iniciais são 192 nós, 64 máquinas por rede, 4.096 nós por varredura por mundo e um ciclo a cada dez ticks. A busca de itens considera até 32 pilhas candidatas por linha e alterna as origens. O controlador alcança 48 blocos e permite até 32 inventários por meta.

A autorização vem de FTB Chunks e FTB Teams. Tubos não atravessam limites entre a área pública e uma equipe ou entre equipes distintas. Baús com chave ou loot pendente ficam fora da automação. A rede básica não exige trabalhador. O controlador tem precedência determinística pela posição quando há mais de um.

Antes de atualizar ou remover, pare entradas, devolva todos os trabalhadores, verifique pendências e esvazie as máquinas e itens de transporte. Faça backup consistente do mundo, dados Cobblemon e configurações. Para reversão, restaure o conjunto da mesma data e os JARs correspondentes. Consulte [custódia](CUSTODIA.md) antes de resolver qualquer divergência.
