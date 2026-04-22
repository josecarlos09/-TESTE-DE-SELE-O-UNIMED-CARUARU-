# Avaliação Técnica — Unimed Caruaru / TI 2026

## Dados do candidato

| Campo | Informação |
|---|---|
| **Nome completo** | José Carlos Sabino Xavier |
| **Telefone** | (81) 97314-0364 |
| **E-mail** | josecarlos.2019.nba@gmail.com |

---

## Stack utilizada e justificativa

| Kata | Stack                                                                              | Justificativa                                                                                                                                                                                                                                          |
|---|------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Kata 1** | Java 21 + Spring Framework + PostgreSQL + Maven + Postman                          |API RESTful para controle de filas com priorização e ordenação FIFO.                                                                                                                                                                                          |
| **Kata 2** | Java + Spring Framework + PostgreSQL + Maven + HTML5 + CSS3 + JavaScript + Postman | Stack mais próxima do ambiente real da equipe. Spring Boot oferece separação clara de camadas (controller → service → repository). Frontend em HTML/CSS/JS vanilla para evitar dependências desnecessárias de framework num projeto de escopo pequeno. |
| **Kata 3** | Markdown (sem código)                                                              | Kata exclusivamente analítico. O foco é a qualidade do raciocínio e da argumentação técnica, não a implementação.                                                                                                                                      |
| **Kata 4** | Java (JDK 21) + Streams API + File I/O (NIO)                                       | Pipeline de ETL (Extract, Transform, Load) construído em Java puro, utilizando Streams API para processamento funcional dos dados e java.nio.file para leitura/escrita de arquivos CSV/TXT. A escolha reforça controle manual do fluxo de dados, clareza na transformação passo a passo e domínio de estruturas fundamentais de processamento de dados sem dependência de frameworks externos.                                       |

---

## Como executar cada kata localmente

---

# Kata 1 — Fila de Triagem

### Pré-requisitos

- Java 21+
- Maven 3.8+
- PostgreSQL 14+

### 1. Criar o banco de dados

```sql
CREATE DATABASE ordenada_fila;
```

> As tabelas são criadas automaticamente pelo Hibernate ao subir a aplicação (`ddl-auto=update`).

### 2. Configurar as credenciais

Em `src/main/resources/application.yaml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/fila-hospitalar
    username: postgres
    password: Postgre
```

### 3. Subir a aplicação

```bash
mvn spring-boot:run
```

Execução de build limpo e instalação do artefato no repositório local
```bash
mvn mvn clean install
```

A aplicação estará disponível em:

```
http://localhost:8087/fila-ordenada
```

### 4. Acessar a documentação interativa

```
http://localhost:8087/fila-ordenada/swagger-ui/index.html
```

---

## Endpoints da API

**Base URL:** `http://localhost:8087/fila-ordenada/paciente`

---

### `GET /paciente` — Listar pacientes

### `GET /paciente/fila-prioridade` — Fila ordenada

Retorna a lista completa de pacientes já ordenada pelas regras de negócio.

A ordenação considera:
1. Urgência efetiva (maior prioridade primeiro)
2. Horário de chegada (FIFO para empates)

---

### `GET /paciente/{id}` — Buscar por ID

```
GET /paciente/1
```

Retorna `404 Not Found` se o paciente não existir.

---

### `POST /paciente` — Cadastrar paciente

```
POST /paciente
Content-Type: application/json
```

**Body:**
```json
{
  "nome": "João Silva",
  "dataNasc": "2005-03-15",
  "urgenciaOriginal": "MEDIA"
}
```

**Resposta `201 Created`:**
```json
{
  "id": 1,
  "nome": "João Silva",
  "dataNasc": "2005-03-15",
  "urgenciaOriginal": "MEDIA",
  "urgenciaEfetiva": "ALTA",
  "horarioChegada": "14:32:00"
}
```

> A urgência efetiva é calculada automaticamente no momento do cadastro.

---

### `PUT /paciente/{id}` — Atualizar paciente

```
PUT /paciente/1
Content-Type: application/json
```

Aceita os mesmos campos do `POST`. A urgência efetiva é **recalculada automaticamente**.

Retorna `404 Not Found` se o paciente não existir.

---

### `DELETE /paciente/{id}` — Remover paciente

```
DELETE /paciente/1
```

**Resposta:** `204 No Content`

Retorna `404 Not Found` se o paciente não existir.

---



---
# Kata 2 — Lista de tarefas

### 1. Abrir o frontend

Abra diretamente no navegador:
```
kata-2/frontend/index.html
```

Não é necessário servidor para o frontend — ele consome a API via `fetch`.

### 2. Documentação interativa

```
http://localhost:8080/lista-tarefas/swagger-ui/index.html
```

---

## Endpoints da API

**Base URL:** `http://localhost:8080/lista-tarefas/tarefa`

| Método | Rota | Descrição | Status de sucesso |
|---|---|---|---|
| `GET` | `/tarefa` | Lista tarefas com paginação | `200 OK` |
| `GET` | `/tarefa/{id}` | Busca tarefa por UUID | `200 OK` |
| `POST` | `/tarefa/registro` | Cria nova tarefa | `201 Created` |
| `PUT` | `/tarefa/{id}` | Atualiza título e/ou status | `200 OK` |
| `DELETE` | `/tarefa/{id}` | Remove tarefa permanentemente | `200 OK` |

