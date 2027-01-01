# Custódia e transporte

O servidor é o único responsável pelo Pokémon. O bloco referencia o UUID do trabalhador. O cliente recebe uma descrição visual. O diretório de mundo `bigbangmachines/workers` guarda um arquivo por identidade, gravado antes de retirar o Pokémon da equipe. O treinador de destino é sempre quem depositou.

| Fase | Tratamento |
|---|---|
| PREPARED | A retirada da equipe ainda exige confirmação. |
| EMPLOYED | Um único vínculo válido por dimensão, posição e tipo de máquina. |
| WAITING | O posto está livre. A devolução aguarda espaço no PC original. |
| DELIVERING | A inserção começou. A cópia física confirmada tem precedência. |
| REVIEW | Situação ambígua. Bloquear entrega automática e investigar antes de corrigir. |

Ao investigar, parar o servidor e preservar o mundo, os registros, a equipe e o PC no mesmo backup. Conferir a identidade em todos os armazenamentos antes de qualquer recuperação. Nunca importar o arquivo como um segundo Pokémon. O diário e o armazenamento do Cobblemon têm ciclos próprios de salvamento. Uma interrupção abrupta pode exigir intervenção.

Na quebra, o conteúdo industrial vai para `bigbangmachines/cargo` nos dados do mundo. O item carrega um recibo que só pode restaurar o conteúdo uma vez no mundo de origem. Os endereços selecionados são validados contra a rede atual. Mudanças de dimensão apagam os endereços. O servidor renomeia a carga antes de restaurar os itens. Arquivos com sufixo .redeemed ficam fora da restauração automática. Evitar restaurações parciais de backups. Um recibo descartado pode deixar uma carga sem destinatário.
