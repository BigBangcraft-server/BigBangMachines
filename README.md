# BigBangMachines

BigBangMachines is a Cobblemon factory mod for Minecraft 1.21.1 on Fabric. Install it on both client and server with Java 21, Fabric API, Fabric Language Kotlin, Cobblemon 1.8.4, FTB Chunks and FTB Teams. The interface and guides are in Brazilian Portuguese.

Mod industrial do BigMonCraft para Fabric 1.21.1. Um treinador deposita um Pokémon, alimenta o parceiro e monta linhas de produção com geradores, cabos, tubulações e controle de estoque.

![Linha térmica com triturador e controlador](docs/imagens/linha.png)

**Beta 0.1.0-dev.** A [página no CurseForge](https://www.curseforge.com/minecraft/mc-mods/bigbangmachines) fica disponível após aprovação da moderação. Usar o mesmo JAR no servidor e no cliente. A configuração fica no servidor. O projeto ainda não foi implantado na rede.

- [Primeira fábrica e controles](docs/GUIA.md)
- [Catálogo de máquinas, combustíveis e receitas](docs/RECEITAS.md)
- [Instalação e operação](docs/SERVIDOR.md)
- [Custódia, transporte e recuperação](docs/CUSTODIA.md)
- [Validação e evidências](docs/VALIDACAO.md)
- [Plano original e decisões](docs/PLANO.md)
- [Retomada do desenvolvimento e mapa do código](docs/RETOMADA.md)
- [Plano de evolução e critérios de homologação](docs/EVOLUCAO.md)

## Compilar

Requer Java 21. Aponte `BBM_MODS` para uma pasta com os JARs indicados em [build.gradle](build.gradle). As dependências do pack não são redistribuídas aqui.

```sh
export BBM_MODS=/caminho/para/mods
./gradlew --no-daemon build
```

O artefato remapeado sai em `build/libs`. Os cenários de QA são compilados separadamente. Os modelos, ícones e receitas de bancada já estão versionados. Para regenerá-los, execute `python3 tools/art.py` com Pillow instalado na raiz do projeto.
