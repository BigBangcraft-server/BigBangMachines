# Validação da 0.1.0-dev

Laboratório local em 31/12/2026, horário de Brasília. O mod foi compilado com Java 21 e testado com as [dependências de referência](SERVIDOR.md).

| Prova | Resultado |
|---|---|
| Build limpo com Gradle | Sucesso. 6 testes unitários, zero falhas e zero ignorados. |
| Distribuição | 30 mil combinações de oferta, capacidade, prioridade e modos. Conferência adicional de 60 lotes unitários com proporção 3, 2 e 1. |
| Servidor Fabric de GameTest | [20 cenários obrigatórios passaram](evidencias/gametest.xml). |
| Receitas | 93 receitas executadas com operadores Cobblemon. Foram conferidos produto, quantidade, consumo de itens e água. |
| Linhas completas | Dois brutos por três pós. Purificação, trituração e fundição de ouro por duas barras. Partida hidráulica com um balde, cabos, bomba e retorno pelo duto. |
| FTB | Proteção criada durante o trabalho, perda de acesso, retorno ao PC e remoção da proteção. |
| Custódia | Tipo secundário, alimentação, retirada por visitante, PC cheio, novo operador, retirada repetida, quebra após explosão e recibo duplicado. |
| Controlador | Mínimo e máximo, pausa seletiva quando o estoque some da lista, retomada, histórico e suspensão por falta de operador. |
| Cliente gráfico | Mundo integrado, modelos visíveis, sincronização dos dois painéis, desligamento e religamento pelo pacote de botão. |
| Segundo processo | Reabertura do mesmo mundo, produção salva, identidade do treinador, devolução ao PC e bloqueio da segunda cópia do recibo de transporte. |

## Evidências visuais

[Galeria dos 32 blocos](imagens/galeria.png) · [Linha de produção](imagens/linha.png) · [Receita e progresso](imagens/painel.png) · [Controlador](imagens/controle.png)

## Desempenho e limites

Uma malha local de 32 cabos e 32 baterias sem carga, após 20 varreduras de aquecimento, levou 20.463.332 ns para 200 varreduras na rodada final, média de 0,102 ms. A medição cobre a descoberta e o processamento dessa rede. Não estima o custo de vários jogadores, PCs cheios, salvamentos em disco ou fábricas ativas no pack inteiro.

O Cobblemon registrou mensagens de arquivos antigos ausentes para jogadores novos de teste e de entidades sem data fixer. O laboratório usou perfis descartáveis. A reabertura conferiu os dados na segunda execução. A validação do estoque inacessível removeu a referência da lista ativa. Ainda convém validar o descarregamento físico de chunks em um servidor de homologação com o pack completo, falhas abruptas de energia e carga concorrente. Os testes antidupe cobrem cenários específicos. Nenhuma implantação ou publicação foi feita.

## Reproduzir no host de desenvolvimento

Configure `BBM_MODS` conforme o [README](../README.md). O laboratório depende dos caches do Gradle, da instalação local de Minecraft 1.21.1 com perfil Fabric 0.20.1 e do Xvfb. Defina `BBM_INSTALL` para substituir o diretório da instalação. O coordenador cria um diretório temporário por execução, preserva evidências em `local/run-*` e remove o laboratório quando livre.

```sh
codex-minecraft -- python3 tools/lab.py gametest
codex-minecraft -- python3 tools/lab.py client
./gradlew --offline --no-daemon clean build
```

O GameTest grava também o catálogo em `RECEITAS.md` na pasta de evidências. Os testes usam um JAR instrumentado temporário. O artefato normal foi conferido separadamente, com apenas as entradas principal e de cliente e sem classes de QA.

**SHA-256 do JAR verificado**

`54884e45e23fd9a614600ace1e8c47b7bc843f4575f0361ab18bedd67dd7874d`
