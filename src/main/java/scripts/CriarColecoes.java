package scripts;

import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import conexion.ConexaoMongo;
import org.bson.Document;
import utils.Documentos;
import utils.Entrada;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Script de criação das coleções do sistema no MongoDB.
 *
 * Cria as coleções clientes, veiculos e locacoes (mesmos nomes das tabelas do projeto C2),
 * com validação de esquema ($jsonSchema) que reproduz os campos obrigatórios do diagrama
 * relacional, e índices únicos para as chaves primárias e alternativas (CPF e placa).
 *
 * Execução:  mvn -q compile exec:java -Dexec.mainClass=scripts.CriarColecoes
 */
public class CriarColecoes {

    public static final String[] COLECOES = {"clientes", "veiculos", "locacoes"};

    private static final String SCHEMA_CLIENTES = """
        { "bsonType": "object",
          "required": ["id_cliente", "nome", "cpf", "cnh"],
          "properties": {
            "id_cliente": { "bsonType": "number", "description": "PK - obrigatório" },
            "nome":       { "bsonType": "string", "maxLength": 100 },
            "cpf":        { "bsonType": "string", "pattern": "^[0-9]{11}$", "description": "AK - 11 dígitos" },
            "telefone":   { "bsonType": ["string", "null"], "maxLength": 15 },
            "cnh":        { "bsonType": "string", "maxLength": 11 } } }
        """;

    private static final String SCHEMA_VEICULOS = """
        { "bsonType": "object",
          "required": ["id_veiculo", "placa", "modelo", "marca", "ano", "valor_diaria", "disponivel"],
          "properties": {
            "id_veiculo":   { "bsonType": "number", "description": "PK - obrigatório" },
            "placa":        { "bsonType": "string", "maxLength": 8, "description": "AK" },
            "modelo":       { "bsonType": "string", "maxLength": 50 },
            "marca":        { "bsonType": "string", "maxLength": 50 },
            "ano":          { "bsonType": "number", "minimum": 1990 },
            "valor_diaria": { "bsonType": "number", "minimum": 0.01 },
            "disponivel":   { "enum": ["S", "N"] } } }
        """;

    private static final String SCHEMA_LOCACOES = """
        { "bsonType": "object",
          "required": ["id_locacao", "id_cliente", "id_veiculo", "data_retirada", "data_devolucao_prevista"],
          "properties": {
            "id_locacao":              { "bsonType": "number", "description": "PK - obrigatório" },
            "id_cliente":              { "bsonType": "number", "description": "FK -> clientes.id_cliente" },
            "id_veiculo":              { "bsonType": "number", "description": "FK -> veiculos.id_veiculo" },
            "data_retirada":           { "bsonType": "date" },
            "data_devolucao_prevista": { "bsonType": "date" },
            "data_devolucao":          { "bsonType": ["date", "null"] },
            "valor_total":             { "bsonType": ["number", "null"] } } }
        """;

    public static void main(String[] args) {
        if (!ConexaoMongo.testar()) {
            ConexaoMongo.fechar();
            return;
        }
        System.out.println("Banco MongoDB: " + ConexaoMongo.getNomeBanco());
        System.out.println("ATENÇÃO: as coleções clientes, veiculos e locacoes serão apagadas e recriadas.");
        if (!Entrada.lerSimNao("Deseja continuar?")) {
            ConexaoMongo.fechar();
            return;
        }

        try {
            MongoDatabase banco = ConexaoMongo.getBanco();
            recriarColecoes(banco);
            if (Entrada.lerSimNao("Deseja inserir os documentos de exemplo?")) {
                inserirDadosExemplo(banco);
            }
            System.out.println("\nTotal de documentos:");
            for (String c : COLECOES) {
                System.out.println("  " + c + ": " + banco.getCollection(c).countDocuments());
            }
            System.out.println("Pronto!");
        } catch (MongoException e) {
            System.out.println("Erro ao criar as coleções: " + e.getMessage());
        } finally {
            ConexaoMongo.fechar();
        }
    }

