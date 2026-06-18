package project.bd.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/** Crea las tablas del proyecto la primera vez que se ejecuta. */
public final class DatabaseInitializer {

    private static final String SCHEMA_RESOURCE = "/schema.sql";
    private final ConnectionFactory connectionFactory;

    public DatabaseInitializer(ConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
    }

    public void initialize() {
        String schema = readSchema();
        try (Connection connection = connectionFactory.openConnection();
                Statement statement = connection.createStatement()) {
            for (String command : schema.split(";")) {
                String sql = command.trim();
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No se pudo crear o verificar el esquema de la base de datos.", exception);
        }
    }

    private String readSchema() {
        try (InputStream input = DatabaseInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("No se encontró el archivo " + SCHEMA_RESOURCE + ".");
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo leer el esquema SQL.", exception);
        }
    }
}
