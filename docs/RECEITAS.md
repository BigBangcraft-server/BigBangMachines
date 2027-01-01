# Catálogo industrial

Gerado pelo GameTest a partir das regras padrão do servidor. Tempos em ticks de trabalho antes dos bônus. Um balde contém 1.000 mB. A potência em E/t indica a produção dos geradores ou o consumo das outras máquinas.

## Gerador elétrico · `electric`

electric · 4 h · 40 E/t

| Recurso | Quantidade | Duração | Potência |
|---|---:|---:|---:|
| minecraft:redstone | 1 | 400 | 100% |
| bigbangmachines:refined_redstone | 1 | 1920 | 125% |

## Gerador térmico · `thermal`

fire · 2 h · 120 E/t

| Recurso | Quantidade | Duração | Potência |
|---|---:|---:|---:|
| minecraft:coal | 1 | 1600 | 100% |
| minecraft:charcoal | 1 | 1600 | 100% |
| minecraft:oak_log | 1 | 300 | 100% |
| bigbangmachines:carbon_briquette | 1 | 7680 | 125% |

## Gerador hidráulico · `hydraulic`

water · 2 h · 60 E/t

| Recurso | Quantidade | Duração | Potência |
|---|---:|---:|---:|
| Água (mB) | 1000 | 200 | 100% |
| bigbangmachines:pressurized_water | 1 | 960 | 125% |

## Gerador eólico · `wind`

flying · 8 h · 80 E/t

| Recurso | Quantidade | Duração | Potência |
|---|---:|---:|---:|
| bigbangmachines:seed_oil | 1 | 800 | 100% |
| bigbangmachines:lubricant | 1 | 3840 | 125% |

## Gerador biológico · `bio`

grass · 4 h · 100 E/t

| Recurso | Quantidade | Duração | Potência |
|---|---:|---:|---:|
| minecraft:wheat | 1 | 240 | 100% |
| minecraft:kelp | 1 | 120 | 100% |
| minecraft:wheat_seeds | 1 | 60 | 100% |
| minecraft:carrot | 1 | 160 | 100% |
| minecraft:potato | 1 | 160 | 100% |
| bigbangmachines:biomass | 1 | 1152 | 125% |

## Bomba hidráulica · `pump`

water · 8 h · 10 E/t

Capta 1.000 mB a cada 40 ticks sobre quatro fontes em 2 × 2.

## Triturador · `crusher`

rock · 2 h · 24 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 2 × minecraft:raw_iron | 0 | 3 × bigbangmachines:iron_dust | 90 |
| 1 × bigbangmachines:washed_iron | 0 | 2 × bigbangmachines:iron_dust | 60 |
| 2 × minecraft:raw_gold | 0 | 3 × bigbangmachines:gold_dust | 90 |
| 1 × bigbangmachines:washed_gold | 0 | 2 × bigbangmachines:gold_dust | 60 |
| 2 × minecraft:raw_copper | 0 | 3 × bigbangmachines:copper_dust | 90 |
| 1 × bigbangmachines:washed_copper | 0 | 2 × bigbangmachines:copper_dust | 60 |

## Fornalha elétrica · `furnace`

fire · 4 h · 16 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × bigbangmachines:iron_dust | 0 | 1 × minecraft:iron_ingot | 70 |
| 1 × bigbangmachines:gold_dust | 0 | 1 × minecraft:gold_ingot | 70 |
| 1 × bigbangmachines:copper_dust | 0 | 1 × minecraft:copper_ingot | 70 |
| 1 × minecraft:raw_iron | 0 | 1 × minecraft:iron_ingot | 100 |
| 1 × minecraft:raw_copper | 0 | 1 × minecraft:copper_ingot | 100 |
| 1 × minecraft:raw_gold | 0 | 1 × minecraft:gold_ingot | 100 |
| 1 × minecraft:sand | 0 | 1 × minecraft:glass | 80 |
| 1 × minecraft:cobblestone | 0 | 1 × minecraft:stone | 80 |
| 1 × minecraft:clay_ball | 0 | 1 × minecraft:brick | 80 |
| 1 × minecraft:stone | 0 | 1 × minecraft:smooth_stone | 80 |
| 1 × minecraft:oak_log | 0 | 1 × minecraft:charcoal | 80 |
| 4 × bigbangmachines:scrap | 0 | 1 × minecraft:iron_nugget | 120 |

## Prensa hidráulica · `press`

fighting · 2 h · 32 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × minecraft:iron_ingot | 0 | 1 × bigbangmachines:iron_plate | 80 |
| 1 × minecraft:copper_ingot | 0 | 1 × bigbangmachines:copper_plate | 80 |
| 1 × minecraft:gold_ingot | 0 | 1 × bigbangmachines:gold_plate | 80 |

## Purificador · `purifier`