    /** Apaga (se existirem) e cria as coleções com validação e índices. */
    public static void recriarColecoes(MongoDatabase banco) {
        for (String c : COLECOES) {
            banco.getCollection(c).drop();                                   // db.c.drop()
        }

        criar(banco, "clientes", SCHEMA_CLIENTES);
        criarIndice(banco, "clientes", "id_cliente", true);
        criarIndice(banco, "clientes", "cpf", true);

        criar(banco, "veiculos", SCHEMA_VEICULOS);
        criarIndice(banco, "veiculos", "id_veiculo", true);
        criarIndice(banco, "veiculos", "placa", true);

        criar(banco, "locacoes", SCHEMA_LOCACOES);
        criarIndice(banco, "locacoes", "id_locacao", true);
        criarIndice(banco, "locacoes", "id_cliente", false);
        criarIndice(banco, "locacoes", "id_veiculo", false);
    }

    /** db.runCommand({create: nome, validator: {$jsonSchema: ...}}) */
    private static void criar(MongoDatabase banco, String nome, String schemaJson) {
        Document comando = new Document("create", nome)
                .append("validator", new Document("$jsonSchema", Document.parse(schemaJson)))
                .append("validationLevel", "strict")
                .append("validationAction", "error");
        banco.runCommand(comando);
        System.out.println("Coleção criada: " + nome);
    }

    /** db.runCommand({createIndexes: colecao, indexes: [{key: {campo: 1}, name: ..., unique: ...}]}) */
    private static void criarIndice(MongoDatabase banco, String colecao, String campo, boolean unico) {
        Document indice = new Document("key", new Document(campo, 1))
                .append("name", "idx_" + colecao + "_" + campo)
                .append("unique", unico);
        banco.runCommand(new Document("createIndexes", colecao).append("indexes", List.of(indice)));
    }

    /** Mesmos dados do arquivo sql/dados_exemplo.sql do projeto C2. */
    public static void inserirDadosExemplo(MongoDatabase banco) {
        List<Document> clientes = new ArrayList<>();
        clientes.add(cliente(1, "Maria Souza", "11111111111", "27999990001", "12345678901"));
        clientes.add(cliente(2, "João Lima", "22222222222", "27999990002", "10987654321"));
        clientes.add(cliente(3, "Carla Alves", "33333333333", "27999990003", "55566677788"));
        banco.getCollection("clientes").insertMany(clientes);

        List<Document> veiculos = new ArrayList<>();
        veiculos.add(veiculo(1, "ABC1D23", "Onix", "Chevrolet", 2022, 150.00, "S"));
        veiculos.add(veiculo(2, "DEF4G56", "HB20", "Hyundai", 2021, 140.00, "S"));
        veiculos.add(veiculo(3, "GHI7J89", "Onix", "Chevrolet", 2023, 160.00, "N"));
        veiculos.add(veiculo(4, "JKL0M12", "Compass", "Jeep", 2022, 320.00, "S"));
        banco.getCollection("veiculos").insertMany(veiculos);

        List<Document> locacoes = new ArrayList<>();
        locacoes.add(locacao(1, 1, 1, "2026-09-01", "2026-09-04", "2026-09-04", 450.00));
        locacoes.add(locacao(2, 2, 2, "2026-09-05", "2026-09-10", "2026-09-11", 840.00));
        locacoes.add(locacao(3, 3, 3, "2026-09-20", "2026-09-25", null, null));
        locacoes.add(locacao(4, 1, 4, "2026-09-12", "2026-09-14", "2026-09-14", 640.00));
        banco.getCollection("locacoes").insertMany(locacoes);

        System.out.println("Documentos de exemplo inseridos.");
    }

    private static Document cliente(int id, String nome, String cpf, String telefone, String cnh) {
        return new Document("id_cliente", id).append("nome", nome).append("cpf", cpf)
                .append("telefone", telefone).append("cnh", cnh);
    }

    private static Document veiculo(int id, String placa, String modelo, String marca,
                                    int ano, double diaria, String disponivel) {
        return new Document("id_veiculo", id).append("placa", placa).append("modelo", modelo)
                .append("marca", marca).append("ano", ano).append("valor_diaria", diaria)
                .append("disponivel", disponivel);
    }

    private static Document locacao(int id, int idCliente, int idVeiculo, String retirada,
                                    String prevista, String devolucao, Double valor) {
        return new Document("id_locacao", id)
                .append("id_cliente", idCliente)
                .append("id_veiculo", idVeiculo)
                .append("data_retirada", Documentos.paraDate(LocalDate.parse(retirada)))
                .append("data_devolucao_prevista", Documentos.paraDate(LocalDate.parse(prevista)))
                .append("data_devolucao", devolucao == null ? null : Documentos.paraDate(LocalDate.parse(devolucao)))
                .append("valor_total", valor);
    }
}
