package utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lê as configurações do arquivo .env (na pasta de onde o programa foi executado)
 * ou das variáveis de ambiente do sistema, que têm prioridade.
 */
public class Env {

    private static final Map<String, String> ENV = carregarEnv();

    public static String valor(String nome, String padrao) {
        String v = System.getenv(nome);
        if (v == null || v.isBlank()) v = ENV.get(nome);
        return (v == null || v.isBlank()) ? padrao : v;
    }

    private static Map<String, String> carregarEnv() {
        Map<String, String> mapa = new HashMap<>();
        Path arquivo = Path.of(".env");
        if (!Files.isRegularFile(arquivo)) return mapa;
        try {
            List<String> linhas = Files.readAllLines(arquivo);
            for (String linha : linhas) {
                linha = linha.trim();
                if (linha.isEmpty() || linha.startsWith("#")) continue;
                if (linha.startsWith("export ")) linha = linha.substring(7).trim();
                int igual = linha.indexOf('=');
                if (igual <= 0) continue;
                String chave = linha.substring(0, igual).trim();
                String valor = linha.substring(igual + 1).trim();
                if (valor.length() >= 2
                        && ((valor.startsWith("\"") && valor.endsWith("\""))
                         || (valor.startsWith("'") && valor.endsWith("'")))) {
                    valor = valor.substring(1, valor.length() - 1);
                }
                mapa.put(chave, valor);
            }
        } catch (IOException e) {
            System.out.println("Aviso: não consegui ler o arquivo .env (" + e.getMessage() + ").");
        }
        return mapa;
    }
}