water · 4 h · 16 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × minecraft:raw_iron | 250 | 1 × bigbangmachines:washed_iron | 80 |
| 1 × minecraft:raw_gold | 250 | 1 × bigbangmachines:washed_gold | 80 |
| 1 × minecraft:raw_copper | 250 | 1 × bigbangmachines:washed_copper | 80 |
| 4 × minecraft:redstone | 250 | 1 × bigbangmachines:refined_redstone | 80 |

## Montadora · `assembler`

steel · 4 h · 20 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × bigbangmachines:copper_plate, 1 × bigbangmachines:iron_plate, 1 × minecraft:redstone | 0 | 2 × bigbangmachines:circuit | 100 |
| 1 × bigbangmachines:copper_plate, 3 × bigbangmachines:iron_plate | 0 | 1 × bigbangmachines:rotor | 100 |
| 1 × bigbangmachines:gold_plate, 1 × bigbangmachines:iron_plate | 0 | 1 × bigbangmachines:alloy | 100 |
| 1 × bigbangmachines:extract, 3 × minecraft:wheat | 0 | 2 × bigbangmachines:feed | 80 |
| 1 × cobblemon:oran_berry, 2 × bigbangmachines:feed | 0 | 1 × bigbangmachines:rich_feed | 80 |
| 1 × cobblemon:sitrus_berry, 2 × bigbangmachines:rich_feed | 0 | 1 × bigbangmachines:premium_feed | 120 |

## Compactadora · `compactor`

ground · 2 h · 30 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 4 × minecraft:coal | 0 | 1 × bigbangmachines:carbon_briquette | 100 |
| 4 × minecraft:charcoal | 0 | 1 × bigbangmachines:carbon_briquette | 100 |
| 4 × minecraft:wheat | 0 | 1 × bigbangmachines:biomass | 80 |

## Compressor industrial · `compressor`

fighting · 2 h · 32 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| Só água | 4000 | 1 × bigbangmachines:pressurized_water | 60 |

## Refinaria · `refinery`

poison · 4 h · 24 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 4 × bigbangmachines:seed_oil | 0 | 1 × bigbangmachines:lubricant | 100 |

## Estufa · `greenhouse`

grass · 8 h · 8 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × minecraft:wheat_seeds | 500 | 4 × minecraft:wheat | 600 |
| 1 × minecraft:bone_meal, 1 × minecraft:carrot | 500 | 3 × minecraft:carrot | 900 |
| 1 × minecraft:bone_meal, 1 × minecraft:potato | 500 | 3 × minecraft:potato | 900 |
| 1 × cobblemon:oran_berry, 1 × minecraft:bone_meal | 500 | 3 × cobblemon:oran_berry | 900 |
| 1 × cobblemon:sitrus_berry, 1 × minecraft:bone_meal | 500 | 3 × cobblemon:sitrus_berry | 900 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:bone_meal | 500 | 3 × cobblemon:medicinal_leek | 900 |

## Cultivadora de Apricorns · `orchard`

grass · 8 h · 12 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × cobblemon:red_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:red_apricorn | 800 |
| 1 × cobblemon:blue_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:blue_apricorn | 800 |
| 1 × cobblemon:yellow_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:yellow_apricorn | 800 |
| 1 × cobblemon:black_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:black_apricorn | 800 |
| 1 × cobblemon:green_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:green_apricorn | 800 |
| 1 × cobblemon:pink_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:pink_apricorn | 800 |
| 1 × cobblemon:white_apricorn, 1 × minecraft:bone_meal | 500 | 4 × cobblemon:white_apricorn | 800 |

## Extratora de berries · `extractor`

bug · 4 h · 16 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 4 × minecraft:wheat_seeds | 0 | 1 × bigbangmachines:seed_oil | 60 |
| 2 × cobblemon:oran_berry | 0 | 1 × bigbangmachines:extract | 80 |
| 2 × cobblemon:sitrus_berry | 0 | 1 × bigbangmachines:extract | 80 |
| 2 × cobblemon:leppa_berry | 0 | 1 × bigbangmachines:extract | 80 |
| 2 × cobblemon:pecha_berry | 0 | 1 × bigbangmachines:extract | 80 |
| 2 × cobblemon:cheri_berry | 0 | 1 × bigbangmachines:extract | 80 |

## Irrigador · `irrigator`

water · 8 h · 6 E/t

Gasta 100 mB por estágio de cultivo a cada 100 ticks, em 7 × 7 no nível da máquina.

## Composteira industrial · `composter`

poison · 8 h · 8 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 6 × minecraft:wheat | 0 | 1 × minecraft:bone_meal | 150 |
| 6 × minecraft:wheat_seeds | 0 | 1 × minecraft:bone_meal | 150 |
| 6 × minecraft:carrot | 0 | 1 × minecraft:bone_meal | 150 |
| 6 × minecraft:potato | 0 | 1 × minecraft:bone_meal | 150 |
| 6 × minecraft:kelp | 0 | 1 × minecraft:bone_meal | 150 |
| 6 × minecraft:beetroot | 0 | 1 × minecraft:bone_meal | 150 |

