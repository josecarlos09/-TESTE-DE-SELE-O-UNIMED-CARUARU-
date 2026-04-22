# Kata 2 — Painel de Gestão de Tarefas

> Sistema web fullstack para gerenciamento de tarefas do dia a dia. Inclui API REST em Java com Spring Boot e frontend integrado em HTML5, CSS3 e JavaScript puro.

---

## Índice

- [Sobre o projeto](#sobre-o-projeto)
- [Stack tecnológica](#stack-tecnológica)
- [Arquitetura da solução](#arquitetura-da-solução)
- [Como rodar o projeto](#como-rodar-o-projeto)
- [Endpoints da API](#endpoints-da-api)
- [Frontend](#frontend)

---

## Sobre o projeto

Este kata implementa um painel de gestão de tarefas a partir de um requisito informal fornecido pelo cliente interno. A análise de requisitos, as ambiguidades identificadas e as decisões tomadas antes da implementação estão documentadas em `REQUISITOS.md`. As decisões de arquitetura e engenharia estão em `ENGENHARIA.md`.

O foco principal é **simplicidade com clareza funcional**: o sistema permite criar, listar, concluir, reverter e excluir tarefas, com filtro por status e interface integrada ao backend.

---

## Stack tecnológica

| Tecnologia | Versão | Função |
|---|---|---|
| Java | 21 | Linguagem principal do backend |
| Spring Boot | 3.x | Framework base para a API REST |
| Spring Web | — | Mapeamento de rotas e controle HTTP |
| Spring Data JPA | — | Abstração de acesso ao banco de dados |
| Spring HATEOAS | — | Links de navegação nas respostas da API |
| Spring Validation | — | Validação de entrada nos endpoints |
| PostgreSQL | 17 | Banco de dados relacional |
| Hibernate | — | ORM e mapeamento objeto-relacional |
| SpringDoc (Swagger) | — | Documentação interativa da API |
| Maven | — | Gerenciamento de dependências e build |
| HTML5 / CSS3 / JavaScript | — | Frontend sem frameworks externos |

**Por que PostgreSQL?**
PostgreSQL é o banco utilizado no ambiente real da equipe. Usar o mesmo banco elimina diferenças de comportamento entre desenvolvimento e produção, e garante que o projeto foi construído para um ambiente real, não apenas para demonstração.

---

## Arquitetura da solução

```
kata-2/
│
├── REQUISITOS.md        ← Parte A — análise de requisitos antes do código
├── README.md            ← Este arquivo — visão geral, stack e execução
├── ENGENHARIA.md        ← Parte D — decisões de arquitetura e engenharia
├── backend/             ← API REST Spring Boot
└── frontend/            ← Interface web HTML/CSS/JS
```

O backend segue arquitetura em camadas:

```
controller → service → repository → model
```

```
src/main/java/com/kata_2/lista_tarefas/
│
├── config/
│   └── CorsConfig.java             # Configuração global de CORS
│
├── controller/
│   └── TarefaController.java       # Recebe HTTP, delega ao service
│
├── service/
│   ├── TarefaService.java          # Interface do contrato
│   └── impl/
│       └── TarefaServiceImpl.java  # Regras de negócio
│
├── repository/
│   └── TarefaRepository.java       # Acesso ao banco via Spring Data JPA
│
├── model/
│   └── TarefaModel.java            # Entidade JPA — tabela TB_TAREFA
│
├── dto/
│   └── TarefaRecordDTO.java        # Contrato público da API
│
├── enums/
│   └── StatusTarefa.java           # PENDENTE | CONCLUIDA
│
└── exception/
    └── NotFoundException.java      # Exceção para recurso não encontrado
```

---

## Como rodar o projeto

### Pré-requisitos

- Java 21+
- Maven 3.8+
- PostgreSQL 17

### 1. Criar o banco de dados

```sql
CREATE DATABASE "lista-tarefas";
```

As tabelas são criadas automaticamente pelo Hibernate (`ddl-auto: update`).

### 2. Verificar as credenciais

Em `backend/src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/lista-tarefas
    username: postgres
    password: sua_senha
```

### 3. Subir o backend

```bash
cd kata-2/backend
mvn spring-boot:run
```

A API estará disponível em:
```
http://localhost:8080/lista-tarefas/
```

### 4. Abrir o frontend

Abra diretamente no navegador:
```
kata-2/frontend/index.html
```

Não é necessário servidor para o frontend — ele consome a API via `fetch`.

### 5. Documentação interativa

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
