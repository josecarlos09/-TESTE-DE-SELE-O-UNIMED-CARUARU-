# Plano de Ação Técnico
## Kata 3 — Sistema Legado em Colapso

> **Contexto:** Sistema de pedidos de e-commerce em operação há 5 anos, processando ~800 pedidos/dia. Este documento apresenta o diagnóstico técnico dos incidentes recentes, um plano de ação priorizado e as decisões de arquitetura recomendadas para estabilização e evolução do sistema.

---

## Seção 1 — Diagnóstico

A priorização dos problemas foi feita com base na **Matriz de Eisenhower**, que classifica cada problema em dois eixos: urgência (impacto imediato no negócio) e importância (impacto estrutural a longo prazo).

```
                    URGENTE          NÃO URGENTE
               ┌─────────────────┬─────────────────┐
  IMPORTANTE   │  FAZER AGORA    │   PLANEJAR      │
               │  [P2] [P3]      │   [P1] [P4]     │
               ├─────────────────┼─────────────────┤
  NÃO          │  DELEGAR        │   ELIMINAR      │
  IMPORTANTE   │                 │   [P5]          │
               └─────────────────┴─────────────────┘
```

| Código | Problema | Classificação |
|---|---|---|
| P1 | Endpoint lento (8–12s) | Importante / Não urgente |
| P2 | Pedidos duplicados | Urgente + Importante |
| P3 | Bug corrigido direto em produção | Urgente + Importante |
| P4 | Arquivo com +4.000 linhas | Importante / Não urgente |
| P5 | Ausência de testes automatizados | Importante / Não urgente |

---

### P1 — Endpoint de consulta de pedidos lento (8–12 segundos)

**Causa raiz mais provável:**
Consultas ao banco de dados sem índices adequados nas colunas de filtragem (ex: `status`, `data_pedido`, `cliente_id`), ou queries com problema de N+1 — onde cada pedido dispara uma nova consulta para buscar dados relacionados (itens, cliente, frete). Em sistemas com 5 anos de operação e sem revisão técnica, esse padrão é comum e se agrava progressivamente com o crescimento do volume de dados.

**Risco técnico:**
Degradação progressiva à medida que o volume de pedidos cresce. O que hoje leva 8–12 segundos pode tornar o endpoint inutilizável em poucos meses sem intervenção.

**Risco de negócio:**
Experiência do cliente deteriorada, abandono de consultas por timeout, possível impacto em SLAs contratuais com parceiros logísticos que dependem da consulta de status. Risco de churn em clientes que acompanham pedidos frequentemente.

**Classificação:** Importante / Não urgente — o sistema ainda funciona, mas o problema piora com o tempo e compromete a percepção de qualidade da plataforma.

---

### P2 — Pedidos criados em duplicidade

**Causa raiz mais provável:**
Ausência de controle de idempotência no endpoint de criação de pedidos. Quando o cliente realiza um retry (por timeout, clique duplo ou falha de rede), o backend processa a mesma requisição duas vezes sem detectar que já foi executada. A ausência de uma chave de idempotência (`idempotency-key`) ou de uma constraint de unicidade no banco permite a criação de registros duplicados.

**Risco técnico:**
Inconsistência de dados que pode se propagar para outros sistemas (estoque, faturamento, logística). Uma vez que um pedido duplicado entra no pipeline, a correção manual é cara e propensa a erros.

**Risco de negócio:**
Cobrança duplicada ao cliente, despacho duplicado de produtos, prejuízo financeiro direto e risco jurídico. Com 800 pedidos/dia, mesmo uma taxa de duplicação de 0,1% representa dezenas de incidentes por mês. Dois casos em uma semana já indicam que o problema é recorrente.

**Classificação:** Urgente + Importante — causa prejuízo financeiro e impacto direto ao cliente. Precisa ser resolvido imediatamente.

---

### P3 — Bug corrigido em produção sem PR e sem teste

**Causa raiz mais provável:**
Ausência de processo formal de desenvolvimento: sem branch protection, sem pipeline de CI/CD e sem cultura de code review. O time corrigiu um bug diretamente em produção provavelmente sob pressão de tempo, o que indica que o processo atual não oferece um caminho rápido e seguro para correções emergenciais.

**Risco técnico:**
A correção aplicada pode introduzir novos bugs não detectados. Como não há testes, não há como verificar se a correção foi eficaz ou se quebrou outra funcionalidade. O histórico de mudanças no código de produção fica invisível.

**Risco de negócio:**
Cálculo de frete incorreto pode resultar em cobranças erradas ao cliente (a menos ou a mais), impacto na margem operacional e risco de disputas. A ausência de rastreabilidade dificulta auditorias e respostas a reclamações.