## Moldadora de Apricorns · `molder`

fighting · 4 h · 18 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × cobblemon:red_apricorn | 0 | 1 × bigbangmachines:red_shell | 60 |
| 1 × cobblemon:blue_apricorn | 0 | 1 × bigbangmachines:blue_shell | 60 |
| 1 × cobblemon:yellow_apricorn | 0 | 1 × bigbangmachines:yellow_shell | 60 |
| 1 × cobblemon:black_apricorn | 0 | 1 × bigbangmachines:black_shell | 60 |
| 1 × cobblemon:green_apricorn | 0 | 1 × bigbangmachines:green_shell | 60 |
| 1 × cobblemon:pink_apricorn | 0 | 1 × bigbangmachines:pink_shell | 60 |
| 1 × cobblemon:white_apricorn | 0 | 1 × bigbangmachines:white_shell | 60 |

## Montadora de Pokébolas · `ball_assembler`

steel · 4 h · 20 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × bigbangmachines:copper_plate, 4 × bigbangmachines:red_shell | 0 | 4 × cobblemon:poke_ball | 100 |
| 1 × bigbangmachines:iron_plate, 2 × bigbangmachines:blue_shell, 2 × bigbangmachines:red_shell | 0 | 4 × cobblemon:great_ball | 100 |
| 1 × bigbangmachines:gold_plate, 2 × bigbangmachines:black_shell, 2 × bigbangmachines:yellow_shell | 0 | 4 × cobblemon:ultra_ball | 100 |
| 1 × bigbangmachines:gold_plate, 2 × bigbangmachines:blue_shell, 2 × bigbangmachines:yellow_shell | 0 | 4 × cobblemon:quick_ball | 100 |
| 1 × bigbangmachines:gold_plate, 2 × bigbangmachines:black_shell, 2 × bigbangmachines:green_shell | 0 | 4 × cobblemon:dusk_ball | 100 |
| 1 × bigbangmachines:black_shell, 1 × bigbangmachines:gold_plate, 1 × bigbangmachines:red_shell, 2 × bigbangmachines:white_shell | 0 | 4 × cobblemon:timer_ball | 100 |
| 1 × bigbangmachines:copper_plate, 2 × bigbangmachines:pink_shell, 2 × bigbangmachines:white_shell | 0 | 4 × cobblemon:heal_ball | 100 |
| 1 × bigbangmachines:iron_plate, 1 × bigbangmachines:white_shell, 3 × bigbangmachines:blue_shell | 0 | 4 × cobblemon:dive_ball | 100 |

## Laboratório químico · `lab`

poison · 4 h · 25 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × bigbangmachines:extract, 1 × cobblemon:medicinal_leek, 1 × minecraft:glass_bottle | 250 | 1 × cobblemon:potion | 160 |
| 1 × bigbangmachines:extract, 1 × cobblemon:potion, 1 × cobblemon:sitrus_berry | 250 | 1 × cobblemon:super_potion | 240 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:gold_ingot, 2 × bigbangmachines:extract | 250 | 1 × cobblemon:revive | 300 |

## Sintetizador de vitaminas · `synthesizer`

psychic · 4 h · 36 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × cobblemon:medicinal_leek, 1 × minecraft:golden_apple, 2 × minecraft:diamond, 4 × bigbangmachines:extract | 500 | 1 × cobblemon:hp_up | 400 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:blaze_powder, 2 × minecraft:diamond, 4 × bigbangmachines:extract | 500 | 1 × cobblemon:protein | 400 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:iron_block, 2 × minecraft:diamond, 4 × bigbangmachines:extract | 500 | 1 × cobblemon:iron | 400 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:bone_block, 2 × minecraft:diamond, 4 × bigbangmachines:extract | 500 | 1 × cobblemon:calcium | 400 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:amethyst_shard, 2 × minecraft:diamond, 4 × bigbangmachines:extract | 500 | 1 × cobblemon:zinc | 400 |
| 1 × cobblemon:medicinal_leek, 1 × minecraft:sugar, 2 × minecraft:diamond, 4 × bigbangmachines:extract | 500 | 1 × cobblemon:carbos | 400 |

## Recicladora · `recycler`

steel · 4 h · 16 E/t

| Entrada | Água em mB | Saída | Ticks |
|---|---:|---|---:|
| 1 × cobblemon:poke_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:great_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:ultra_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:quick_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:dusk_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:timer_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:heal_ball | 0 | 1 × bigbangmachines:scrap | 80 |
| 1 × cobblemon:dive_ball | 0 | 1 × bigbangmachines:scrap | 80 |

## Controlador avançado · `controller`

psychic ou normal · 8 h · 0 E/t

Consulte o [guia de operação](GUIA.md).

