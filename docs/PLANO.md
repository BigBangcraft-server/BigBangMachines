# BigBangMachines · especificação de produto

No BigBangMachines, os jogadores do servidor Cobblemon montarão fábricas em que os Pokémon geram energia e operam as máquinas.

# Escopo inicial

- A primeira versão será exclusiva para Minecraft 1.21.1 com Fabric.

- Os jogadores poderão automatizar o processamento de recursos.

- **Funcionamento por chunk.** A máquina pode trabalhar enquanto o servidor estiver processando o chunk onde ela está, mesmo que o proprietário esteja longe ou offline. Ao descarregar o chunk, a máquina pausa e preserva o progresso e a disposição. Quando o processamento volta, ela retoma do ponto em que parou, sem simular o tempo ausente. O mod não força o carregamento da área.

- **Geração de energia.** Cada um dos cinco geradores exige um Pokémon compatível com disposição e consome um recurso adicional para gerar energia. A alimentação manual recupera a disposição do Pokémon. O insumo do gerador tem outra função e não alimenta o trabalhador.

- **Um Pokémon por máquina.** Cada máquina, inclusive o gerador, tem uma vaga exclusiva para um Pokémon compatível. O mesmo Pokémon só pode trabalhar em uma máquina por vez. Sem operador, a máquina fica parada mesmo que tenha energia.

- **Compatibilidade por tipo.** Basta que o tipo primário ou secundário do Pokémon esteja entre os tipos aceitos pela máquina. A regra também vale para geradores e para o controlador avançado. Outras características influenciam o desempenho e não concedem acesso a máquinas de tipos incompatíveis.

- **Desempenho do trabalhador.** Nível, amizade, IVs (valores individuais) e habilidade do Pokémon influenciam o desempenho. Dois Pokémon compatíveis com a mesma máquina podem ter rendimentos diferentes.

- **Duração por máquina.** Com 100% de disposição, a duração base é de 8 horas para trabalho leve, 4 horas para moderado e 2 horas para pesado. São os padrões do servidor antes dos modificadores do trabalhador.

- **Desgaste somente durante o trabalho efetivo.** O Pokémon gasta disposição enquanto a máquina avança na produção. Falta de insumos ou energia, saída bloqueada e ausência de demanda interrompem o desgaste. A espera também não recupera disposição.

- **Alimentação obrigatória.** Quando a disposição chega a zero, o Pokémon para de trabalhar e só volta após receber alimento. O descanso por si só não recupera a disposição. Essa regra também vale para o gerador e o controlador avançado.

- **Alimentação exclusivamente manual.** O jogador precisa ir até cada máquina e alimentar ali o Pokémon que trabalha nela. A máquina não consome comida de uma reserva automaticamente. Tubos, funis, alimentadores e o controlador não podem alimentar os trabalhadores. O transporte de ingredientes para receitas continua permitido.

- **Depósito na máquina.** O jogador escolhe um Pokémon da equipe e o deposita na máquina. Ele libera a vaga na equipe e fica indisponível para batalhas e trocas até ser retirado. O treinador pode sair para explorar.

- **Trabalho visível.** O cliente mostra o Pokémon ao lado da máquina com uma animação de trabalho. O servidor controla o depósito e a produção sem manter uma entidade ativa para cada trabalhador.

**Exemplo de funcionamento**

Para manter um gerador e duas fornalhas em funcionamento ao mesmo tempo, o jogador precisa de três Pokémon. Se retirar o operador de uma fornalha, a outra pode continuar trabalhando enquanto receber energia. As fornalhas são um exemplo de máquina em discussão.

Se a fornalha aceitar Fogo e o gerador eólico aceitar Voador, um Charizard poderá operar qualquer um deles. Para ligar os dois ao mesmo tempo, o jogador precisará de outro Pokémon compatível com uma das máquinas.

## Quando o trabalho conta

- **Produção.** Uma fornalha com duração base de 4 horas que trabalha por 1 hora e aguarda materiais por 7 horas consome 25% da disposição, sem modificadores.

- **Geração proporcional à demanda.** O gerador desconta combustível e disposição do Pokémon na proporção da potência efetivamente entregue às máquinas e às baterias em relação à potência máxima disponível. Quando as máquinas param e as baterias estão cheias, ambos os consumos param. O combustível restante fica disponível para a retomada.

- **Controle da rede.** O controlador ocioso não gasta disposição. A proposta é contar apenas o tempo em que ele executa uma função avançada, sem cobrar pela simples espera de uma alteração na rede.

