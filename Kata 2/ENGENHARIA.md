# Decisões de Arquitetura e Engenharia
## Kata 2 — Painel de Gestão de Tarefas

---

## 1. Decisões de arquitetura no backend

O backend foi estruturado em quatro camadas com responsabilidades bem definidas e sem vazamento entre elas.

### Camadas e responsabilidades

**Controller**
Recebe a requisição HTTP, extrai os dados de entrada e delega imediatamente ao service. Não contém nenhuma regra de negócio. Sua única decisão é qual método do service chamar e qual status HTTP retornar.

**Service**
Contém toda a lógica de negócio da aplicação: validação de duplicidade de título, definição automática do status inicial como `PENDENTE`, atualização dos timestamps de cadastro e modificação. Não conhece detalhes de HTTP nem de banco de dados — trabalha apenas com o modelo e os DTOs.

**Repository**
Interface Spring Data JPA sem lógica embutida. As queries são declarativas (`existsByTitulo`, `findById`, `findAll`). Qualquer consulta mais complexa seria expressa com `@Query` ou Specifications, nunca com lógica no service.

**Model e DTO**
O `TarefaModel` é a entidade JPA — representa exatamente o que está no banco. O `TarefaRecordDTO` é o contrato público da API — o que entra e sai pelos endpoints. O model nunca é exposto diretamente, protegendo o schema interno de mudanças externas.

O uso de `@JsonView` no DTO permite controlar quais campos são aceitos na criação e na atualização com um único record, sem criar múltiplos DTOs para o mesmo recurso.

### Por que essa separação importa

Se o banco de dados for trocado, apenas o repository muda. Se a regra de negócio de validação de título mudar, apenas o service muda. Se o contrato da API mudar, apenas o DTO e o controller mudam. Cada camada pode evoluir independentemente das outras.

---

## 2. Como garantir confiabilidade em produção

### Observabilidade com logs estruturados

O projeto utiliza Log4j2 com logs em nível `DEBUG` nos pontos de entrada de dados e nas operações críticas do controller. Em produção, os logs seriam:

- Centralizados em uma ferramenta como ELK Stack (Elasticsearch + Logstash + Kibana) ou Datadog
- Estruturados em formato JSON para facilitar buscas e alertas automáticos
- Categorizados por nível: `INFO` para operações normais, `WARN` para situações inesperadas e `ERROR` para falhas

Isso permite rastrear qualquer operação pelo seu ID, identificar padrões de erro e criar alertas antes que o usuário perceba o problema.

### Tratamento centralizado de exceções

A exceção `NotFoundException` já retorna `404` com mensagem clara quando um recurso não é encontrado. Em produção, isso seria complementado com um `@ControllerAdvice` global que:

- Centraliza o tratamento de todas as exceções em um único ponto
- Garante que nenhum stack trace vaze para o cliente em produção
- Padroniza o formato de resposta de erro em toda a API

**Outros aspectos relevantes para produção:**

- **Pool de conexões:** configuração do Hikari com `maximum-pool-size` ajustado à carga esperada, evitando esgotamento de conexões em picos
- **Índice único no banco:** campo `titulo` com constraint `UNIQUE` no PostgreSQL, garantindo consistência além da validação no service — defesa em profundidade
- **Health checks:** Spring Actuator expondo `/actuator/health` para monitoramento da instância por ferramentas de orquestração (Kubernetes, ECS, etc.)
- **Timeouts:** configuração de timeout nas queries para evitar que uma consulta lenta bloqueie o pool de conexões inteiro

---

## 3. O que mudaria com múltiplos usuários e autenticação

A mudança principal seria na camada de **segurança e isolamento de dados**, não na arquitetura geral. A separação em camadas atual facilita essa evolução: apenas service e repository precisariam de ajustes significativos.

### Autenticação

Adição do Spring Security com JWT:

- Cada requisição carregaria um token JWT no header `Authorization: Bearer {token}`
- O token conteria o `usuarioId` como claim
- Um filtro de autenticação validaria o token antes de cada requisição chegar ao controller

### Isolamento de dados

O `TarefaModel` receberia um campo `usuarioId` (UUID). Todas as operações passariam a filtrar por esse ID:

```java
// Repository
Page<TarefaModel> findAllByUsuarioId(UUID usuarioId, Pageable pageable);
Optional<TarefaModel> findByTarefaIdAndUsuarioId(UUID tarefaId, UUID usuarioId);

// Service — extrairia o usuarioId do token via @AuthenticationPrincipal
public Page<TarefaModel> findAll(UUID usuarioId, Pageable pageable) {
    return tarefaRepository.findAllByUsuarioId(usuarioId, pageable);
}
```

### Impacto por camada

| Camada | O que muda |
|---|---|
| Controller | Recebe `@AuthenticationPrincipal` e repassa o `usuarioId` ao service |
| Service | Todos os métodos passam a receber e filtrar por `usuarioId` |
| Repository | Queries incluem `WHERE usuario_id = ?` |
| Model | Novo campo `usuarioId` com relacionamento à entidade de usuário |
| DTO | Sem alteração — `usuarioId` nunca é exposto na API pública |
| Frontend | Telas de login/logout e envio do header `Authorization` em todas as requisições |

### O que não mudaria

A estrutura de camadas, os endpoints, o contrato do DTO e a lógica de negócio das tarefas permaneceriam intactos. A adição de autenticação seria cirúrgica, sem necessidade de reescrever o que já funciona.
