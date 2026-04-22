import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Kata 4 — Indicadores Consolidados
 *
 * Calcula e exibe:
 *  1. Total de pedidos por status
 *  2. Ticket médio por estado
 *  3. % entregas no prazo vs. com atraso
 *  4. Top 3 cidades com maior volume de pedidos
 *  5. Média de atraso para pedidos atrasados
 */
public class Indicadores {

    public static void calcular(List<Map<String, String>> dados, String outputDir)
            throws IOException {

        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════════════════════════╗\n");
        sb.append("║              INDICADORES CONSOLIDADOS                ║\n");
        sb.append("╚══════════════════════════════════════════════════════╝\n\n");

        // ── 1. Total de pedidos por status ──────────────────────────────────
        sb.append("── 1. Pedidos por Status ─────────────────────────────\n");
        Map<String, Long> porStatus = dados.stream()
                .collect(Collectors.groupingBy(
                        d -> normalizeStatus(d.getOrDefault("status_pedido", "desconhecido")),
                        Collectors.counting()));
        porStatus.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> sb.append(String.format("  %-20s : %d%n", e.getKey(), e.getValue())));
        sb.append(String.format("  %-20s : %d%n%n", "TOTAL", dados.size()));

        // ── 2. Ticket médio por estado ──────────────────────────────────────
        sb.append("── 2. Ticket Médio por Estado ───────────────────────\n");
        Map<String, DoubleSummaryStatistics> statsPorEstado = dados.stream()
                .filter(d -> !DataPipeline.isBlank(d.get("estado")))
                .collect(Collectors.groupingBy(
                        d -> d.get("estado"),
                        Collectors.summarizingDouble(d -> parseValor(d.get("valor_total")))));
        statsPorEstado.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sb.append(String.format(
                        "  %s  →  ticket médio: R$ %9.2f  (total: R$ %,.2f | pedidos: %d)%n",
                        e.getKey(),
                        e.getValue().getAverage(),
                        e.getValue().getSum(),
                        e.getValue().getCount())));
        sb.append("\n");

        // ── 3. % entregas no prazo vs. atrasadas ────────────────────────────
        sb.append("── 3. Pontualidade das Entregas ─────────────────────\n");
        List<Map<String, String>> comEntrega = dados.stream()
                .filter(d -> !DataPipeline.isBlank(d.get("atraso_dias")))
                .collect(Collectors.toList());

        long noPrazo    = comEntrega.stream().filter(d -> parseAtraso(d) <= 0).count();
        long atrasados  = comEntrega.stream().filter(d -> parseAtraso(d) >  0).count();
        long semEntrega = dados.size() - comEntrega.size();

        double total = comEntrega.size();
        sb.append(String.format("  No prazo / antecipados : %d  (%.1f%%)%n",
                noPrazo,   total > 0 ? 100.0 * noPrazo  / total : 0));
        sb.append(String.format("  Atrasados              : %d  (%.1f%%)%n",
                atrasados, total > 0 ? 100.0 * atrasados / total : 0));
        sb.append(String.format("  Sem data de entrega    : %d%n%n", semEntrega));

        // ── 4. Top 3 cidades por volume ─────────────────────────────────────
        sb.append("── 4. Top 3 Cidades por Volume de Pedidos ──────────\n");
        dados.stream()
                .filter(d -> !DataPipeline.isBlank(d.get("cidade_normalizada")))
                .collect(Collectors.groupingBy(d -> d.get("cidade_normalizada"), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(3)
                .forEach(e -> sb.append(String.format("  %-20s : %d pedidos%n",
                        e.getKey(), e.getValue())));
        sb.append("\n");

        // ── 5. Média de atraso (apenas atrasados) ───────────────────────────
        sb.append("── 5. Média de Atraso (pedidos atrasados) ───────────\n");
        OptionalDouble mediaAtraso = comEntrega.stream()
                .mapToLong(Indicadores::parseAtraso)
                .filter(v -> v > 0)
                .average();
        if (mediaAtraso.isPresent())
            sb.append(String.format("  Média de atraso : %.1f dias%n%n", mediaAtraso.getAsDouble()));
        else
            sb.append("  Nenhum pedido atrasado encontrado.\n\n");

        // ── Saída ────────────────────────────────────────────────────────────
        String resultado = sb.toString();
        System.out.println("\n" + resultado);

        String indicadoresPath = outputDir + File.separator + "indicadores.txt";
        Files.writeString(Path.of(indicadoresPath), resultado);
        System.out.println("✔ indicadores.txt salvo em: " + indicadoresPath);
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private static double parseValor(String s) {
        if (DataPipeline.isBlank(s)) return 0.0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0.0; }
    }

    private static long parseAtraso(Map<String, String> d) {
        String s = d.getOrDefault("atraso_dias", "");
        if (DataPipeline.isBlank(s)) return 0;
        try { return Long.parseLong(s); } catch (NumberFormatException e) { return 0; }
    }

    private static String normalizeStatus(String s) {
        return DataPipeline.isBlank(s) ? "desconhecido" : s.trim().toLowerCase();
    }
}