# Acesso às máquinas

- **Área protegida.** O servidor verifica a permissão de interação com blocos do FTB Chunks na posição da máquina, conforme as regras da equipe no FTB Teams. A abertura da interface segue essa permissão.

- **Área sem proteção.** Qualquer jogador pode abrir e configurar a máquina, movimentar itens, alimentar o trabalhador, retirá-lo e depositar um Pokémon próprio na vaga livre.

- **Destino do Pokémon.** Toda retirada devolve o Pokémon ao PC do treinador que o depositou, inclusive quando outra pessoa solicita a retirada. Quem colocou a máquina ou controla o terreno não adquire o Pokémon.

- **Devolução pendente.** Se o PC do dono estiver cheio, o servidor guarda o Pokémon para o treinador que o depositou e libera a vaga da máquina. Assim que houver espaço, o servidor entrega o Pokémon uma única vez ao PC do dono. A pendência deve sobreviver a reinícios e à remoção ou reutilização da máquina.

- **Recolhimento automático por perda de acesso.** Quando o treinador perde a permissão de interagir com a máquina pelas regras do FTB Chunks e do FTB Teams, o servidor encerra o trabalho e devolve o Pokémon ao PC dele, sem exigir comando ou visita. Se o PC estiver cheio, vale a regra de devolução pendente.

- **Acesso mantido.** Sair da equipe só dispara o recolhimento se o treinador realmente perder a permissão. Desconectar, descarregar o chunk ou remover a proteção e tornar o terreno público não são motivos para recolher o Pokémon.

**Exemplo.** Bruno retira o Pokémon de Ana de uma máquina em área sem proteção. Como o PC dela está cheio, a devolução fica pendente. Bruno já pode colocar seu próprio trabalhador. Quando Ana libera espaço, ela recebe seu Pokémon no PC e o trabalhador de Bruno permanece na máquina.


## Desmontagem e transporte

- **Imunidade a explosões.** Dentro e fora das áreas protegidas, explosões de TNT, Creepers e outras fontes deixam a máquina no lugar com o conteúdo, o progresso e o trabalhador preservados. A explosão não gera um item da máquina nem aciona a devolução do Pokémon.

- **Quebra pelo jogador.** Quem tiver permissão para quebrar o bloco pode desmontar a máquina com qualquer ferramenta adequada, mesmo com um Pokémon trabalhando. A máquina cai como um único item que preserva inventário, líquidos, energia, melhorias, configurações e progresso da receita. O conteúdo não cai separadamente.

- **Devolução do trabalhador.** Ao desmontar a máquina, o Pokémon volta ao PC do treinador que o depositou, com a disposição preservada. Se o PC estiver cheio, a devolução fica pendente. O item da máquina não transporta o Pokémon.

- **Reinstalação.** A produção fica pausada durante o transporte. Ao recolocar a máquina, valem as permissões do novo local. A receita continua do ponto salvo quando houver um trabalhador compatível e os recursos necessários, sem consumir os mesmos ingredientes duas vezes.

# Configuração do servidor

**Um único arquivo no servidor** reúne os parâmetros de balanceamento. O servidor aplica os valores e informa ao cliente os dados necessários para exibir o desempenho e a disposição. O jogador não precisa editar arquivos locais para acompanhar mudanças de balanceamento.

- **Disposição.** O administrador pode alterar a duração de cada faixa, a intensidade atribuída a cada máquina e a duração individual de uma máquina.

- **Trabalhadores e alimentação.** O arquivo permite ajustar os efeitos e limites de nível, amizade, IVs e habilidades, os alimentos aceitos e a recuperação por alimento. A alimentação continua manual.

- **Geradores.** O administrador pode ajustar os insumos aceitos, a potência e a duração de cada combustível em cada gerador.

**Exemplo proposto de prioridade.** Se a faixa pesada durar 2 horas e a prensa tiver duração própria de 3 horas, a prensa usa 3 horas. Ao remover o ajuste individual, ela volta a seguir a faixa pesada.

# Famílias da primeira versão

A primeira versão incluirá as cinco famílias. O catálogo proposto soma 32 máquinas e componentes, incluindo 24 máquinas de geração, captação e produção, 7 componentes passivos e 1 controlador avançado.

- **Energia.** Geradores elétrico, térmico, hidráulico, eólico e biológico.

