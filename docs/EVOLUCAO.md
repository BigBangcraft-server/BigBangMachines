# Evolução do BigBangMachines

Proposta de 01/01/2027 para a beta `0.1.0-dev`. Os itens abaixo estão em aberto. O [guia](GUIA.md) descreve o que já existe e a [retomada](RETOMADA.md) indica onde começar a trabalhar.

**Recomendação** — antes de aumentar o catálogo, provar que um treinador pode confiar o parceiro à fábrica, sair do servidor e recuperá-lo mesmo após uma interrupção. Em seguida, fazer o jogador entender por que a linha parou e quanto custa mantê-la funcionando. A primeira expansão sugerida aproveita materiais comuns para produzir blocos de construção.

## Ordem de trabalho

| Etapa | Pergunta que precisa de resposta | Dependências | Entrega verificável |
|---|---|---|---|
| E01 · Custódia | Onde ficou cada Pokémon após uma interrupção? | Beta reproduzível | Matriz de recuperação por UUID e testes repetíveis |
| E02 · Transporte | A máquina recolocada conserva exatamente uma carga? | Laboratório de E01 | Inventário conferido em dois reinícios |
| E03 · Mundo compartilhado | Quem pode operar quando a equipe ou o chunk muda? | E01 e E02 | Servidor dedicado com dois jogadores e evidência de chunks |
| E04 · Rede | Qual o custo e a divisão de energia sob carga? | Ambiente de E03 | Medidas comparáveis e balanço por ramal |
| E05 · Atualização | Uma fábrica antiga consegue retomar a receita correta? | Cópia de mundo da beta | Migração testada e restauração ensaiada |
| E06 · Painéis | O jogador consegue diagnosticar e corrigir uma parada? | E05 para seleção por receita | Fluxos completos em PT-BR e inglês |
| E07 · Economia | Qual o custo real de um lote? | E04 e E06 | Planilha de referência e configurações reproduzíveis |
| E08 · Construção | A nova linha tem uso além de completar o catálogo? | E05 a E07 | Uma máquina e dois produtos testados do início ao fim |

E01 a E05 formam a proposta de homologação antes de ativar na rede. E05 pode começar assim que existir uma cópia de teste da beta. Cada etapa deve separar reprodução, correção quando necessária e validação. As hipóteses abaixo ainda precisam de teste. Não há prazo ou número de versão reservado.

## E01 a E03 · Patrimônio do treinador

### E01 · Começar pela devolução com o PC cheio

1. Criar um treinador de teste, registrar o UUID de um Pokémon presente na equipe e preencher de fato o PC. Confirmar que a tentativa de guardar mais um falha.
2. Depositar esse parceiro, solicitar a retirada por um visitante em terreno público e preencher a vaga da máquina com outro parceiro. Conferir os dois UUIDs, os donos e a pendência antes de reiniciar.
3. Reabrir sem vaga, liberar uma posição no PC do primeiro treinador e aguardar a devolução. Reabrir de novo. Conferir equipe, PC de ambos, vínculo da máquina e diário do servidor.
4. Em cópias descartáveis independentes, repetir interrompendo o processo durante depósito e devolução. Usar marcadores exclusivos de QA para saber qual etapa foi alcançada. Incluir dono desconectado e atualização da permissão durante a espera.

**Aceite.** Exatamente um destino utilizável por identidade. O primeiro volta uma única vez ao PC correto, o segundo permanece trabalhando e o visitante não recebe nenhum deles. Um registro de intenção sozinho não comprova a saída da equipe. Se as fontes divergirem, preservar evidência e bloquear nova entrega até revisão. Medir casos em revisão separadamente das recuperações automáticas. Uma perda, duplicação ou transferência ao treinador errado impede a liberação.

### E02 · Quebra, mudança de posição e retomada

Usar carga conhecida com componentes de item, módulo, água, energia, progresso, direção de conexão e meta de estoque. Registrar valores antes da quebra e após recolocação e reinício. Conferir a devolução do trabalhador separadamente. Exercitar recibo válido, usado, sem carga, mudança de dimensão e reinício durante o transporte.

**Aceite.** A carga existe uma vez, seja recuperável no mundo de origem, seja na máquina restaurada. Um recibo usado não rende outra carga. O jogo distingue uma máquina nova de uma restauração que exige revisão. Endereços antigos não dão acesso à rede anterior. Se for necessária uma mudança de formato, ensaiar a leitura do formato da beta e documentar a recuperação antes de gravar o novo.

### E03 · Servidor dedicado, FTB e chunks reais

