# Fila de Atendimento — API Clínica Médica

> API REST para gerenciamento inteligente de filas de atendimento médico com priorização automática baseada em urgência clínica, idade e ordem de chegada.

---

## Índice

- [Sobre o projeto](#sobre-o-projeto)
- [Regras de negócio](#regras-de-negócio)
- [Stack tecnológica](#stack-tecnológica)
- [Arquitetura](#arquitetura)
- [Como rodar localmente](#como-rodar-localmente)
- [Endpoints da API](#endpoints-da-api)
- [Como a prioridade é calculada](#como-a-prioridade-é-calculada)
- [Testes](#testes)
- [Decisões técnicas](#decisões-técnicas)

---

## Sobre o projeto

Este projeto resolve um problema real em ambientes clínicos: **organizar a fila de atendimento de forma justa e segura**, garantindo que pacientes em estado crítico sejam atendidos primeiro, sem deixar de respeitar a ordem de chegada entre pacientes de mesma prioridade.

A API permite cadastrar pacientes com seu nível de urgência declarado e retorna automaticamente a fila já ordenada com base nas regras clínicas definidas pela equipe médica.

---

## Regras de negócio

A ordenação da fila respeita a seguinte hierarquia:

| Prioridade | Nível de urgência |
|:---:|---|
| 1º | `CRÍTICA` — atendimento imediato |
| 2º | `ALTA` |
| 3º | `MÉDIA` |
| 4º | `BAIXA` |

**Regras de promoção automática:**

- Pacientes com **60 anos ou mais** e urgência `MÉDIA` são promovidos automaticamente para `ALTA`
- Pacientes **menores de 18 anos** sobem automaticamente **1 nível** de prioridade, independente da urgência original
- Em caso de **empate de urgência**, a ordem de chegada (FIFO) desempata
- O nível `CRÍTICA` é o teto máximo — nenhuma regra pode ultrapassá-lo

> **Exemplo:** Paciente de 15 anos com urgência `MÉDIA` → sobe 1 nível → urgência efetiva `ALTA`

---

## Stack tecnológica

| Tecnologia | Versão | Função |
|---|---|---|
| Java | 21 | Linguagem principal |
| Spring Boot | 3.x | Framework base |
| Spring Data JPA | — | Abstração do acesso a dados |
| Spring Web | — | Camada HTTP / REST |
| Spring Validation | — | Validação de entrada |
| Spring HATEOAS | — | Hypermedia na resposta da API |
| PostgreSQL | — | Banco de dados relacional |
| Hibernate | — | ORM / mapeamento objeto-relacional |
| SpringDoc (Swagger) | — | Documentação interativa da API |
| Maven | — | Gerenciamento de dependências e build |

---

## Arquitetura

O projeto segue arquitetura em camadas com separação clara de responsabilidades:

```
controller → service → repository → model
```

```
src/main/java/com/unimed/triagem/
│
├── controller/         # Recebe requisições HTTP, delega ao service
├── service/            # Regras de negócio e lógica de priorização
├── repository/         # Acesso ao banco via Spring Data JPA
├── model/              # Entidades JPA (Paciente, NivelUrgencia)
├── dto/                # Objetos de entrada e saída da API
├── exceptions/         # Tratamento de exceções da aplicação
├── enums/              # Enumerações do domínio (ex: níveis de urgência)
├── document/           # Configurações de documentação da API (Swagger / OpenAPI)
└── specification/      # Filtros dinâmicos com JPA Specifications
```

**Por que essa separação?**

- O `controller` não conhece regras de negócio — só faz HTTP
- O `service` não sabe nada de banco — só aplica lógica
- O `repository` só faz queries — sem regras embutidas
- Os `DTOs` protegem o modelo interno de exposição direta

---

## Como rodar localmente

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

## Como a prioridade é calculada

O cálculo ocorre no `service` no momento do cadastro ou atualização:

```
1. Recebe dataNasc e urgenciaOriginal
       ↓
2. Calcula a idade atual
       ↓
3. Aplica regra de idoso:
   idoso (60+) com MÉDIA → promove para ALTA
       ↓
4. Aplica regra de menor de idade:
   menor de 18 → sobe 1 nível (respeitando teto CRÍTICA)
       ↓
5. Define urgenciaEfetiva e persiste
       ↓
6. Ao consultar /fila-prioridade:
   ordena por urgenciaEfetiva DESC + horarioChegada ASC
```

**Tabela de exemplos:**

| Idade | Urgência original | Regra aplicada | Urgência efetiva |
|---|---|---|---|
| 70 anos | MÉDIA | Idoso → +1 | ALTA |
| 15 anos | MÉDIA | Menor → +1 | ALTA |
| 15 anos | ALTA | Menor → +1 | CRÍTICA |
| 15 anos | CRÍTICA | Menor → teto | CRÍTICA |
| 45 anos | ALTA | Nenhuma | ALTA |

---

## Testes

O projeto pode ser testado de três formas:

**1. Swagger UI** (recomendado para exploração)
```
http://localhost:8087/fila-ordenada/swagger-ui/index.html
```

**2. Postman**

Importe a collection disponível em:
```
postman/fila-atendimento.postman_collection.json
```

**3. Testes unitários (JUnit 5)**

```bash
mvn test
```

Os testes cobrem:
- Cálculo de urgência efetiva para cada regra isolada
- Interação entre regras (ex: menor de 18 com MÉDIA)
- Teto de urgência em CRÍTICA
- Ordenação FIFO para pacientes de mesma urgência

---

## Decisões técnicas

**Por que PostgreSQL e não H2 ou SQLite?**
PostgreSQL é o banco utilizado no ambiente de produção da equipe. Usar o mesmo banco elimina diferenças de comportamento entre desenvolvimento e produção.

**Por que Spring HATEOAS?**
Adiciona links de navegação (`_links`) nas respostas, tornando a API autodescritiva e mais fácil de consumir por clientes que não conhecem a estrutura prévia dos endpoints.

**Por que JPA Specifications para os filtros?**
Permite construir queries dinâmicas sem concatenação de strings. Cada filtro é um objeto isolado, combinável e testável separadamente.

**O que eu faria diferente com mais tempo:**
- Adicionar autenticação via Spring Security + JWT
- Separar o ambiente com Docker Compose (app + banco em containers)
- Aumentar a cobertura de testes com testes de integração
- Implementar paginação também no endpoint `/fila-prioridade`
- Adicionar histórico de atendimentos com timestamp de chamada e conclusão

---

*Projeto desenvolvido como parte do processo seletivo — Unimed Caruaru / TI 2026.*