- **Processamento industrial.** Bomba hidráulica, triturador, fornalha elétrica, prensa hidráulica, purificador de minérios, montadora de itens, compactadora, compressor industrial e refinaria.

- **Agricultura.** Estufa, cultivadora de Apricorns, extratora de berries, irrigador e composteira industrial.

- **Indústria Pokémon.** Moldadora de Apricorns, montadora de Pokébolas, laboratório químico, sintetizador de vitaminas e recicladora.

- **Infraestrutura.** A rede básica funciona sem controlador. Cabos de energia, tubos de itens e de líquidos, baterias, tanques, baús industriais e filtros funcionam sem Pokémon.

## Processamento de minérios

**Rendimento máximo de 2×.** A cadeia inteira pode produzir no máximo o dobro do que a fundição direta renderia com a mesma quantidade de minério bruto. O limite considera todas as etapas, melhorias e bônus do trabalhador em conjunto.

- **Trituração simples (1,5×).** A trituração seguida de fundição rende 96 barras para 64 unidades de ferro bruto.

- **Purificação e trituração (2×).** Purificar o minério com água antes de triturar e fundir rende 128 barras para as mesmas 64 unidades. O multiplicador de 2× já inclui a trituração.

**Proposta para lotes inteiros.** O triturador recebe duas unidades brutas e entrega três pós, sem sorteio. Se receber cinco unidades, produz seis pós e guarda a quinta até chegar outra do mesmo material. A unidade em espera não consome energia nem disposição. Na linha avançada, cada unidade purificada pode render dois pós.

## Transporte de ingredientes e produtos

**Conexões das máquinas.** A entrada automática de ingredientes e a retirada automática de produtos exigem tubos do BigBangMachines. Funis e sistemas de outros mods não inserem nem extraem diretamente das máquinas. A interação manual continua disponível.

**Sentido dos tubos.** Ao conectar um tubo a uma máquina, o mod identifica automaticamente as entradas e saídas. O jogador pode ajustar o sentido de cada conexão com a chave inglesa.

**Baús comuns.** Os tubos podem entregar produtos a um baú comum do Minecraft. Para retirar itens de um baú, o jogador precisa habilitar a extração naquela conexão com a chave inglesa.

**Distribuição equilibrada.** Por padrão, os tubos dividem os recursos enviados por igual entre as máquinas que podem recebê-los. Se três fornalhas têm espaço e aceitam o mesmo minério, cada uma recebe 20 de um lote de 60.

**Exemplo.** O jogador ativa a extração no tubo ligado ao baú de minério. A fornalha recebe o minério e envia as barras a outro baú sem exigir ajustes nas conexões da máquina. A linha básica funciona sem baú industrial ou controlador.

## Captação de água

**Bomba hidráulica.** A captação automática exige energia elétrica e um Pokémon do tipo Água com disposição. A bomba extrai água do mundo e abastece os tubos de líquidos. Sem água disponível, energia ou espaço para armazenar a água captada, a bomba pausa e o Pokémon não se desgasta.

**Fonte renovável de 2×2.** A bomba precisa de um quadrado de quatro blocos de água fonte logo abaixo dela. A captação preserva os quatro blocos. Se faltar um deles, a bomba pausa sem consumir energia nem disposição. Quando a fonte estiver completa novamente, a bomba poderá retomar a captação.

**Partida da rede hidráulica.** O jogador pode abastecer o gerador com um balde antes de ligar a bomba. Para operar os dois ao mesmo tempo, precisa de um Pokémon em cada máquina. A proposta é dimensionar a primeira carga para que a bomba consiga repor a água antes que o gerador pare, deixando energia disponível para a fábrica.

## Combustíveis e progressão

Os cinco geradores aceitarão recursos básicos e combustíveis industriais avançados. O jogador deve conseguir iniciar a geração com materiais comuns, antes de ter energia para o refino. Depois, poderá processar os recursos na fábrica para obter mais energia líquida da mesma quantidade de matéria-prima, descontado o consumo do processamento.

**Geração independente do ambiente.** Os cinco geradores podem funcionar em qualquer bioma, dimensão, altitude ou condição climática, inclusive no subsolo. O ambiente não altera o rendimento. O eólico dispensa exposição ao céu e o hidráulico recebe o recurso pelo abastecimento da máquina.

**Abastecimento dos geradores.** O jogador pode abastecer o gerador manualmente. Somente os tubos de itens ou de líquidos do BigBangMachines podem inserir combustível automaticamente, tanto básico quanto avançado. O gerador recusa a entrada direta por funis e sistemas de outros mods. Alimentar o Pokémon continua exigindo uma interação manual.