| Ensaio | Evidência exigida |
|---|---|
| Dois jogadores abrem a mesma máquina e disputam a última vaga | Uma única operação aceita, os dois painéis convergem e os inventários fecham |
| Área livre passa a protegida, membro sai da equipe ou permissão é revogada com tela aberta | Nova interação revalidada no servidor, recolhimento ao dono mesmo offline e rede sem tráfego entre áreas incompatíveis |
| Descarregar fisicamente o chunk de um de dois baús monitorados | Registrar o estado do chunk. Só a meta dependente pausa. Ao recarregar, contar novamente sem produzir retroativamente |
| Parar entre mínimo e máximo, salvar e reabrir | Preservar tanto o estado de reposição quanto o de espera com a mesma quantidade intermediária |
| Desligar o controlador, esgotar seu parceiro e testar uma rede com dois controladores | Linha básica continua, metas param sem controle ativo, seleção previsível e desgaste só com função efetiva |

Desenhar a fábrica na fronteira de chunks, mantendo as máquinas em processamento e os baús em chunks distintos. Afastar jogadores do baú de teste e confirmar que não há carregamento forçado. Retirar o endereço da lista do painel testa outro cenário.

## E04 e E05 · Escala e compatibilidade

**E04.** Comparar o mesmo mundo sem atividade, com 64 nós ociosos, com linhas ativas perto dos limites configurados e com várias redes concorrentes. Incluir um gerador atendendo dois ramais, baterias quase cheias, muitas metas sobre o mesmo baú e entradas em ordens diferentes. Executar três rodadas por cenário com aquecimento, duração e hardware registrados. Medir p50, p95 e p99 do tempo por tick e por varredura, filas, nós processados e lotes por minuto. A [medição da beta](VALIDACAO.md) cobre uma rede ociosa.

- Conciliar energia gerada e descarregada com consumo e armazenamento. Consumo de combustível e disposição acompanha a entrega. Verificar capacidade ociosa com demanda alcançável em outro ramal.
- Comparar prioridades proporcional e absoluta sob escassez e sobra. Na mesma prioridade, alternar lotes indivisíveis. Medir espera máxima e repetir invertendo a ordem de construção.
- Conferir o orçamento por mundo na fronteira entre varreduras e o avanço de todas as redes. Se o custo vier da contagem de estoque, testar uma leitura compartilhada por varredura e invalidar após movimentação, troca de acesso ou descarga.
- Como meta inicial de homologação, manter p95 do tick abaixo de 50 ms no cenário representativo. Se o pack ocioso já exceder isso, registrar o custo incremental antes de atribuir a causa. Publicar medições junto do cenário.

**E05.** Dar a cada receita um identificador estável que distinga também caminhos com o mesmo produto. Hoje a posição na lista participa da escolha e do progresso. Salvar uma máquina com receita fixa, outra automática e uma controlada. Reordenar os metais na configuração, recarregar e depois desabilitar uma receita. Testar também um arquivo inválido.

**Aceite.** Reordenar mantém a escolha e o progresso compatíveis. Uma receita removida pausa com explicação e preserva materiais. Não inferir outra receita pelo produto quando houver ambiguidade. Configuração inválida mantém as regras válidas anteriores. Documentar o formato, testar leitura de mundo e recibo antigos, repetir a migração e ensaiar retorno ao backup completo.

## E06 · Uma fábrica que explica suas paradas

Começar com o triturador. Mostrar a causa da parada, o valor atual, o necessário e a ação possível. Um exemplo de mensagem é “Falta 1 ferro bruto para completar o lote de 2”. No modo automático com várias receitas possíveis, abrir a lista de alternativas em vez de afirmar que falta um ingrediente específico.

1. Trocar a seleção cíclica por busca de insumo ou produto, mantendo o modo automático. Comparar lote, água, potência e tempo com os modificadores atuais. Mostrar os tipos aceitos antes do depósito.
2. No controlador, abrir o detalhe da meta, com estoque observado, mínimo, máximo, motivo da pausa e produção em 1 h e 24 h. Distinguir estoque desconhecido de zero. Prever duração da disposição em tempo efetivo e sinalizar estimativas. Manter alertas no painel.
3. Usar chaves de tradução no cliente e códigos de estado no servidor. Cobrir também os textos gerados pela ferramenta de arte. Associar ícone e texto à cor. Mostrar atividade no modelo apenas quando o servidor indicar trabalho.

