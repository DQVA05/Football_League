package project.bd.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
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
            for (String sql : splitStatements(schema)) {
                statement.execute(sql);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No se pudo crear o verificar el esquema de la base de datos.", exception);
        }
    }

    /**
     * Divide el script en sentencias separadas por ';', sin cortar los cuerpos
     * de funciones delimitados con $$ (necesarios para el trigger) ni los
     * comentarios de línea.
     */
    static List<String> splitStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideDollarQuote = false;
        for (String line : script.split("\\R")) {
            String trimmed = line.trim();
            if (!insideDollarQuote && trimmed.startsWith("--")) {
                continue;
            }
            int dollarQuotes = line.split("\\$\\$", -1).length - 1;
            if (dollarQuotes % 2 == 1) {
                insideDollarQuote = !insideDollarQuote;
            }
            current.append(line).append('\n');
            if (!insideDollarQuote && trimmed.endsWith(";")) {
                addStatement(statements, current);
            }
        }
        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(List<String> statements, StringBuilder buffer) {
        String sql = buffer.toString().trim();
        if (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }
        if (!sql.isBlank()) {
            statements.add(sql);
        }
        buffer.setLength(0);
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
