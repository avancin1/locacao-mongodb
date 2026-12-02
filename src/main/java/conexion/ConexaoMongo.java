package conexion;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import utils.Env;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Conexão com o MongoDB. Os dados de acesso vêm do .env (MONGO_URI e MONGO_DB).
 */
public class ConexaoMongo {

    // Referência mantida para o logger não ser descartado: silencia os logs INFO do driver,
    // que poluiriam o menu do console.
    private static final Logger LOG_DRIVER = Logger.getLogger("org.mongodb.driver");
    static {
        LOG_DRIVER.setLevel(Level.SEVERE);
    }

    private static final String URI = Env.valor("MONGO_URI", "mongodb://localhost:27017");
    private static final String BANCO = Env.valor("MONGO_DB", "locadora");

    private static MongoClient cliente;

    /** Abre a conexão (se ainda não estiver aberta) e devolve o banco da locadora. */
    public static synchronized MongoDatabase getBanco() {
        if (cliente == null) {
            cliente = MongoClients.create(uriComTimeout(URI));
        }
        return cliente.getDatabase(BANCO);
    }

    public static MongoCollection<Document> colecao(String nome) {
        return getBanco().getCollection(nome);
    }

    public static synchronized void fechar() {
        if (cliente != null) {
            cliente.close();
            cliente = null;
        }
    }

    /** Executa um "ping" no servidor para verificar se a conexão funciona. */
    public static boolean testar() {
        try {
            getBanco().runCommand(new Document("ping", 1));
            return true;
        } catch (MongoException e) {
            System.out.println("Não foi possível conectar ao MongoDB.");
            System.out.println("Motivo: " + e.getMessage());
            System.out.println();
            System.out.println("Confira se:");
            System.out.println(" - o MongoDB está em execução (sudo systemctl start mongod);");
            System.out.println(" - o arquivo .env existe na raiz do projeto com MONGO_URI e MONGO_DB");
            System.out.println("   (copie o .env.example para .env) e o programa foi executado a partir dessa pasta.");
            return false;
        }
    }

    /**
     * Gera o próximo código sequencial de uma coleção (equivalente ao IDENTITY do SQL):
     * db.colecao.find().sort({campo: -1}).limit(1)
     */
    public static int proximoId(String colecao, String campo) {
        Document ultimo = colecao(colecao)
                .find()
                .sort(new Document(campo, -1))
                .limit(1)
                .first();
        if (ultimo == null || ultimo.get(campo) == null) return 1;
        return ((Number) ultimo.get(campo)).intValue() + 1;
    }

    public static String getNomeBanco() {
        return BANCO;
    }

    private static String uriComTimeout(String uri) {
        if (uri.contains("serverSelectionTimeoutMS")) return uri;
        String opcao = "serverSelectionTimeoutMS=5000";
        if (uri.contains("?")) return uri + "&" + opcao;
        int inicioHost = uri.indexOf("://") + 3;
        return uri.indexOf('/', inicioHost) >= 0 ? uri + "?" + opcao : uri + "/?" + opcao;
    }
}
