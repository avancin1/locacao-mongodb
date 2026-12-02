package controller;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import conexion.ConexaoMongo;
import model.Veiculo;
import org.bson.Document;
import utils.Documentos;

import java.util.ArrayList;
import java.util.List;

public class ControllerVeiculo {

    public static final String COLECAO = "veiculos";

    private MongoCollection<Document> colecao() {
        return ConexaoMongo.colecao(COLECAO);
    }

    /** db.veiculos.countDocuments({}) */
    public int contar() {
        try {
            return (int) colecao().countDocuments();
        } catch (MongoException e) {
            System.out.println("Erro ao contar veículos: " + e.getMessage());
            return 0;
        }
    }

    /** db.veiculos.countDocuments({id_veiculo: id}) */
    public boolean existe(int idVeiculo) {
        try {
            return colecao().countDocuments(new Document("id_veiculo", idVeiculo)) > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao verificar veículo: " + e.getMessage());
            return false;
        }
    }

    /** db.veiculos.countDocuments({placa: placa, id_veiculo: {$ne: idIgnorado}}) */
    public boolean placaEmUso(String placa, int idIgnorado) {
        Document filtro = new Document("placa", placa)
                .append("id_veiculo", new Document("$ne", idIgnorado));
        try {
            return colecao().countDocuments(filtro) > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao verificar placa: " + e.getMessage());
            return true;
        }
    }

    /** db.veiculos.find().sort({id_veiculo: 1}) */
    public List<Veiculo> listar() {
        List<Veiculo> lista = new ArrayList<>();
        try {
            for (Document d : colecao().find().sort(new Document("id_veiculo", 1))) {
                lista.add(montar(d));
            }
        } catch (MongoException e) {
            System.out.println("Erro ao listar veículos: " + e.getMessage());
        }
        return lista;
    }

    /** db.veiculos.findOne({id_veiculo: id}) */
    public Veiculo buscarPorId(int idVeiculo) {
        try {
            Document d = colecao().find(new Document("id_veiculo", idVeiculo)).first();
            return d == null ? null : montar(d);
        } catch (MongoException e) {
            System.out.println("Erro ao buscar veículo por ID: " + e.getMessage());
            return null;
        }
    }

    /** db.veiculos.insertOne({...}) */
    public boolean inserir(Veiculo veiculo) {
        if (placaEmUso(veiculo.getPlaca(), 0)) {
            System.out.println("Já existe um veículo com a placa " + veiculo.getPlaca() + ".");
            return false;
        }
        try {
            int novoId = ConexaoMongo.proximoId(COLECAO, "id_veiculo");
            veiculo.setIdVeiculo(novoId);
            Document doc = new Document("id_veiculo", novoId)
                    .append("placa", veiculo.getPlaca())
                    .append("modelo", veiculo.getModelo())
                    .append("marca", veiculo.getMarca())
                    .append("ano", veiculo.getAno())
                    .append("valor_diaria", veiculo.getValorDiaria())
                    .append("disponivel", veiculo.isDisponivel() ? "S" : "N");
            colecao().insertOne(doc);
            return true;
        } catch (MongoException e) {
            System.out.println("Erro ao inserir veículo: " + e.getMessage());
            return false;
        }
    }

    /** db.veiculos.updateOne({id_veiculo: id}, {$set: {...}}) */
    public boolean atualizar(Veiculo veiculo) {
        if (placaEmUso(veiculo.getPlaca(), veiculo.getIdVeiculo())) {
            System.out.println("Já existe outro veículo com a placa " + veiculo.getPlaca() + ".");
            return false;
        }
        Document novosValores = new Document("placa", veiculo.getPlaca())
                .append("modelo", veiculo.getModelo())
                .append("marca", veiculo.getMarca())
                .append("ano", veiculo.getAno())
                .append("valor_diaria", veiculo.getValorDiaria())
                .append("disponivel", veiculo.isDisponivel() ? "S" : "N");
        try {
            return colecao().updateOne(
                    new Document("id_veiculo", veiculo.getIdVeiculo()),
                    new Document("$set", novosValores)).getMatchedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao atualizar veículo: " + e.getMessage());
            return false;
        }
    }

    /** db.veiculos.updateOne({id_veiculo: id}, {$set: {disponivel: "S" | "N"}}) */
    public boolean atualizarDisponibilidade(int idVeiculo, boolean disponivel) {
        try {
            return colecao().updateOne(
                    new Document("id_veiculo", idVeiculo),
                    new Document("$set", new Document("disponivel", disponivel ? "S" : "N")))
                    .getMatchedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao atualizar disponibilidade: " + e.getMessage());
            return false;
        }
    }

    /** db.veiculos.deleteOne({id_veiculo: id}) */
    public boolean remover(int idVeiculo) {
        try {
            return colecao().deleteOne(new Document("id_veiculo", idVeiculo)).getDeletedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao remover veículo: " + e.getMessage());
            return false;
        }
    }

    private Veiculo montar(Document d) {
        Double diaria = Documentos.decimal(d, "valor_diaria");
        return new Veiculo(
                Documentos.inteiro(d, "id_veiculo"),
                d.getString("placa"),
                d.getString("modelo"),
                d.getString("marca"),
                Documentos.inteiro(d, "ano"),
                diaria == null ? 0 : diaria,
                "S".equalsIgnoreCase(d.getString("disponivel")));
    }
}
