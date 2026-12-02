package reports;

import com.mongodb.MongoException;
import conexion.ConexaoMongo;
import org.bson.Document;
import utils.Documentos;
import utils.Entrada;
import utils.Formato;
import utils.Menus;
import utils.Tabela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Relatorios {

    /**
     * Relatório 1 — SUMARIZAÇÃO: locações agrupadas por modelo de veículo,
     * com quantidade, duração média (em dias) e soma do valor das locações.
     * Equivale ao GROUP BY v.modelo do projeto C2.
     */
    private static final String PIPELINE_LOCACOES_POR_MODELO = """
        [
          { "$lookup": {
              "from": "veiculos",
              "localField": "id_veiculo",
              "foreignField": "id_veiculo",
              "as": "veiculo" } },
          { "$unwind": "$veiculo" },
          { "$group": {
              "_id": "$veiculo.modelo",
              "total_locacoes": { "$sum": 1 },
              "duracao_media_ms": { "$avg": { "$subtract": [
                  { "$ifNull": ["$data_devolucao", "$data_devolucao_prevista"] },
                  "$data_retirada" ] } },
              "valor_total": { "$sum": "$valor_total" } } },
          { "$project": {
              "_id": 0,
              "modelo": "$_id",
              "total_locacoes": 1,
              "duracao_media_dias": { "$round": [ { "$divide": ["$duracao_media_ms", 86400000] }, 1 ] },
              "valor_total": 1 } },
          { "$sort": { "total_locacoes": -1, "modelo": 1 } }
        ]
        """;

    /**
     * Relatório 2 — JUNÇÃO: locações com os dados do cliente e do veículo
     * ($lookup em clientes e veiculos). Equivale aos JOINs do projeto C2.
     */
    private static final String PIPELINE_LOCACOES_DETALHADAS = """
        [
          { "$lookup": {
              "from": "clientes",
              "localField": "id_cliente",
              "foreignField": "id_cliente",
              "as": "cliente" } },
          { "$unwind": "$cliente" },
          { "$lookup": {
              "from": "veiculos",
              "localField": "id_veiculo",
              "foreignField": "id_veiculo",
              "as": "veiculo" } },
          { "$unwind": "$veiculo" },
          { "$project": {
              "_id": 0,
              "id_locacao": 1,
              "cliente": "$cliente.nome",
              "placa": "$veiculo.placa",
              "modelo": "$veiculo.modelo",
              "data_retirada": 1,
              "data_devolucao_prevista": 1,
              "data_devolucao": 1,
              "valor_total": 1 } },
          { "$sort": { "data_retirada": -1, "id_locacao": 1 } }
        ]
        """;

    public void menu() {
        int opcao;
        do {
            Menus.relatorios();
            opcao = Entrada.lerInt("Opção: ");

            switch (opcao) {
                case 1 -> locacoesPorModelo();
                case 2 -> locacoesDetalhadas();
                case 0 -> { }
                default -> System.out.println("Opção inválida. Tente novamente.");
            }
        } while (opcao != 0);
    }

    private void locacoesPorModelo() {
        titulo("RELATÓRIO DE LOCAÇÕES POR MODELO DE VEÍCULO (SUMARIZAÇÃO)");
        List<Document> resultado = executar(PIPELINE_LOCACOES_POR_MODELO);
        if (resultado == null) return;

        Tabela t = new Tabela("Modelo", "Total de locações", "Duração média (dias)", "Valor total")
                .direita(1, 2, 3);
        for (Document d : resultado) {
            Double media = Documentos.decimal(d, "duracao_media_dias");
            t.adicionar(
                    d.getString("modelo"),
                    String.valueOf(Documentos.inteiro(d, "total_locacoes")),
                    media == null ? null : String.format(Locale.forLanguageTag("pt-BR"), "%.1f", media),
                    Formato.dinheiro(Documentos.decimal(d, "valor_total")));
        }
        exibir(t);
    }

    private void locacoesDetalhadas() {
        titulo("RELATÓRIO DE LOCAÇÕES DETALHADAS (JUNÇÃO)");
        List<Document> resultado = executar(PIPELINE_LOCACOES_DETALHADAS);
        if (resultado == null) return;

        Tabela t = new Tabela("ID", "Cliente", "Placa", "Modelo",
                "Retirada", "Dev. prevista", "Devolução", "Valor total")
                .direita(0, 7);
        for (Document d : resultado) {
            t.adicionar(
                    String.valueOf(Documentos.inteiro(d, "id_locacao")),
                    d.getString("cliente"),
                    d.getString("placa"),
                    d.getString("modelo"),
                    Formato.data(Documentos.data(d, "data_retirada")),
                    Formato.data(Documentos.data(d, "data_devolucao_prevista")),
                    Documentos.data(d, "data_devolucao") == null
                            ? "em aberto" : Formato.data(Documentos.data(d, "data_devolucao")),
                    Formato.dinheiro(Documentos.decimal(d, "valor_total")));
        }
        exibir(t);
    }

    /** Executa db.locacoes.aggregate(pipeline). Retorna null em caso de erro. */
    private List<Document> executar(String pipelineJson) {
        try {
            List<Document> pipeline = Document.parse("{ \"pipeline\": " + pipelineJson + " }")
                    .getList("pipeline", Document.class);
            return ConexaoMongo.colecao("locacoes")
                    .aggregate(pipeline)
                    .into(new ArrayList<>());
        } catch (MongoException e) {
            System.out.println("Erro ao executar relatório: " + e.getMessage());
            return null;
        }
    }

    private void titulo(String titulo) {
        System.out.println("\n" + titulo);
        System.out.println("=".repeat(titulo.length()));
    }

    private void exibir(Tabela t) {
        if (t.vazia()) {
            System.out.println("Nenhum registro encontrado.");
        } else {
            t.imprimir();
        }
        Entrada.lerTexto("\nPressione Enter para voltar ao menu de relatórios...");
    }
}
