package project.bd.database;

/** Configuración de PostgreSQL obtenida desde variables de entorno. */
public record DatabaseConfig(String url, String user, String password) {

    public DatabaseConfig {
        url = require(url, "DB_URL");
        user = require(user, "DB_USER");
        password = require(password, "DB_PASSWORD");
    }

    public static DatabaseConfig fromEnvironment() { // recuerda configurar las variables de entorno DB_URL, DB_USER, DB_PASSWORD antes de ejecutar
            return new DatabaseConfig(
                System.getenv("DB_URL"),
                System.getenv("DB_USER"),
                System.getenv("DB_PASSWORD"));
    }

    private static String require(String value, String variableName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Debes definir la variable de entorno " + variableName + " antes de iniciar el bot.");
        }
        return value.trim();
    }
}
