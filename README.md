# BigBangMachines

Indústria e parceiros Pokémon para o BigMonCraft. Projeto em desenvolvimento para Fabric 1.21.1, Java 21, cliente e servidor. Sem instalação em produção.

O [plano](docs/PLANO.md) descreve o escopo. As regras de materiais e de posse são validadas no servidor.

## Ambiente

Aponte `BBM_MODS` para uma pasta com os JARs do pack indicados em [build.gradle](build.gradle). As dependências do pack não são redistribuídas neste repositório. Use `./gradlew --no-daemon build` para compilar e executar os testes unitários.
