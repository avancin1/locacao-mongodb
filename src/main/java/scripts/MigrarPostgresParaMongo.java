package scripts;

import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import conexion.ConexaoMongo;
import conexion.ConexaoPostgres;
import org.bson.Document;
import utils.Documentos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Script de migração do projeto C2 (PostgreSQL) para o projeto C3 (MongoDB). Item 4 do edital:
 *   I.   conecta ao banco relacional (PostgreSQL, usado na C2);
 *   II.  consulta cada uma das tabelas do projeto da C2;
 *   III. conecta ao MongoDB;
 *   IV.  cria uma coleção com o mesmo nome de cada tabela;
 *   V.   cria um documento para cada registro existente.
 *
 * Execução:  mvn -q compile exec:java -Dexec.mainClass=scripts.MigrarPostgresParaMongo
 */
public class MigrarPostgresParaMongo {

    /** Tabela -> chave primária (para ordenar a consulta). Pais antes dos filhos. */
    private static final String[][] TABELAS = {
        {"clientes", "id_cliente"},
        {"veiculos", "id_veiculo"},
        {"locacoes", "id_locacao"}
    };

    public static void main(String[] args) {
        System.out.println("== Migração PostgreSQL (C2) -> MongoDB (C3) ==");

        // I. Conecta ao banco relacional
        try (Connection pg = ConexaoPostgres.getConexao()) {
            System.out.println("[1] Conectado ao PostgreSQL.");

            // III. Conecta ao MongoDB
            if (!ConexaoMongo.testar()) return;
            MongoDatabase mongo = ConexaoMongo.getBanco();
            System.out.println("[2] Conectado ao MongoDB (banco " + ConexaoMongo.getNomeBanco() + ").");

            // IV. Cria as coleções com os mesmos nomes das tabelas
            CriarColecoes.recriarColecoes(mongo);

            // II + V. Consulta cada tabela e insere os registros como documentos
            for (String[] tabela : TABELAS) {
                List<Document> documentos = lerTabela(pg, tabela[0], tabela[1]);
                if (!documentos.isEmpty()) {
                    mongo.getCollection(tabela[0]).insertMany(documentos);
                }
                System.out.printf("[ok] %-9s %d registro(s) migrado(s)%n", tabela[0], documentos.size());
            }
            System.out.println("Migração concluída!");
        } catch (SQLException e) {
            System.out.println("Erro no PostgreSQL: " + e.getMessage());
            System.out.println("Confira DB_URL, DB_USER e DB_PASSWORD no arquivo .env.");
        } catch (MongoException e) {
            System.out.println("Erro no MongoDB: " + e.getMessage());
        } finally {
            ConexaoMongo.fechar();
        }
    }

    /** SELECT * FROM tabela ORDER BY pk — cada linha vira um Document (coluna = campo). */
    private static List<Document> lerTabela(Connection pg, String tabela, String pk) throws SQLException {
        List<Document> documentos = new ArrayList<>();
        try (Statement st = pg.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM " + tabela + " ORDER BY " + pk)) {
            ResultSetMetaData meta = rs.getMetaData();
            while (rs.next()) {
                Document doc = new Document();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    doc.append(meta.getColumnName(i), converter(rs.getObject(i)));
                }
                documentos.add(doc);
            }
        }
        return documentos;
    }

    /** Converte os tipos do JDBC em tipos aceitos pelo BSON. */
    private static Object converter(Object valor) {
        if (valor == null) return null;
        if (valor instanceof java.sql.Date d) return Documentos.paraDate(d.toLocalDate());
        if (valor instanceof BigDecimal b) return b.doubleValue();
        if (valor instanceof Long l && l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) return l.intValue();
        if (valor instanceof String s) return s.trim();   // CHAR(n) vem com espaços à direita
        return valor;
    }
}