**Classificação:** Urgente + Importante — o processo que permitiu isso pode se repetir a qualquer momento. A correção do processo é urgente; a validação do que foi alterado também.

---

### P4 — Arquivo de camada de negócio com +4.000 linhas

**Causa raiz mais provável:**
Crescimento orgânico sem refatoração planejada ao longo dos 5 anos de operação. Novas funcionalidades foram adicionadas ao mesmo arquivo sem revisão arquitetural, levando a um "God Object" — uma classe que concentra responsabilidades de múltiplos domínios (pedidos, frete, estoque, pagamento) em um único lugar.

**Risco técnico:**
Qualquer alteração nesse arquivo tem potencial de efeito colateral em funcionalidades não relacionadas. O custo de manutenção aumenta exponencialmente com o tamanho e a complexidade. Sem testes, não há rede de segurança para detectar regressões.

**Risco de negócio:**
Velocidade de entrega de novas funcionalidades reduzida. Tempo de onboarding de novos desenvolvedores aumentado. Risco de downtime causado por alterações não rastreadas em código de alta complexidade.

**Classificação:** Importante / Não urgente — não causa incidente imediato, mas é o problema estrutural que amplifica todos os outros. É a raiz técnica da maioria dos riscos listados.

---

### P5 — Ausência total de testes automatizados

**Causa raiz mais provável:**
Decisão histórica de priorizar velocidade de entrega em detrimento de qualidade, comum em sistemas construídos com pressão de time-to-market. Com o crescimento do sistema, o custo da ausência de testes se torna progressivamente maior, mas o momento de adicioná-los nunca é "urgente o suficiente" — criando um ciclo vicioso.

**Risco técnico:**
Cada alteração no sistema é uma aposta. Sem testes, não há como verificar que uma mudança não quebrou outra funcionalidade. A confiança no sistema depende exclusivamente de testes manuais, que são lentos, caros e inconsistentes.

**Risco de negócio:**
Alta probabilidade de regressões chegarem a produção. Velocidade de desenvolvimento reduzida porque o time tem medo de alterar código que não entende completamente. Custo de QA manual elevado.

**Classificação:** Importante / Não urgente — mas é o problema que torna todos os outros irresolvíveis com segurança. Sem testes, nenhuma das outras correções pode ser aplicada com confiança.

---

## Seção 2 — Plano de Ação

Os três problemas priorizados para ação imediata são **P2**, **P3** e **P1**, nessa ordem, com base no impacto direto ao negócio e na capacidade de execução sem sprint dedicada.

---

### Ação 1 — Eliminar pedidos duplicados (P2)

**O que será feito:**

**Etapa 1 — Contenção imediata (hotfix):**
Adicionar uma constraint de unicidade no banco de dados na combinação `(cliente_id, produto_id, data_pedido)` ou em uma chave de negócio equivalente que identifique um pedido único. Isso cria uma barreira no banco que impede duplicatas mesmo que a aplicação falhe.

```sql
ALTER TABLE pedidos
ADD CONSTRAINT uq_pedido_idempotencia
UNIQUE (cliente_id, total, criado_em::date);
-- Ajustar colunas conforme o modelo real de dados
```

**Etapa 2 — Idempotência na API:**
Implementar suporte ao header `Idempotency-Key` no endpoint de criação de pedidos. O backend armazena as chaves processadas (com TTL de 24h) e retorna o resultado anterior se a mesma chave for reenviada, sem reprocessar.

**Etapa 3 — Investigação dos duplicados existentes:**
Mapear os pedidos duplicados criados na última semana e acionar o time de negócios para correção manual (estorno, cancelamento ou consolidação).

**Esforço estimado:** 1–2 dias para a constraint + idempotência básica; 0,5 dia para a investigação dos casos existentes.

**Critério de sucesso:**
Zero novos pedidos duplicados por 30 dias consecutivos após a implementação. Monitoramento via query diária:
```sql
SELECT cliente_id, COUNT(*) FROM pedidos
GROUP BY cliente_id, total, DATE(criado_em)
HAVING COUNT(*) > 1;
```

---

### Ação 2 — Estabelecer processo mínimo de deploy (P3)

**O que será feito:**

**Etapa 1 — Branch protection imediato:**
Configurar proteção na branch `main`/`master` no repositório: exigir Pull Request com pelo menos um aprovador antes de qualquer merge. Isso custa zero esforço técnico e elimina imediatamente a possibilidade de push direto em produção.

**Etapa 2 — Validar a correção de frete já aplicada:**
Revisar manualmente o diff do commit que corrigiu o cálculo de frete. Documentar o que foi alterado, por que e qual era o comportamento anterior. Criar pelo menos um teste unitário que valide o comportamento correto atual — isso é o ponto de partida para a cobertura de testes.