**Gerador hidráulico.** A água é o único insumo de geração. A máquina dispensa filtros consumíveis e lubrificante. Para compensar a facilidade de obter água, o Pokémon gasta mais disposição enquanto gera energia. O desgaste continua proporcional à demanda.

**Proposta de balanceamento.** Enquadrar o hidráulico como trabalho pesado no arquivo do servidor daria 2 horas de autonomia em potência máxima e 4 horas a meia carga, antes dos bônus do Pokémon. Sem demanda, ele não gastaria água nem disposição.

**Compressor industrial.** A primeira versão terá uma máquina dedicada para produzir água pressurizada a partir de água comum. A compactadora poderá atender as receitas de sólidos.

**Refinaria.** A primeira versão terá uma máquina dedicada para transformar óleo vegetal em lubrificante industrial para o gerador eólico.

**Maior potência e duração.** Com a mesma quantidade de matéria-prima, o combustível avançado deve fornecer mais energia por segundo e sustentar a geração por mais tempo que o básico, comparando ambos em potência máxima com o mesmo trabalhador.

**Exemplo ilustrativo.** Quatro carvões geram 100 unidades por segundo por 80 segundos. Se a compactação custar 2.000 unidades e o carvão comprimido gerar 125 por segundo por 96 segundos, o saldo passa de 8.000 para 10.000 unidades. Os valores e a receita ainda são propostas.

**Exemplo de consumo parcial.** Um gerador com capacidade de 100 unidades por segundo fornece 25 às máquinas e 15 a uma bateria a cada segundo. Gasta 40% do combustível e da disposição que gastaria no mesmo tempo em potência máxima. Quando a bateria enche, o consumo cai para 25% se a demanda das máquinas continuar igual.

**Vários geradores na mesma rede.** A rede básica divide a demanda de acordo com a potência disponível de cada gerador. Sem prioridades ativas, todos os geradores aptos trabalham na mesma porcentagem de sua capacidade. O controlador avançado permite priorizar geradores específicos e deixar outros como reserva.

**Exemplo.** Para atender a uma demanda de 80 unidades por segundo, dois geradores com capacidade de 40 e 120 entregam 20 e 60, respectivamente. Se o controlador der prioridade absoluta ao segundo, ele fornece as 80 unidades sozinho, e o primeiro preserva combustível e disposição.

## Controlador avançado

O painel do controlador reúne as máquinas conectadas à rede e permite gerenciar a produção sem visitar cada bloco. Para alimentar um trabalhador, o jogador ainda precisa ir até a máquina.

- **Monitoramento.** Consultar o estado de cada máquina, o Pokémon que trabalha nela e a disposição restante.

- **Energia.** Acompanhar geração, consumo, energia armazenada e déficit da rede.

- **Alertas somente no painel.** Ao abrir o controlador, o jogador pode identificar as máquinas paradas e a causa, como trabalhador esgotado, falta de combustível ou de insumos, saída cheia ou estoque inacessível. O mod não envia alertas da fábrica pelo chat nem exibe notificações fora do painel.

- **Controle de estoque.** Para cada produto, o jogador seleciona os inventários monitorados e configura um mínimo e um máximo. O controlador soma as unidades apenas nesses inventários. Ao atingir ou ultrapassar o máximo, pausa a reposição. Ao atingir o mínimo ou ficar abaixo dele, retoma a produção até o máximo. Entre os dois limites, mantém o estado anterior.

- **Estatísticas.** O painel mostra os totais de produção e consumo da fábrica em dois períodos móveis, a última hora e as últimas 24 horas.

- **Controle operacional.** Ligar ou desligar cada máquina individualmente.

- **Localização.** Selecionar uma máquina no painel para destacá-la visualmente na fábrica.

**Exemplo de reposição.** Com mínimo de 32 Ultra Balls e máximo de 128, dois baús selecionados com 32 e 96 unidades somam 128 e a reposição pausa. Se o total cair para 80, a pausa continua. Ao cair para 32, a reposição recomeça e continua ao passar por 80, até chegar a 128. Um terceiro baú fora da seleção não entra na conta.

**Estoque parcialmente indisponível.** Se o chunk de um inventário selecionado descarregar, o controlador pausa apenas a produção dos itens cuja contagem depende dele. As outras linhas continuam. Quando todos os inventários daquele produto voltam a ficar acessíveis, o controlador recalcula o total e aplica os limites. Entre o mínimo e o máximo, mantém a decisão de reposição que valia antes da interrupção.

