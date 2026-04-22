import java.util.*;

/**
 * Kata 4 — Testes unitários do DataPipeline
 *
 * Sem dependência de framework: executa com  `java DataPipelineTest`
 * Cada test_*() lança AssertionError se falhar.
 */
public class DataPipelineTest {

    static int passed = 0;
    static int failed = 0;

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   KATA-4: Testes Unitários           ║");
        System.out.println("╚══════════════════════════════════════╝\n");

        // normalizarData
        run("data_iso",            DataPipelineTest::test_data_iso);
        run("data_br",             DataPipelineTest::test_data_br);
        run("data_timestamp",      DataPipelineTest::test_data_timestamp);
        run("data_invalida",       DataPipelineTest::test_data_invalida);
        run("data_nula",           DataPipelineTest::test_data_nula);

        // normalizarValor
        run("valor_us",            DataPipelineTest::test_valor_us);
        run("valor_br_milhar",     DataPipelineTest::test_valor_br_milhar);
        run("valor_br_simples",    DataPipelineTest::test_valor_br_simples);
        run("valor_invalido",      DataPipelineTest::test_valor_invalido);
        run("valor_nulo",          DataPipelineTest::test_valor_nulo);
        run("valor_inteiro",       DataPipelineTest::test_valor_inteiro);

        // normalizarCidade
        run("cidade_lowercase",    DataPipelineTest::test_cidade_lowercase);
        run("cidade_uppercase",    DataPipelineTest::test_cidade_uppercase);
        run("cidade_misto",        DataPipelineTest::test_cidade_misto);
        run("cidade_desconhecida", DataPipelineTest::test_cidade_desconhecida);
        run("cidade_nula",         DataPipelineTest::test_cidade_nula);

        // calcularAtraso
        run("atraso_positivo",     DataPipelineTest::test_atraso_positivo);
        run("atraso_negativo",     DataPipelineTest::test_atraso_negativo);
        run("atraso_zero",         DataPipelineTest::test_atraso_zero);
        run("atraso_sem_realizada",DataPipelineTest::test_atraso_sem_realizada);
        run("atraso_sem_prevista", DataPipelineTest::test_atraso_sem_prevista);

        // splitCsvLine
        run("csv_aspas",           DataPipelineTest::test_csv_aspas);
        run("csv_simples",         DataPipelineTest::test_csv_simples);
        run("csv_virgula_valor",   DataPipelineTest::test_csv_virgula_valor);

        // Limpeza de pedidos
        run("limpar_id_nulo",      DataPipelineTest::test_limpar_id_nulo);
        run("limpar_data_invalida",DataPipelineTest::test_limpar_data_invalida);
        run("limpar_valor_invalido_mantem", DataPipelineTest::test_limpar_valor_invalido_mantem);