**Etapa 3 — Pipeline de CI mínimo:**
Configurar um pipeline básico (GitHub Actions, GitLab CI ou equivalente) que execute os testes existentes (e os novos que serão criados) a cada Pull Request. Mesmo com poucos testes, o hábito de não fazer merge sem CI verde é culturalmente importante.

**Esforço estimado:** 0,5 dia para branch protection e revisão do diff; 1–2 dias para o pipeline de CI básico.

**Critério de sucesso:**
100% dos merges para `main` passando por Pull Request aprovado, sem exceção. Confirmado via histórico de commits e política do repositório ativa. Nenhum deploy direto em produção nos próximos 60 dias.

---

### Ação 3 — Resolver a lentidão do endpoint de pedidos (P1)

**O que será feito:**

**Etapa 1 — Diagnóstico com APM:**
Habilitar o log de queries lentas no banco de dados (PostgreSQL: `log_min_duration_statement = 1000`) e analisar o plano de execução das queries do endpoint com `EXPLAIN ANALYZE`. Identificar se o problema é ausência de índice ou padrão N+1.

**Etapa 2a — Se o problema for índice ausente:**
Criar índices nas colunas utilizadas nos filtros e ordenações mais comuns:

```sql
CREATE INDEX idx_pedidos_status ON pedidos(status);
CREATE INDEX idx_pedidos_cliente ON pedidos(cliente_id);
CREATE INDEX idx_pedidos_data ON pedidos(criado_em DESC);
```

Índices podem ser criados com `CONCURRENTLY` em PostgreSQL para não bloquear a tabela em produção.

**Etapa 2b — Se o problema for N+1:**
Substituir as queries individuais por um JOIN ou usar eager loading adequado no ORM, trazendo todos os dados necessários em uma única consulta.

**Etapa 3 — Monitoramento contínuo:**
Adicionar log de tempo de resposta no endpoint e configurar alerta se o p95 ultrapassar 500ms.

**Esforço estimado:** 0,5 dia para diagnóstico; 1 dia para implementação da correção identificada.

**Critério de sucesso:**
Tempo de resposta do endpoint de consulta de pedidos abaixo de **500ms no p95** em horário de pico, medido por 7 dias consecutivos após a correção.

---

## Seção 3 — Decisão de Arquitetura

### Contexto da decisão

O arquivo de camada de negócio com +4.000 linhas precisa ser refatorado. As duas opções propostas são:

- **Opção A:** Refatoração incremental — extrair módulos menores gradualmente, mantendo o sistema em operação
- **Opção B:** Reescrita completa — reescrever o módulo do zero com arquitetura limpa e testes

### Decisão: Opção A — Refatoração incremental

**Escolho a Opção A sem hesitação neste contexto, e a justificativa é estrutural, não preferencial.**

O argumento central é simples: **não é possível fazer uma reescrita segura de um sistema sem testes**. Uma reescrita do zero significa implementar novamente toda a lógica de negócio acumulada em 5 anos, sem nenhuma rede de segurança para detectar o que foi esquecido ou implementado incorretamente. O risco de regressão não é teórico — é praticamente certo.

A Opção B pressupõe que o time conhece completamente o comportamento atual do sistema. Mas um arquivo de 4.000 linhas sem testes é, por definição, um sistema parcialmente desconhecido. Há lógica implícita, casos de borda não documentados e comportamentos emergentes que só serão descobertos quando o sistema reescrito entrar em produção e começar a divergir do original.

**Por que a Opção A é mais segura e mais rápida no resultado final:**

A refatoração incremental — baseada no padrão **Strangler Fig** — funciona assim: a cada ciclo, um conjunto pequeno e coeso de responsabilidades é extraído do arquivo monolítico para um módulo isolado. Antes de extrair, escrevem-se testes que documentam o comportamento atual. Após a extração, os mesmos testes validam que o comportamento foi preservado.

Isso significa que a refatoração incremental **transforma o próprio processo de refatoração na construção da cobertura de testes**. Ao final, o sistema está modular e testado — sem nunca ter ficado fora do ar e sem ter apostado tudo em uma reescrita de alto risco.

**O que seria diferente se houvesse cobertura de testes:**

Se o sistema tivesse uma suíte de testes de integração cobrindo os fluxos críticos, a Opção B seria discutível — os testes existentes funcionariam como especificação do comportamento esperado, e a reescrita poderia ser validada continuamente. Mas essa não é a realidade descrita.

**Plano de refatoração incremental proposto:**