**Aceite.** Um jogador sem comandos monta a linha, corrige saída cheia e falta de energia, troca a receita e identifica uma meta suspensa. Validar dois idiomas, escalas de GUI pequena e grande, duas telas simultâneas e mudança de permissão. Guardar capturas. Busca e prévia não consomem recursos nem autorizam ações.

## E07 · Medir antes de ajustar

Usar os mesmos operadores e a mesma configuração. Comparar lotes de tamanho equivalente pelo total de matéria-prima inicial. Registrar material inicial e final, água, energia, duração, disposição e custo de reposição manual. Separar partidas com reservatórios cheios do regime contínuo. Medir tempo até o primeiro lote e visitas do treinador por hora de fábrica ativa.

| Linha | Comparação | Limite de projeto |
|---|---|---|
| Minérios | 20 brutos direto ou com purificação, por metal | 30 pós na rota simples e 40 na completa. Módulos não multiplicam rendimento |
| Energia | Quatro cargas básicas equivalentes e combustível industrial, com demanda parcial e total | Comparar custo de fabricação, duração e pico. Sem consumo ocioso com baterias cheias |
| Água | Balde inicial, bomba sobre 2 × 2 e gerador hidráulico em circuito | Contar a energia da bomba e o desgaste dos dois parceiros. Sem dependência de clima |
| Agricultura | Berries, extrato, ração e compostagem | Comparar disposição recuperada por cultivo, sem alimentar via tubos |
| Cobblemon | Pokébolas, poções e vitaminas frente às receitas do pack | Conferir custos raros, saídas recicláveis e ciclos de ganho ilimitado antes de habilitar ajustes |

Fazer uma alteração de configuração por rodada, com cópia dos valores anteriores. Se uma rota dominar todas as outras, ajustar custo ou tempo e repetir a comparação. Conservar os padrões atuais até haver dados.

## E08 · Primeira expansão recomendada

**Oficina de cerâmica.** Usar o tijolo já produzido pela fornalha elétrica e abrir uma linha de decoração para jogadores que constroem cidades e ginásios. A proposta usa a infraestrutura atual e não altera a economia de combate.

| Parâmetro para protótipo | Valor inicial proposto |
|---|---|
| Operador | Terra ou Fogo, intensidade moderada |
| Potência e tempo | 16 unidades por tick durante 100 ticks por lote |
| Lote simples | 4 tijolos e 250 unidades de água → 4 ladrilhos industriais |
| Lote colorido | 4 ladrilhos e 1 corante azul → 4 ladrilhos azuis |
| Logística | Baú de tijolos, tubo de itens, duto de água, cabo, baú de saída e meta opcional |
| Identidade visual | Prensa com molde de cobre, bandeja de peças e indicador de queima. As duas variantes de piso devem combinar entre si |

**Aceite.** Construir a linha desde a argila, operar com tipo secundário, interromper por falta de água, encher a saída, salvar e retomar sem custo duplo. Conferir quebra e coleta dos pisos, tradução, receitas, configuração, imagens e catálogo gerado. Os pisos não voltam a produzir tijolos ou corantes. Validar o preço dos quatro ladrilhos frente a um bloco de tijolos comum antes de adotar o rendimento.

### Alternativas para depois do primeiro protótipo

| Ideia | O que o jogador ganha | Primeiro teste e risco |
|---|---|---|
| Desidratador de colheitas, Fogo ou Voador | Transformar algas em algas secas em lotes para construção e cozinha | Comparar energia com a fornalha e revisar o retorno como combustível |
| Misturadora de ração, Normal ou Planta | Usar outra combinação de colheitas para preparar a ração existente | Testar trigo, cenoura e extrato contra o custo da rota atual. O treinador continua alimentando à mão |
| Lapidadora, Rocha ou Gelo | Transformar vidro e ametista em luminárias de fábrica | Testar uma cor, propagação de luz e custo. Sem converter decoração em gemas |
| Bancada de projetos, Aço ou Psíquico | Copiar a configuração de uma linha para outra do mesmo tipo | Prévia antes de aplicar. Revalidar permissões e excluir itens, parceiros, recibos e endereços de baús |
| Consulta opcional de receitas no cliente | Descobrir usos de um insumo sem percorrer cada máquina | Escolher a integração conforme o pack. Validar cliente sem o complemento e receitas desativadas pelo servidor |

Escolher a próxima expansão pelo problema observado no teste com jogadores. Se a dificuldade for descobrir receitas, antecipar a consulta. Se for custo de alimentação, revisar primeiro E07. Manter o escopo em Fabric 1.21.1 e submeter mudanças de regras do [plano original](PLANO.md) a uma decisão explícita.
