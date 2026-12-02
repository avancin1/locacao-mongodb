package controller;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import conexion.ConexaoMongo;
import model.Locacao;
import org.bson.Document;
import utils.Documentos;

import java.util.ArrayList;
import java.util.List;

public class ControllerLocacao {

    public static final String COLECAO = "locacoes";

    private final ControllerCliente controllerCliente = new ControllerCliente();
    private final ControllerVeiculo controllerVeiculo = new ControllerVeiculo();

    private MongoCollection<Document> colecao() {
        return ConexaoMongo.colecao(COLECAO);
    }

    /** db.locacoes.countDocuments({}) */
    public int contar() {
        try {
            return (int) colecao().countDocuments();
        } catch (MongoException e) {
            System.out.println("Erro ao contar locações: " + e.getMessage());
            return 0;
        }
    }

    /** db.locacoes.countDocuments({id_locacao: id}) */
    public boolean existe(int idLocacao) {
        try {
            return colecao().countDocuments(new Document("id_locacao", idLocacao)) > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao verificar locação: " + e.getMessage());
            return false;
        }
    }

    /**
     * db.locacoes.insertOne({...})
     * Como o MongoDB não tem chave estrangeira, o cliente e o veículo são conferidos antes.
     */
    public boolean inserir(Locacao l) {
        int idCliente = l.getCliente().getIdCliente();
        int idVeiculo = l.getVeiculo().getIdVeiculo();
        if (!controllerCliente.existe(idCliente) || !controllerVeiculo.existe(idVeiculo)) {
            System.out.println("Cliente ou veículo informado não existe.");
            return false;
        }
        try {
            int novoId = ConexaoMongo.proximoId(COLECAO, "id_locacao");
            l.setIdLocacao(novoId);
            Document doc = new Document("id_locacao", novoId)
                    .append("id_cliente", idCliente)
                    .append("id_veiculo", idVeiculo)
                    .append("data_retirada", Documentos.paraDate(l.getDataRetirada()))
                    .append("data_devolucao_prevista", Documentos.paraDate(l.getDataDevolucaoPrevista()))
                    .append("data_devolucao", Documentos.paraDate(l.getDataDevolucao()))
                    .append("valor_total", l.getValorTotal());
            colecao().insertOne(doc);
            return true;
        } catch (MongoException e) {
            System.out.println("Erro ao inserir locação: " + e.getMessage());
            return false;
        }
    }

    /** db.locacoes.updateOne({id_locacao: id}, {$set: {...}}) */
    public boolean atualizar(Locacao l) {
        Document novosValores = new Document("id_cliente", l.getCliente().getIdCliente())
                .append("id_veiculo", l.getVeiculo().getIdVeiculo())
                .append("data_retirada", Documentos.paraDate(l.getDataRetirada()))
                .append("data_devolucao_prevista", Documentos.paraDate(l.getDataDevolucaoPrevista()))
                .append("data_devolucao", Documentos.paraDate(l.getDataDevolucao()))
                .append("valor_total", l.getValorTotal());
        try {
            return colecao().updateOne(
                    new Document("id_locacao", l.getIdLocacao()),
                    new Document("$set", novosValores)).getMatchedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao atualizar locação: " + e.getMessage());
            return false;
        }
    }

    /** db.locacoes.deleteOne({id_locacao: id}) */
    public boolean remover(int idLocacao) {
        try {
            return colecao().deleteOne(new Document("id_locacao", idLocacao)).getDeletedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao remover locação: " + e.getMessage());
            return false;
        }
    }

    /** db.locacoes.find().sort({id_locacao: 1}) */
    public List<Locacao> listar() {
        List<Locacao> lista = new ArrayList<>();
        try {
            for (Document d : colecao().find().sort(new Document("id_locacao", 1))) {
                lista.add(montar(d));
            }
        } catch (MongoException e) {
            System.out.println("Erro ao listar locações: " + e.getMessage());
        }
        return lista;
    }

    /** db.locacoes.findOne({id_locacao: id}) */
    public Locacao buscarPorId(int idLocacao) {
        try {
            Document d = colecao().find(new Document("id_locacao", idLocacao)).first();
            return d == null ? null : montar(d);
        } catch (MongoException e) {
            System.out.println("Erro ao buscar locação: " + e.getMessage());
            return null;
        }
    }

    /** db.locacoes.countDocuments({id_cliente: id}) — documentos filhos do cliente */
    public int contarPorCliente(int idCliente) {
        try {
            return (int) colecao().countDocuments(new Document("id_cliente", idCliente));
        } catch (MongoException e) {
            System.out.println("Erro ao contar locações do cliente: " + e.getMessage());
            return -1;
        }
    }

    /** db.locacoes.countDocuments({id_veiculo: id}) — documentos filhos do veículo */
    public int contarPorVeiculo(int idVeiculo) {
        try {
            return (int) colecao().countDocuments(new Document("id_veiculo", idVeiculo));
        } catch (MongoException e) {
            System.out.println("Erro ao contar locações do veículo: " + e.getMessage());
            return -1;
        }
    }

    /** db.locacoes.deleteMany({id_cliente: id}) */
    public boolean removerPorCliente(int idCliente) {
        try {
            colecao().deleteMany(new Document("id_cliente", idCliente));
            return true;
        } catch (MongoException e) {
            System.out.println("Erro ao remover locações do cliente: " + e.getMessage());
            return false;
        }
    }

    /** db.locacoes.deleteMany({id_veiculo: id}) */
    public boolean removerPorVeiculo(int idVeiculo) {
        try {
            colecao().deleteMany(new Document("id_veiculo", idVeiculo));
            return true;
        } catch (MongoException e) {
            System.out.println("Erro ao remover locações do veículo: " + e.getMessage());
            return false;
        }
    }

    /** Monta o objeto Locacao com as instâncias de Cliente e Veiculo associadas. */
    private Locacao montar(Document d) {
        Locacao l = new Locacao();
        l.setIdLocacao(Documentos.inteiro(d, "id_locacao"));
        l.setCliente(controllerCliente.buscarPorId(Documentos.inteiro(d, "id_cliente")));
        l.setVeiculo(controllerVeiculo.buscarPorId(Documentos.inteiro(d, "id_veiculo")));
        l.setDataRetirada(Documentos.data(d, "data_retirada"));
        l.setDataDevolucaoPrevista(Documentos.data(d, "data_devolucao_prevista"));
        l.setDataDevolucao(Documentos.data(d, "data_devolucao"));
        l.setValorTotal(Documentos.decimal(d, "valor_total"));
        return l;
    }
}