| Fase | O que fazer | Quando |
|---|---|---|
| 1 | Mapear as responsabilidades no arquivo atual (pedidos, frete, estoque, pagamento) | Sprint 1 |
| 2 | Extrair o módulo de cálculo de frete — é o menor, está fresco na memória do incidente recente e já tem um teste sendo escrito | Sprint 1–2 |
| 3 | Escrever testes para o módulo extraído antes de continuar | Sprint 2 |
| 4 | Repetir para os demais módulos em ordem de criticidade | Sprints seguintes |

A cada módulo extraído, o arquivo original encolhe, a cobertura de testes cresce e a confiança do time aumenta. O sistema nunca para de funcionar.

---

## Seção 4 — Requisitos Não Funcionais Ignorados

---

### RNF 1 — Desempenho (Performance)

**Por que está comprometido:**
O endpoint de consulta de pedidos responde em 8–12 segundos em horário de pico. Para um sistema de e-commerce, qualquer resposta acima de 2–3 segundos já é considerada degradada. Com 800 pedidos/dia e crescimento esperado, a ausência de índices e a presença de queries N+1 tornam esse problema progressivamente pior sem intervenção.

**Métrica mensurável:**
> **p95 de latência do endpoint `/pedidos` ≤ 500ms**, medido continuamente em produção via APM (Application Performance Monitoring). Alertas automáticos disparados se o p95 ultrapassar 1 segundo por mais de 5 minutos consecutivos.

---

### RNF 2 — Confiabilidade (Reliability) / Integridade de Dados

**Por que está comprometido:**
Dois pedidos foram criados em duplicidade na última semana. Em um sistema transacional de e-commerce, a integridade dos dados é um requisito fundamental — cada pedido deve ser único, rastreável e consistente com o restante do sistema (estoque, faturamento, logística). A ausência de idempotência e de constraints no banco compromete diretamente esse requisito.

**Métrica mensurável:**
> **Zero registros duplicados detectados por semana**, monitorado via query de auditoria diária que verifica pedidos com combinação idêntica de `(cliente_id, valor_total, data)`. Taxa de duplicação aceitável em produção: **0%**.

---

### RNF 3 — Manutenibilidade (Maintainability)

**Por que está comprometido:**
Um arquivo com +4.000 linhas sem testes e sem separação de responsabilidades é clinicamente não manutenível. A evidência mais concreta é o incidente P3: o time precisou corrigir um bug diretamente em produção porque não havia um processo seguro e rápido o suficiente para fazer uma correção pelo caminho correto. Isso indica que o custo percebido de "fazer certo" era maior que o risco de "fazer direto em produção".

**Métrica mensurável:**
> **Cobertura de testes automatizados ≥ 80% nas camadas de serviço e repositório**, medida via relatório de cobertura integrado ao pipeline de CI. Meta intermediária: ≥ 40% em 60 dias, ≥ 80% em 180 dias. Monitorado a cada Pull Request.

---

### RNF 4 — Rastreabilidade / Auditoria (Auditability)

**Por que está comprometido:**
Um bug de cálculo de frete foi corrigido diretamente em produção sem Pull Request, sem código revisado e sem teste. Não há como saber com certeza o que foi alterado, quando, por quem ou se a correção introduziu efeitos colaterais. Em um sistema de e-commerce, onde cada cálculo de frete tem impacto financeiro direto, a ausência de rastreabilidade de mudanças é um risco operacional e potencialmente jurídico.

**Métrica mensurável:**
> **100% dos deploys em produção realizados via pipeline de CI/CD com aprovação de Pull Request**, sem exceções. Monitorado via histórico de commits e política de branch protection ativa no repositório. Meta: nenhum commit direto em `main` nos próximos 90 dias.

---

## Resumo executivo

| # | Problema | Prioridade | Esforço | Impacto |
|---|---|---|---|---|
| P2 | Pedidos duplicados | 🔴 Imediato | 2–3 dias | Financeiro direto |
| P3 | Deploy sem processo | 🔴 Imediato | 1–2 dias | Operacional e cultural |
| P1 | Endpoint lento | 🟡 Curto prazo | 1–2 dias | Experiência do cliente |
| P4 | Arquivo 4.000 linhas | 🟠 Médio prazo | Sprints | Velocidade do time |
| P5 | Sem testes | 🟠 Médio prazo | Contínuo | Qualidade geral |

A ordem de execução não é arbitrária: P2 e P3 são corrigidos primeiro porque causam dano ativo ao negócio. P1 vem em seguida porque é tecnicamente simples e tem alto impacto na percepção de qualidade. P4 e P5 são trabalhados em paralelo ao longo das sprints seguintes, de forma incremental, como descrito na Seção 3.

---

*Kata 3 — Avaliação Técnica Unimed Caruaru / TI 2026*