**Prioridade única por máquina.** O jogador define uma única prioridade no controlador para cada máquina. Ela vale para energia, itens e líquidos, tanto na distribuição proporcional quanto na absoluta. Por exemplo, dar prioridade alta à estufa afeta a entrega de água, sementes e energia.

**Controlador inativo.** O controlador é opcional e exige um Pokémon exclusivo. Se ficar sem operador, o Pokémon esgotar a disposição ou o chunk do controlador descarregar, o transporte de itens, líquidos e energia continua nos trechos ativos com distribuição equilibrada. Os filtros e os armazenamentos continuam funcionando.

**Linhas de produção.** Enquanto o controlador estiver inativo, as linhas com metas de estoque pausam e preservam o progresso. As linhas sem metas podem continuar produzindo. As máquinas que o jogador desligou manualmente permanecem desligadas.

**Retomada.** Quando o controlador volta a funcionar, a rede reaplica as prioridades e o controlador recalcula os estoques antes de liberar a reposição. Se um inventário ainda estiver inacessível, só os produtos que dependem dele permanecem bloqueados por falta de contagem.

**Modos de distribuição.** O jogador escolhe no controlador como atender máquinas com prioridades diferentes.

- **Proporcional.** O controlador distribui uma parcela maior dos recursos aos destinos de maior prioridade. Os demais destinos continuam recebendo sua parte ao longo das transferências.

- **Absoluta.** O controlador abastece primeiro os destinos de maior prioridade até o limite que conseguem aceitar. Os demais recebem o que sobrar e podem ficar sem recursos enquanto a oferta for insuficiente.

**Exemplo ilustrativo.** Três fornalhas com espaço para 60 minérios cada disputam um lote de 60. Com pesos de 3, 2 e 1, a divisão proporcional entrega 30, 20 e 10. Na absoluta, a primeira recebe os 60. Os pesos são uma proposta.

# Decisões para a implementação

**Metais.** Só ferro, ouro e cobre brutos recebem multiplicação por padrão. O triturador aguarda pares e o purificador prepara uma unidade de cada vez. A reciclagem e os produtos de processamento não podem reiniciar o ciclo de multiplicação.

**Combustíveis.** Usar redstone, carvão, água, óleo de sementes feito na bancada e vegetais. O purificador, a compactadora, o compressor e a refinaria fabricam as versões avançadas. Ganhos iniciais de 25% na potência e 20% na duração para lotes equivalentes.

**Custódia.** Manter a identidade do Pokémon no armazenamento do treinador com reserva exclusiva e persistente. Operações interrompidas ficam em reconciliação até confirmar a posse. Nunca criar uma segunda cópia para compensar uma falha.

**Acesso.** Conferir a permissão no servidor em cada ação e ao retomar o vínculo. Se não houver dados suficientes para validar, suspender o vínculo até a verificação.

**Transporte.** Validar acesso nas duas pontas. Mudança de permissão cancela operações não autorizadas.

**Descarregamento.** Trechos inativos interrompem o caminho. Nenhum transporte força o carregamento de chunks.

**Alimentação.** Uma unidade por ação, diretamente no bloco, mesmo sem energia.

**Receitas.** Preservar as receitas da bancada. A indústria de Pokébolas usa os materiais do Cobblemon e quatro unidades por lote.

**Esforço.** Usar as faixas configuráveis propostas. A bomba faz trabalho leve e o gerador hidráulico faz trabalho pesado.

**Comida.** Berries e rações com recuperação individual configurável.

**Persistência.** Registrar a disposição pela identidade do Pokémon, inclusive após trocas de posto.

**Desempenho.** Nível e IVs melhoram a produtividade, amizade reduz o desgaste e habilidades dão bônus limitados. Manter o teto dos metais.

**Compatibilidade.** Aceitar os tipos propostos por função, com ajustes no arquivo do servidor.

**Entrega.** Implementar as cinco famílias com modelos originais, documentação e commits separados. Validar receitas, custódia, transporte, reinício, desempenho e interface em testes automatizados e Minecraft isolado.

**Instalação.** Fabric 1.21.1 com Cobblemon, FTB Chunks e FTB Teams. Instalar o mesmo mod no cliente e no servidor. A validação em laboratório não ativa o mod na produção.
