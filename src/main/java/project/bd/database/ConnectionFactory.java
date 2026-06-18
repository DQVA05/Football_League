package project.bd.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/** Abre conexiones JDBC independientes para cada operación. */
public final class ConnectionFactory {

    private final DatabaseConfig config;

    public ConnectionFactory(DatabaseConfig config) {
        this.config = Objects.requireNonNull(config, "La configuración de la base de datos no puede ser null.");
    }

    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(config.url(), config.user(), config.password());
    }

    public void verifyConnection() {
        try (Connection connection = openConnection()) {
            if (!connection.isValid(5)) {
                throw new IllegalStateException("PostgreSQL no respondió correctamente.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "No se pudo conectar con PostgreSQL. Revisa DB_URL, DB_USER, DB_PASSWORD y que el servidor esté activo.",
                    exception);
        }
    }
}
