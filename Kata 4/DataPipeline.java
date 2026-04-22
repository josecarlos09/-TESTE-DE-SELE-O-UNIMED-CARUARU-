import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.stream.*;

/**
 * Kata 4 — Pipeline de Relatório
 *
 * Fluxo:
 *  1. Lê pedidos.csv, clientes.csv, entregas.csv
 *  2. Aplica limpeza e normalização em cada fonte
 *  3. Faz join (pedido ← cliente, pedido ← entrega)
 *  4. Remove registros órfãos de entregas
 *  5. Calcula atraso_dias
 *  6. Exporta output/consolidado.csv
 *  7. Delega cálculo de indicadores para Indicadores.java
 */
public class DataPipeline {

    // ── Formatos de data aceitos ────────────────────────────────────────────
    static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"),
            DateTimeFormatter.ofPattern("d/M/yyyy")
    );

    // ── Mapa de normalização de cidades ────────────────────────────────────
    // Chave: lowercase sem acentos irrelevantes → Valor: forma canônica
    static final Map<String, String> CIDADE_CANONICA = new HashMap<>();
    static {
        // São Paulo
        for (String v : List.of("sao paulo", "são paulo", "SAO PAULO", "Sao Paulo"))
            CIDADE_CANONICA.put(v.toLowerCase(), "São Paulo");
        // Rio de Janeiro
        for (String v : List.of("rio de janeiro", "RIO DE JANEIRO", "rio de janeiro",
                                "Rio De Janeiro", "rio janeiro"))
            CIDADE_CANONICA.put(v.toLowerCase(), "Rio de Janeiro");
        // Belo Horizonte
        for (String v : List.of("belo horizonte", "BELO HORIZONTE", "bh"))
            CIDADE_CANONICA.put(v.toLowerCase(), "Belo Horizonte");
        // Curitiba
        for (String v : List.of("curitiba", "CURITIBA"))
            CIDADE_CANONICA.put(v.toLowerCase(), "Curitiba");
        // Salvador
        for (String v : List.of("salvador", "SALVADOR"))
            CIDADE_CANONICA.put(v.toLowerCase(), "Salvador");
        // Porto Alegre
        for (String v : List.of("porto alegre", "PORTO ALEGRE", "porto alegre"))
            CIDADE_CANONICA.put(v.toLowerCase(), "Porto Alegre");
    }

    // ───────────────────────────────────────────────────────────────────────
    public static void main(String[] args) throws IOException {
        String workDir   = System.getProperty("user.dir");
        String dataDir   = args.length > 0 ? args[0] : workDir + File.separator + "data";
        String outputDir = args.length > 1 ? args[1] : workDir + File.separator + "output";

        Files.createDirectories(Path.of(outputDir));

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   KATA-4: Pipeline de Relatório      ║");
        System.out.println("╚══════════════════════════════════════╝\n");
        System.out.println("  data   → " + dataDir);
        System.out.println("  output → " + outputDir + "\n");

        // ── 1. LEITURA ──────────────────────────────────────────────────────
        List<Map<String, String>> pedidos  = readCsv(dataDir + File.separator + "pedidos.csv");
        List<Map<String, String>> clientes = readCsv(dataDir + File.separator + "clientes.csv");
        List<Map<String, String>> entregas = readCsv(dataDir + File.separator + "entregas.csv");

        System.out.printf("Lidos (brutos): %d pedidos | %d clientes | %d entregas%n%n",
                pedidos.size(), clientes.size(), entregas.size());

        // ── 2. LIMPEZA ──────────────────────────────────────────────────────
        System.out.println("── Limpeza ──────────────────────────────────────────");
        LimpezaResultado resPedidos  = limparPedidos(pedidos);
        LimpezaResultado resClientes = limparClientes(clientes);
        LimpezaResultado resEntregas = limparEntregas(entregas);

        pedidos  = resPedidos.dados;
        clientes = resClientes.dados;
        entregas = resEntregas.dados;

        System.out.printf("  pedidos  válidos: %d (descartados: %d)%n",
                pedidos.size(),  resPedidos.descartados);
        System.out.printf("  clientes válidos: %d (descartados: %d)%n",
                clientes.size(), resClientes.descartados);
        System.out.printf("  entregas válidas: %d (descartados: %d)%n%n",
                entregas.size(), resEntregas.descartados);

        // ── 3. REMOÇÃO DE ÓRFÃOS ────────────────────────────────────────────
        Set<String> idsPedidos = pedidos.stream()
                .map(p -> p.get("id_pedido")).collect(Collectors.toSet());

        List<Map<String, String>> entregasLimpas = entregas.stream()
                .filter(e -> idsPedidos.contains(e.get("id_pedido")))
                .collect(Collectors.toList());

        long orfaos = entregas.size() - entregasLimpas.size();
        System.out.printf("── Remoção de órfãos ─────────────────────────────────%n");
        System.out.printf("  entregas descartadas (id_pedido inexistente): %d%n%n", orfaos);

        // ── 4. CONSOLIDAÇÃO (JOIN) ───────────────────────────────────────────
        List<Map<String, String>> consolidado = consolidar(pedidos, clientes, entregasLimpas);
        System.out.printf("── Consolidado ───────────────────────────────────────%n");
        System.out.printf("  registros finais: %d%n%n", consolidado.size());

        // ── 5. EXPORTAÇÃO ────────────────────────────────────────────────────
        String consolidadoPath = outputDir + File.separator + "consolidado.csv";
        writeCsv(consolidado, consolidadoPath);
        System.out.println("✔ consolidado.csv salvo em: " + consolidadoPath);

        // ── 6. INDICADORES ───────────────────────────────────────────────────
        Indicadores.calcular(consolidado, outputDir);
    }

    // ══════════════════════════════════════════════════════════════════════
    // LEITURA
    // ══════════════════════════════════════════════════════════════════════

    public static List<Map<String, String>> readCsv(String path) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(path));
        if (lines.isEmpty()) return List.of();

        String[] headers = splitCsvLine(lines.get(0));
        for (int i = 0; i < headers.length; i++) headers[i] = headers[i].trim();

        List<Map<String, String>> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            String[] vals = splitCsvLine(line);
            Map<String, String> row = new LinkedHashMap<>();
            for (int j = 0; j < headers.length; j++)
                row.put(headers[j], j < vals.length ? vals[j].trim() : "");
            rows.add(row);
        }
        return rows;
    }

    /** Parser de linha CSV que respeita campos entre aspas. */
    static String[] splitCsvLine(String line) {
        List<String> tokens = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder sb = new StringBuilder();
        for (char c : line.toCharArray()) {
            if      (c == '"')           { inQuotes = !inQuotes; }
            else if (c == ',' && !inQuotes) { tokens.add(sb.toString()); sb.setLength(0); }
            else                            { sb.append(c); }
        }
        tokens.add(sb.toString());
        return tokens.toArray(new String[0]);
    }

    // ══════════════════════════════════════════════════════════════════════
    // LIMPEZA
    // ══════════════════════════════════════════════════════════════════════

    static LimpezaResultado limparPedidos(List<Map<String, String>> rows) {
        List<Map<String, String>> result = new ArrayList<>();
        int descartados = 0;
        for (Map<String, String> row : rows) {
            String id        = row.get("id_pedido");
            String idCliente = row.get("id_cliente");
            String valorRaw  = row.get("valor_total");
            String dataRaw   = row.get("data_pedido");

            // Campo obrigatório: id_pedido e id_cliente
            if (isBlank(id) || isBlank(idCliente)) {
                System.out.printf("    [PEDIDO DESCARTADO] id_pedido/id_cliente nulo → %s%n", row);
                descartados++; continue;
            }

            // Normaliza data — descarta se inválida
            String data = normalizarData(dataRaw);
            if (isBlank(data)) {
                System.out.printf("    [PEDIDO DESCARTADO] data inválida '%s' → %s%n", dataRaw, id);
                descartados++; continue;
            }

            // Normaliza valor — define 0.00 se inválido (não descarta)
            String valor = normalizarValor(valorRaw);
            if (isBlank(valor)) {
                System.out.printf("    [PEDIDO AVISO] valor inválido '%s' em %s → definido 0.00%n", valorRaw, id);
                valor = "0.00";
            }

            Map<String, String> clean = new LinkedHashMap<>(row);
            clean.put("data_pedido", data);
            clean.put("valor_total", valor);
            result.add(clean);
        }
        return new LimpezaResultado(result, descartados);
    }

    static LimpezaResultado limparClientes(List<Map<String, String>> rows) {
        List<Map<String, String>> result = new ArrayList<>();
        int descartados = 0;
        for (Map<String, String> row : rows) {
            if (isBlank(row.get("id_cliente"))) { descartados++; continue; }
            Map<String, String> clean = new LinkedHashMap<>(row);
            clean.put("nome",   isBlank(row.get("nome")) ? "DESCONHECIDO" : row.get("nome").trim());
            clean.put("cidade", normalizarCidade(row.get("cidade")));
            clean.put("estado", isBlank(row.get("estado")) ? "" : row.get("estado").trim().toUpperCase());
            result.add(clean);
        }
        return new LimpezaResultado(result, descartados);
    }

    static LimpezaResultado limparEntregas(List<Map<String, String>> rows) {
        List<Map<String, String>> result = new ArrayList<>();
        int descartados = 0;
        for (Map<String, String> row : rows) {
            if (isBlank(row.get("id_pedido"))) { descartados++; continue; }
            Map<String, String> clean = new LinkedHashMap<>(row);
            clean.put("data_prevista",  normalizarData(row.get("data_prevista")));
            clean.put("data_realizada", normalizarData(row.get("data_realizada")));
            result.add(clean);
        }
        return new LimpezaResultado(result, descartados);
    }

    // ══════════════════════════════════════════════════════════════════════
    // CONSOLIDAÇÃO (LEFT JOIN: pedido ← cliente, pedido ← entrega)
    // ══════════════════════════════════════════════════════════════════════

    static List<Map<String, String>> consolidar(
            List<Map<String, String>> pedidos,
            List<Map<String, String>> clientes,
            List<Map<String, String>> entregas) {

        // Índices por chave para O(1) lookup
        Map<String, Map<String, String>> clienteIdx = clientes.stream()
                .collect(Collectors.toMap(c -> c.get("id_cliente"), c -> c, (a, b) -> a));

        Map<String, Map<String, String>> entregaIdx = entregas.stream()
                .collect(Collectors.toMap(e -> e.get("id_pedido"), e -> e, (a, b) -> a));

        List<Map<String, String>> result = new ArrayList<>();
        for (Map<String, String> pedido : pedidos) {
            String idPedido  = pedido.get("id_pedido");
            String idCliente = pedido.get("id_cliente");

            Map<String, String> cliente = clienteIdx.getOrDefault(idCliente, Map.of());
            Map<String, String> entrega = entregaIdx.getOrDefault(idPedido,  Map.of());

            String dataPrevista  = entrega.getOrDefault("data_prevista",  "");
            String dataRealizada = entrega.getOrDefault("data_realizada", "");

            Map<String, String> row = new LinkedHashMap<>();
            row.put("id_pedido",              idPedido);
            row.put("nome_cliente",           cliente.getOrDefault("nome",   "DESCONHECIDO"));
            row.put("cidade_normalizada",     cliente.getOrDefault("cidade", ""));
            row.put("estado",                 cliente.getOrDefault("estado", ""));
            row.put("valor_total",            pedido.get("valor_total"));
            row.put("status_pedido",          pedido.getOrDefault("status", ""));
            row.put("data_pedido",            pedido.getOrDefault("data_pedido", ""));
            row.put("data_prevista_entrega",  dataPrevista);
            row.put("data_realizada_entrega", dataRealizada);
            row.put("atraso_dias",            calcularAtraso(dataPrevista, dataRealizada));
            row.put("status_entrega",         entrega.getOrDefault("status_entrega", ""));
            result.add(row);
        }
        return result;
    }

    // ══════════════════════════════════════════════════════════════════════
    // HELPERS DE NORMALIZAÇÃO
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Normaliza datas nos formatos aceitos para ISO yyyy-MM-dd.
     * Retorna "" se não conseguir parsear.
     */
    public static String normalizarData(String raw) {
        if (isBlank(raw)) return "";
        String s = raw.trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try { return LocalDate.parse(s, fmt).format(DateTimeFormatter.ISO_LOCAL_DATE); }
            catch (Exception ignored) {}
        }
        return "";
    }

    /**
     * Normaliza valores monetários.
     * Detecta formato BR ("1.250,50") vs US/neutro ("1250.50") pela presença de vírgula.
     * Retorna "" se não for um número válido.
     */
    public static String normalizarValor(String raw) {
        if (isBlank(raw)) return "";
        String s = raw.trim();
        String normalized = s.contains(",")
                ? s.replace(".", "").replace(",", ".")   // BR: remove milhar, troca decimal
                : s.replace(",", "");                     // US: remove milhar
        try {
            return String.format(Locale.US, "%.2f", Double.parseDouble(normalized));
        } catch (NumberFormatException e) {
            return "";
        }
    }

    /**
     * Normaliza nomes de cidades para forma canônica.
     * Primeiro tenta o mapa estático; se não achar, aplica Title Case simples.
     */
    public static String normalizarCidade(String raw) {
        if (isBlank(raw)) return "";
        String key = raw.trim().toLowerCase();
        if (CIDADE_CANONICA.containsKey(key)) return CIDADE_CANONICA.get(key);
        // Title Case genérico como fallback
        return Arrays.stream(raw.trim().split("\\s+"))
                .map(w -> w.isEmpty() ? w
                        : Character.toUpperCase(w.charAt(0)) + w.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }

    /**
     * Calcula atraso em dias entre data prevista e realizada.
     * Negativo = antecipado; positivo = atrasado; "" = não entregue.
     */
    public static String calcularAtraso(String prevista, String realizada) {
        if (isBlank(prevista) || isBlank(realizada)) return "";
        try {
            long diff = LocalDate.parse(realizada).toEpochDay()
                      - LocalDate.parse(prevista).toEpochDay();
            return String.valueOf(diff);
        } catch (Exception e) { return ""; }
    }

    // ══════════════════════════════════════════════════════════════════════
    // I/O
    // ══════════════════════════════════════════════════════════════════════

    public static void writeCsv(List<Map<String, String>> rows, String path) throws IOException {
        if (rows.isEmpty()) { System.out.println("[AVISO] Nada a exportar."); return; }
        List<String> headers = new ArrayList<>(rows.get(0).keySet());
        StringBuilder sb = new StringBuilder(String.join(",", headers)).append("\n");
        for (Map<String, String> row : rows)
            sb.append(headers.stream().map(h -> escapeCsv(row.getOrDefault(h, "")))
                    .collect(Collectors.joining(","))).append("\n");
        Files.writeString(Path.of(path), sb.toString());
    }

    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n"))
            return "\"" + value.replace("\"", "\"\"") + "\"";
        return value;
    }

    // ══════════════════════════════════════════════════════════════════════
    // UTILITÁRIOS
    // ══════════════════════════════════════════════════════════════════════

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Resultado de uma etapa de limpeza: dados válidos + contagem de descartados. */
    record LimpezaResultado(List<Map<String, String>> dados, int descartados) {}
}
