package utils;

import java.util.ArrayList;
import java.util.List;

/** Imprime linhas em formato de tabela alinhada no console. */
public class Tabela {

    private final String[] cabecalho;
    private final boolean[] alinharDireita;
    private final List<String[]> linhas = new ArrayList<>();

    public Tabela(String... cabecalho) {
        this.cabecalho = cabecalho;
        this.alinharDireita = new boolean[cabecalho.length];
    }

    /** Define colunas numéricas (alinhadas à direita), pelo índice. */
    public Tabela direita(int... colunas) {
        for (int c : colunas) alinharDireita[c] = true;
        return this;
    }

    public void adicionar(String... valores) {
        linhas.add(valores);
    }

    public boolean vazia() {
        return linhas.isEmpty();
    }

    public void imprimir() {
        int[] largura = new int[cabecalho.length];
        for (int i = 0; i < cabecalho.length; i++) largura[i] = cabecalho[i].length();
        for (String[] l : linhas) {
            for (int i = 0; i < l.length; i++) {
                largura[i] = Math.max(largura[i], texto(l[i]).length());
            }
        }

        String separador = separador(largura);
        System.out.println(separador);
        System.out.println(linha(cabecalho, largura));
        System.out.println(separador);
        for (String[] l : linhas) System.out.println(linha(l, largura));
        System.out.println(separador);
        System.out.println(linhas.size() + " registro(s).");
    }

    private String linha(String[] valores, int[] largura) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < largura.length; i++) {
            String v = texto(i < valores.length ? valores[i] : "");
            String formato = alinharDireita[i] ? "%" + largura[i] + "s" : "%-" + largura[i] + "s";
            sb.append(' ').append(String.format(formato, v)).append(" |");
        }
        return sb.toString();
    }

    private String separador(int[] largura) {
        StringBuilder sb = new StringBuilder("+");
        for (int l : largura) sb.append("-".repeat(l + 2)).append('+');
        return sb.toString();
    }

    private static String texto(String v) {
        return v == null ? "-" : v;
    }
}