### POST /tarefa/registro — criar tarefa

**Body:**
```json
{
  "titulo": "Revisar documentação do projeto"
}
```

O status é definido automaticamente como `PENDENTE` pelo backend.

**Resposta `201 Created`:**
```json
{
  "tarefaId": "a1b2c3d4-e5f6-...",
  "titulo": "Revisar documentação do projeto",
  "status": "PENDENTE",
  "dataCadastroTarefa": "2025-04-22T10:00:00",
  "dataAtualizacaoTarefa": "2025-04-22T10:00:00"
}
```

**Resposta `409 Conflict`** — título duplicado:
```
"ERRO, TAREFA JÁ EXISTENTE!"
```

### PUT /tarefa/{id} — atualizar tarefa

**Body:**
```json
{
  "titulo": "Revisar documentação do projeto",
  "status": "CONCLUIDA"
}
```

### Erros tratados

| Situação | Status HTTP |
|---|---|
| Tarefa não encontrada | `404 Not Found` |
| Título duplicado no cadastro | `409 Conflict` |
| Dados inválidos / campos obrigatórios ausentes | `400 Bad Request` |

---

## Frontend

O frontend foi desenvolvido em HTML5, CSS3 e JavaScript puro, sem frameworks ou bibliotecas externas.

**Funcionalidades entregues:**

- Listagem de tarefas com indicação visual de status (pendente / concluída)
- Formulário de criação com validação client-side
- Checkbox para alternar status — integrado ao `PUT` da API
- Botão de exclusão por tarefa — integrado ao `DELETE` da API
- Filtros por status: Todas / Pendentes / Concluídas (operação local no cache, sem novo fetch)
- Barra de carregamento durante requisições assíncronas
- Tratamento visual de erros da API (ex: título duplicado exibido no formulário)

**Organização do `script.js`:**

| Módulo | Responsabilidade |
|---|---|
| `CONFIG` | URL base e tradução de campos entre API e frontend |
| `TaskAPI` | Todas as chamadas `fetch` à API REST |
| `TaskStore` | Cache local das tarefas após cada resposta |
| `TaskUI` | Criação e atualização de elementos no DOM |
| `TaskApp` | Orquestrador: eventos, fluxo assíncrono e tratamento de erros |


# Kata 3 — Sistema Legado em Colapso

Nenhuma execução necessária. Leia o documento de análise:

```
kata-3/PLANO.md
```

---

# Kata 4 — Pipeline de Relatório

Este projeto implementa um pipeline de processamento de dados em Java, responsável por gerar relatórios consolidados e indicadores a partir de um conjunto de dados de entrada.

---

## Pré-requisitos

- Java 21 (JDK 21 ou superior)
- Terminal configurado com `javac` e `java`

---

## Compilação do Projeto

Antes de executar o sistema, compile os arquivos Java:

```bash
cd kata 4
javac DataPipeline.java Indicadores.java DataPipelineTest.java
```

---

## Comentários livres — o que eu faria diferente com mais tempo

**Kata 1**
- Adicionaria uma interface de simulação em tempo real, onde pacientes chegam dinamicamente e a fila é reordenada a cada inserção usando um heap de prioridade, tornando o algoritmo O(log n) por inserção em vez de O(n log n) por reordenação completa
- Implementaria persistência das filas e histórico de atendimentos com script SQL completo

**Kata 2**
- Adicionaria autenticação via Spring Security + JWT para suportar múltiplos usuários com filas de tarefas independentes
- Substituiria o frontend vanilla por React + TypeScript, alinhando com a stack da equipe
- Containerizaria o ambiente completo com Docker Compose (app + banco), eliminando a etapa manual de configuração do banco
- Adicionaria testes de integração com `@SpringBootTest` além dos testes unitários de serviço
- Implementaria logs estruturados e tratamento global de exceções com `@ControllerAdvice`

**Kata 3**
- Criaria um roadmap visual (ex: diagrama de Gantt simplificado) para ilustrar a sequência e dependência das ações propostas no plano técnico
- Proporia métricas de acompanhamento contínuo via ferramentas de observabilidade (ex: Prometheus + Grafana) para os RNFs identificados

**Kata 4**
- Substituiria os arquivos CSV de entrada por Parquet, reduzindo drasticamente o tempo de leitura para volumes grandes (10M+ linhas)
- Adicionaria suporte a execução incremental: processar apenas os registros novos desde a última execução, em vez de reprocessar tudo
- Implementaria alertas automáticos quando o volume de registros órfãos ultrapassasse um threshold configurável
- Cobriria 100% das funções de limpeza e transformação com testes unitários em Pytest

**Geral**
- Adicionaria um `docker-compose.yml` na raiz cobrindo todos os katas com serviços configurados, permitindo subir tudo com um único `docker-compose up`
- Organizaria os commits seguindo Conventional Commits desde o início, facilitando a leitura do histórico de evolução do projeto

---

*Agradeço a oportunidade e coloco-me à disposição para dúvidas.*  
*José Carlos Sabino Xavier — josecarlos.2019.nba@gmail.com — (81) 97314-0364*


