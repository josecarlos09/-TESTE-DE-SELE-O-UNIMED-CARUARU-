# Análise de Requisitos
## Kata 2 — Painel de Gestão de Tarefas

> Este documento foi produzido **antes de qualquer implementação**, como primeira etapa do processo de desenvolvimento. O objetivo é estruturar o entendimento do problema, identificar pontos de ambiguidade e formalizar os requisitos que guiarão as decisões técnicas.

---

## Requisito informal recebido

> *"Preciso de uma tela onde eu veja minhas tarefas. Cada tarefa tem um título e uma situação.
> Quero poder criar novas, marcar como feita e deletar as que não preciso mais.
> Ah, e precisa ter um filtro pra eu ver só as pendentes ou só as concluídas.
> Se der, queria também uma prioridade nas tarefas. Mas isso pode ficar pra depois."*

---

## 1. Ambiguidades identificadas

---

### Ambiguidade 1 — O que é "situação"?

**Problema:**
O termo "situação" não é formalmente definido. Não está claro quais estados uma tarefa pode assumir, quais transições são permitidas nem se uma tarefa concluída pode retornar ao estado anterior.

**Pergunta ao cliente:**
> A situação deve contemplar apenas "pendente" e "concluída", ou existem estados intermediários como "em andamento" ou "cancelada"? Uma tarefa marcada como concluída pode ser revertida para pendente?

**Decisão adotada na ausência de resposta:**
Foram definidos dois estados: `PENDENTE` e `CONCLUIDA`. A transição é bidirecional — uma tarefa concluída pode ser revertida. Essa decisão mantém o escopo simples e evita complexidade desnecessária no MVP.

---

### Ambiguidade 2 — A exclusão é permanente?

**Problema:**
O requisito menciona "deletar as que não preciso mais", mas não define se a remoção é permanente ou se existe necessidade de histórico, auditoria ou recuperação posterior.

**Pergunta ao cliente:**
> Ao excluir uma tarefa, ela deve ser removida definitivamente do banco, ou deve existir algum mecanismo de recuperação (lixeira, soft delete ou histórico de alterações)?

**Decisão adotada na ausência de resposta:**
Exclusão permanente (`DELETE` físico no banco). A ausência de requisito explícito de auditoria justifica a abordagem mais simples. Soft delete pode ser adicionado no futuro com um campo `deletadoEm` sem impacto estrutural.

---

### Ambiguidade 3 — O sistema é individual ou compartilhado?

**Problema:**
O cliente usa a expressão "minhas tarefas", mas não está definido se o sistema deve isolar tarefas por usuário ou se é um painel coletivo, onde toda a equipe enxerga e gerencia as mesmas tarefas.

**Pergunta ao cliente:**
> O painel é individual — cada pessoa vê apenas suas próprias tarefas — ou coletivo, com todas as tarefas visíveis para qualquer acesso?

**Decisão adotada na ausência de resposta:**
O sistema foi implementado sem autenticação e sem isolamento por usuário. Todas as tarefas são visíveis e gerenciáveis por qualquer acesso. Essa decisão está alinhada com o escopo MVP e a evolução para multiusuário está documentada na seção de engenharia.

---

### Ambiguidade 4 — É possível editar o título após a criação?

**Problema:**
O requisito menciona criar, marcar como feita e deletar tarefas, mas não define se o título pode ser alterado depois de cadastrado.

**Pergunta ao cliente:**
> Após criar uma tarefa, o usuário pode editar o título, ou apenas alterar o status?

**Decisão adotada na ausência de resposta:**
O endpoint `PUT /tarefa/{id}` aceita atualização de título e status simultaneamente. A interface do MVP foca no toggle de status via checkbox, mas a API já suporta edição de título para uma evolução futura sem refatoração.

---

## 2. Requisitos Funcionais (RF)

| ID | Descrição |
|---|---|
| RF01 | O sistema deve permitir criar uma tarefa informando apenas o título |
| RF02 | O sistema deve listar todas as tarefas com título e status visíveis |
| RF03 | O sistema deve permitir marcar uma tarefa como concluída ou revertê-la para pendente |
| RF04 | O sistema deve permitir excluir uma tarefa permanentemente |
| RF05 | O sistema deve permitir filtrar tarefas por status: Todas, Pendentes ou Concluídas |
| RF06 | Todas as operações devem refletir na interface sem recarregamento da página |
| RF07 | O sistema deve impedir o cadastro de tarefas com título duplicado |

---

## 3. Requisitos Não Funcionais (RNF)

| ID | Descrição |
|---|---|
| RNF01 | A interface deve ser simples, objetiva e utilizável sem necessidade de treinamento |
| RNF02 | A API deve retornar os status HTTP semanticamente corretos para cada operação |
| RNF03 | O código deve ser organizado em camadas com responsabilidades bem definidas |
| RNF04 | A aplicação deve funcionar nos principais navegadores modernos (Chrome, Firefox, Edge) |
| RNF05 | O código deve ser legível, modular e preparado para manutenção e extensão futura |
| RNF06 | O sistema deve registrar logs de operações para facilitar depuração em desenvolvimento |

---

## 4. Backlog — Tratamento do requisito de prioridade

O requisito de prioridade foi explicitamente marcado pelo cliente como *"pode ficar pra depois"*, o que o classifica como **importante, porém não urgente** para o MVP.

### Estratégia adotada

A funcionalidade **não foi implementada nesta versão**, mas a estrutura foi preparada para recebê-la sem refatoração:

- O campo `prioridade` já está previsto no modelo de dados do backend
- O frontend já possui os estilos dos badges visuais por nível (`ALTA`, `MEDIA`, `BAIXA`)
- A lógica de ordenação no service está isolada, facilitando a inclusão de um critério adicional

### Itens de backlog registrados

| Item | Descrição | Dependência |
|---|---|---|
| B01 | Adicionar campo `prioridade` (`BAIXA`, `MEDIA`, `ALTA`) ao model e ao DTO | — |
| B02 | Ordenar a listagem por prioridade decrescente e por data de cadastro como critério de desempate | B01 |
| B03 | Exibir badge visual por nível de prioridade na interface | B01 |
| B04 | Adicionar filtro combinado: status + prioridade | B02, B03 |

### Justificativa

Manter a prioridade fora do MVP reduz o escopo inicial e permite validar o sistema com o cliente antes de adicionar complexidade. A estrutura preparada garante que a entrega futura seja incremental, sem risco de regressão nas funcionalidades já implementadas.