        System.out.println("\n──────────────────────────────────────");
        System.out.printf("  Resultado: %d passaram | %d falharam%n", passed, failed);
        System.out.println("──────────────────────────────────────");
        if (failed > 0) System.exit(1);
    }

    // ── Runner ───────────────────────────────────────────────────────────────

    static void run(String name, Runnable test) {
        try {
            test.run();
            System.out.printf("  ✔ %-35s PASSOU%n", name);
            passed++;
        } catch (AssertionError e) {
            System.out.printf("  ✘ %-35s FALHOU → %s%n", name, e.getMessage());
            failed++;
        }
    }

    static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("esperado='" + expected + "' obtido='" + actual + "'");
    }

    static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    // ── normalizarData ───────────────────────────────────────────────────────

    static void test_data_iso()       { assertEquals("2024-01-15", DataPipeline.normalizarData("2024-01-15")); }
    static void test_data_br()        { assertEquals("2024-01-15", DataPipeline.normalizarData("15/01/2024")); }
    static void test_data_timestamp() { assertEquals("2024-01-15", DataPipeline.normalizarData("2024-01-15T14:30:00")); }
    static void test_data_invalida()  { assertEquals("",           DataPipeline.normalizarData("DATA-INVALIDA")); }
    static void test_data_nula()      { assertEquals("",           DataPipeline.normalizarData(null)); }

    // ── normalizarValor ──────────────────────────────────────────────────────

    static void test_valor_us()        { assertEquals("350.50",   DataPipeline.normalizarValor("350.50")); }
    static void test_valor_br_milhar() { assertEquals("2300.50",  DataPipeline.normalizarValor("\"2.300,50\""
            .replace("\"", ""))); }
    static void test_valor_br_simples(){ assertEquals("89.90",    DataPipeline.normalizarValor("89,90")); }
    static void test_valor_invalido()  { assertEquals("",         DataPipeline.normalizarValor("INVALIDO")); }
    static void test_valor_nulo()      { assertEquals("",         DataPipeline.normalizarValor(null)); }
    static void test_valor_inteiro()   { assertEquals("1250.00",  DataPipeline.normalizarValor("1250")); }

    // ── normalizarCidade ─────────────────────────────────────────────────────

    static void test_cidade_lowercase()    { assertEquals("São Paulo",     DataPipeline.normalizarCidade("sao paulo")); }
    static void test_cidade_uppercase()    { assertEquals("São Paulo",     DataPipeline.normalizarCidade("SAO PAULO")); }
    static void test_cidade_misto()        { assertEquals("Rio de Janeiro", DataPipeline.normalizarCidade("Rio De Janeiro")); }
    static void test_cidade_desconhecida() {
        String r = DataPipeline.normalizarCidade("manaus");
        // deve retornar Title Case: "Manaus"
        assertEquals("Manaus", r);
    }
    static void test_cidade_nula()         { assertEquals("", DataPipeline.normalizarCidade(null)); }

    // ── calcularAtraso ───────────────────────────────────────────────────────

    static void test_atraso_positivo()     { assertEquals("4",  DataPipeline.calcularAtraso("2024-01-16", "2024-01-20")); }
    static void test_atraso_negativo()     { assertEquals("-1", DataPipeline.calcularAtraso("2024-01-15", "2024-01-14")); }
    static void test_atraso_zero()         { assertEquals("0",  DataPipeline.calcularAtraso("2024-01-18", "2024-01-18")); }
    static void test_atraso_sem_realizada(){ assertEquals("",   DataPipeline.calcularAtraso("2024-01-18", "")); }
    static void test_atraso_sem_prevista() { assertEquals("",   DataPipeline.calcularAtraso("", "2024-01-18")); }

    // ── splitCsvLine ─────────────────────────────────────────────────────────

    static void test_csv_simples() {
        String[] r = DataPipeline.splitCsvLine("P001,C001,100.00,2024-01-01,confirmado");
        assertEquals(5, r.length);
        assertEquals("P001", r[0]);
        assertEquals("confirmado", r[4]);
    }

    static void test_csv_aspas() {
        // campo com vírgula dentro de aspas
        String[] r = DataPipeline.splitCsvLine("P002,C002,\"2.300,50\",2024-01-02,confirmado");
        assertEquals(5, r.length);
        assertEquals("2.300,50", r[2]);  // aspas removidas, conteúdo preservado
    }

    static void test_csv_virgula_valor() {
        String[] r = DataPipeline.splitCsvLine("P003,C003,\"1.250,00\",2024-01-03,entregue");
        assertEquals("1.250,00", r[2]);
    }

    // ── limparPedidos ────────────────────────────────────────────────────────

    static void test_limpar_id_nulo() {
        List<Map<String, String>> rows = List.of(
                Map.of("id_pedido", "", "id_cliente", "C001",
                       "valor_total", "100.00", "data_pedido", "2024-01-01", "status", "confirmado")
        );
        DataPipeline.LimpezaResultado r = DataPipeline.limparPedidos(rows);
        assertTrue(r.dados().isEmpty(), "deveria descartar pedido sem id_pedido");
        assertEquals(1, r.descartados());
    }

    static void test_limpar_data_invalida() {
        List<Map<String, String>> rows = List.of(
                Map.of("id_pedido", "P001", "id_cliente", "C001",
                       "valor_total", "100.00", "data_pedido", "DATA-RUIM", "status", "confirmado")
        );
        DataPipeline.LimpezaResultado r = DataPipeline.limparPedidos(rows);
        assertTrue(r.dados().isEmpty(), "deveria descartar pedido com data inválida");
    }

    static void test_limpar_valor_invalido_mantem() {
        List<Map<String, String>> rows = List.of(
                Map.of("id_pedido", "P001", "id_cliente", "C001",
                       "valor_total", "INVALIDO", "data_pedido", "2024-01-01", "status", "confirmado")
        );
        DataPipeline.LimpezaResultado r = DataPipeline.limparPedidos(rows);
        // pedido deve ser mantido com valor 0.00
        assertTrue(r.dados().size() == 1, "deveria manter pedido com valor inválido");
        assertEquals("0.00", r.dados().get(0).get("valor_total"));
    }
}
