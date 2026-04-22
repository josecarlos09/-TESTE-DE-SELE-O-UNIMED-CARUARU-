# ANALISE.md — Kata 4: Pipeline de Relatório

---

## 1. Principais decisões de tratamento

### Registros órfãos em `entregas.csv`
Registros de entregas cujo `id_pedido` não existe em `pedidos.csv` foram **removidos silenciosamente** após a etapa de limpeza. A decisão foi não descartar na limpeza (que não tem contexto de outros arquivos), mas sim em uma etapa explícita de "remoção de órfãos" antes do join — isso mantém a responsabilidade de cada etapa bem definida e facilita auditoria (o pipeline imprime a contagem de órfãos removidos).

**Alternativa considerada e rejeitada:** manter os órfãos em um arquivo de quarentena (`output/entregas_orfas.csv`). Foi considerado desnecessário para este contexto, mas seria a abordagem correta em produção onde os dados de entrega precisam ser reconciliados posteriormente.

### Valores monetários inválidos
Pedidos com `valor_total` não parseável (ex.: `"INVALIDO"`) **são mantidos** no pipeline com `valor_total = 0.00`. A decisão de não descartar foi intencional: um pedido existiu e pode ter dados de entrega relevantes — removê-lo distorceria métricas de pontualidade. O valor zero é identificável nos relatórios e pode ser corrigido manualmente.

**Pedidos com `id_pedido` ou `id_cliente` nulos são descartados** — esses campos são chaves que tornam o registro irrecuperável para qualquer join útil.

### Datas inválidas
Pedidos com `data_pedido` não parseável são **descartados**. A data é essencial para qualquer análise temporal e não há valor padrão razoável para substituir. Já datas de entrega inválidas em `entregas.csv` são definidas como `""` (string vazia), pois a entrega pode existir mas ainda não ter acontecido — nesse caso `atraso_dias` fica vazio (nulo semântico).

### Normalização de cidades
Implementado um mapa estático de variações conhecidas (`sao paulo`, `SAO PAULO`, `são paulo` → `São Paulo`) com um fallback de **Title Case genérico** para cidades não mapeadas. Essa abordagem:
- Garante consistência para as cidades mais relevantes do dataset (que são conhecidas a priori).
- Não silencia cidades desconhecidas — elas aparecem normalizadas no consolidado e podem ser adicionadas ao mapa em iterações futuras.

**Alternativa:** usar uma biblioteca de fuzzy matching (ex.: Apache Commons Text com `LevenshteinDistance`). Descartada por adicionar dependência externa sem ganho significativo para o tamanho do dataset atual.

### Formato de valores monetários (BR vs. US)
A heurística adotada: **se o valor contém vírgula, assume formato BR** (remove pontos de milhar, troca vírgula por ponto decimal); caso contrário, assume formato US/neutro. Isso cobre os casos `"1.250,00"` e `350.50` sem ambiguidade. A string `"89,90"` (sem ponto de milhar) também é corretamente tratada como BR → `89.90`.

**Limitação conhecida:** o valor `"1,250"` seria tratado como BR (`1250`) quando poderia ser US (`1.25`). Para um pipeline de produção, o formato correto deveria ser especificado na documentação da fonte de dados.

---

## 2. O pipeline é idempotente?

**Sim.** Rodá-lo N vezes sobre os mesmos arquivos de entrada produz exatamente o mesmo `consolidado.csv` e `indicadores.txt`.

**Justificativa técnica:**

- **Todas as transformações são funções puras** sem efeito colateral: `normalizarData`, `normalizarValor`, `normalizarCidade` e `calcularAtraso` sempre retornam o mesmo resultado para a mesma entrada.
- **A saída é sobrescrita a cada execução** via `Files.writeString` (sem append). Não há acumulação de dados entre execuções.
- **Não há dependência de estado externo** (banco de dados, variáveis de ambiente, hora atual). O pipeline lê apenas os CSVs de entrada.
- **Os joins usam `(a, b) -> a`** como merge function nos `Collectors.toMap`, garantindo que duplicatas sejam resolvidas de forma determinística (sempre a primeira ocorrência), não aleatória.

**Potencial violação:** se os arquivos de entrada mudarem entre execuções, a saída muda — isso é esperado e não viola a definição de idempotência (que se refere a execuções com a **mesma entrada**).

---

## 3. Pipeline com 10 milhões de linhas por dia: o que mudaria?

