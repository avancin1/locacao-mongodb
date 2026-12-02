package conexion;

import utils.Env;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Conexão com o banco relacional do projeto C2 (PostgreSQL).
 * Usada apenas pelo script de migração (scripts.MigrarPostgresParaMongo).
 */
public class ConexaoPostgres {

    private static final String URL = Env.valor("DB_URL", "jdbc:postgresql://localhost:5432/locadora");
    private static final String USUARIO = Env.valor("DB_USER", "postgres");
    private static final String SENHA = Env.valor("DB_PASSWORD", null);

    public static Connection getConexao() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, SENHA);
    }
}
