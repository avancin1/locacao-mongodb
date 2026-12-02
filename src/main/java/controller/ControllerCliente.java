package controller;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import conexion.ConexaoMongo;
import model.Cliente;
import org.bson.Document;
import utils.Documentos;

import java.util.ArrayList;
import java.util.List;

public class ControllerCliente {

    public static final String COLECAO = "clientes";

    private MongoCollection<Document> colecao() {
        return ConexaoMongo.colecao(COLECAO);
    }

    /** db.clientes.countDocuments({}) */
    public int contar() {
        try {
            return (int) colecao().countDocuments();
        } catch (MongoException e) {
            System.out.println("Erro ao contar clientes: " + e.getMessage());
            return 0;
        }
    }

    /** db.clientes.countDocuments({id_cliente: id}) */
    public boolean existe(int idCliente) {
        try {
            return colecao().countDocuments(new Document("id_cliente", idCliente)) > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao verificar cliente: " + e.getMessage());
            return false;
        }
    }

    /**
     * Verifica se o CPF já pertence a OUTRO cliente (integridade da chave alternativa).
     * db.clientes.countDocuments({cpf: cpf, id_cliente: {$ne: idIgnorado}})
     */
    public boolean cpfEmUso(String cpf, int idIgnorado) {
        Document filtro = new Document("cpf", cpf)
                .append("id_cliente", new Document("$ne", idIgnorado));
        try {
            return colecao().countDocuments(filtro) > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao verificar CPF: " + e.getMessage());
            return true;
        }
    }

    /** db.clientes.find().sort({id_cliente: 1}) */
    public List<Cliente> listar() {
        List<Cliente> lista = new ArrayList<>();
        try {
            for (Document d : colecao().find().sort(new Document("id_cliente", 1))) {
                lista.add(montar(d));
            }
        } catch (MongoException e) {
            System.out.println("Erro ao listar clientes: " + e.getMessage());
        }
        return lista;
    }

    /** db.clientes.findOne({id_cliente: id}) */
    public Cliente buscarPorId(int idCliente) {
        try {
            Document d = colecao().find(new Document("id_cliente", idCliente)).first();
            return d == null ? null : montar(d);
        } catch (MongoException e) {
            System.out.println("Erro ao buscar cliente por ID: " + e.getMessage());
            return null;
        }
    }

    /** db.clientes.insertOne({...}) — o id_cliente é gerado de forma sequencial. */
    public boolean inserir(Cliente cliente) {
        if (cpfEmUso(cliente.getCpf(), 0)) {
            System.out.println("Já existe um cliente com o CPF " + cliente.getCpf() + ".");
            return false;
        }
        try {
            int novoId = ConexaoMongo.proximoId(COLECAO, "id_cliente");
            cliente.setIdCliente(novoId);
            Document doc = new Document("id_cliente", novoId)
                    .append("nome", cliente.getNome())
                    .append("cpf", cliente.getCpf())
                    .append("telefone", Documentos.vazioParaNulo(cliente.getTelefone()))
                    .append("cnh", cliente.getCnh());
            colecao().insertOne(doc);
            return true;
        } catch (MongoException e) {
            System.out.println("Erro ao inserir cliente: " + e.getMessage());
            return false;
        }
    }

    /** db.clientes.updateOne({id_cliente: id}, {$set: {...}}) */
    public boolean atualizar(Cliente cliente) {
        if (cpfEmUso(cliente.getCpf(), cliente.getIdCliente())) {
            System.out.println("Já existe outro cliente com o CPF " + cliente.getCpf() + ".");
            return false;
        }
        Document novosValores = new Document("nome", cliente.getNome())
                .append("cpf", cliente.getCpf())
                .append("telefone", Documentos.vazioParaNulo(cliente.getTelefone()))
                .append("cnh", cliente.getCnh());
        try {
            return colecao().updateOne(
                    new Document("id_cliente", cliente.getIdCliente()),
                    new Document("$set", novosValores)).getMatchedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao atualizar cliente: " + e.getMessage());
            return false;
        }
    }

    /** db.clientes.deleteOne({id_cliente: id}) */
    public boolean remover(int idCliente) {
        try {
            return colecao().deleteOne(new Document("id_cliente", idCliente)).getDeletedCount() > 0;
        } catch (MongoException e) {
            System.out.println("Erro ao remover cliente: " + e.getMessage());
            return false;
        }
    }

    private Cliente montar(Document d) {
        return new Cliente(
                Documentos.inteiro(d, "id_cliente"),
                d.getString("nome"),
                d.getString("cpf"),
                d.getString("telefone"),
                d.getString("cnh"));
    }
}