### Problema central: memória
A implementação atual carrega todos os registros em `List<Map<String, String>>` na heap JVM. Com 10 M de linhas e ~5 campos por registro (~200 bytes/linha), isso equivale a ~2 GB só para pedidos — inviável sem tuning agressivo de JVM.

### Mudanças de abordagem

**1. Processamento em streaming com buffer**
Substituir `Files.readAllLines` por `Files.lines` (stream lazy) e processar em micro-batches de 10.000–50.000 registros, acumulando em memória apenas o batch corrente. O join requereria um pré-processamento: construir os índices de clientes e entregas primeiro (são menores), depois fazer stream dos pedidos.

**2. Banco de dados em vez de CSV intermediário**
Para 10 M de linhas, o join em memória via `HashMap` ainda é eficiente (O(1) por lookup), mas a persistência em CSV torna-se gargalo de I/O. Usar um banco colunar embarcado (ex.: DuckDB) ou um data warehouse (BigQuery, Redshift) para armazenar o consolidado e executar as agregações de indicadores via SQL — que é otimizado para isso.

**3. Paralelização**
O pipeline é embarassingly parallel por pedido (cada linha de pedido é independente). Com `parallelStream()` e particionamento dos CSVs de entrada em chunks, seria possível usar todos os cores disponíveis. Em ambientes distribuídos, Apache Spark ou Flink seriam as ferramentas adequadas.

**4. Formato de dados eficiente**
Substituir CSV por **Parquet** ou **Avro** como formato de entrada/saída: compressão de 5–10×, leitura colunar (só carrega as colunas necessárias) e suporte nativo a schema — eliminando todo o código de parsing e normalização de tipos.

**5. Idempotência e reprocessamento incremental**
Com chegada diária, implementar **processamento incremental** baseado em `data_pedido`: só reprocessar os registros alterados ou novos, usando um controle de watermark (ex.: "último `id_pedido` processado" ou "última data de execução").

**6. Observabilidade**
Em escala, o pipeline precisaria de: métricas de throughput (registros/segundo), alertas para taxas de descarte acima do esperado, dead-letter queue para registros inválidos, e rastreabilidade de linhagem (qual versão do código processou qual arquivo).

---

## 4. Testes que eu escreveria

### Testes unitários (já implementados em `DataPipelineTest.java`)
Cobrem os helpers puros de transformação sem I/O:

- `normalizarData`: formatos ISO, BR, timestamp, inválido, nulo.
- `normalizarValor`: formato BR com milhar, BR simples, US, inteiro, inválido, nulo.
- `normalizarCidade`: lowercase, uppercase, título misto, cidade desconhecida (title case), nulo.
- `calcularAtraso`: positivo, negativo, zero, sem data realizada, sem data prevista.
- `splitCsvLine`: campo simples, campo com aspas, campo com vírgula dentro de aspas.
- `limparPedidos`: descarte por `id_pedido` nulo, descarte por data inválida, manutenção com valor inválido (→ 0.00).

### Testes de integração (a implementar)
Verificam o pipeline completo lendo/escrevendo arquivos reais:

- **Pipeline completo com dataset mínimo**: 3 pedidos × 2 clientes × 2 entregas (1 órfã) → verifica número de linhas no consolidado, presença de colunas, ausência da entrega órfã.
- **Idempotência**: rodar o pipeline duas vezes sobre os mesmos CSVs e comparar byte-a-byte os arquivos de saída.
- **Consolidado correto para pedido conhecido**: verificar que P001 com cliente C001 e entrega E001 gera a linha esperada com todos os campos corretos.
- **Indicadores com dataset controlado**: dataset de 4 pedidos com valores conhecidos → verificar ticket médio, % de atraso, top cidade.

### Testes de contrato (property-based)
Para os helpers de normalização, verificar propriedades que devem valer para qualquer entrada:

- `normalizarData(normalizarData(x)) == normalizarData(x)` (idempotente).
- `normalizarValor` retorna string parseável como `Double` ou string vazia.
- `normalizarCidade` nunca retorna string com letras maiúsculas consecutivas (violação de Title Case).
- `calcularAtraso(d, d) == "0"` para qualquer data válida `d`.

### Testes de regressão com dados reais anonimizados
Manter um snapshot do consolidado gerado a partir de um dataset de referência. A cada mudança no pipeline, re-gerar e comparar com o snapshot — qualquer diferença exige revisão explícita do snapshot (mudança intencional) ou é um bug.
