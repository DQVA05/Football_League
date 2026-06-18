package project.bd;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import project.bd.bot.SoccerBot;
import project.bd.database.DatabaseConfig;
import project.bd.service.LeagueDataService;
import project.bd.service.PostgresLeagueDataService;

/** Punto de entrada: configura PostgreSQL, construye y registra SoccerBot. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws TelegramApiException {
        String username = requireEnvironmentVariable("TELEGRAM_BOT_USERNAME");
        String token = requireEnvironmentVariable("TELEGRAM_BOT_TOKEN");

        DatabaseConfig databaseConfig = DatabaseConfig.fromEnvironment();
        LeagueDataService dataService = new PostgresLeagueDataService(databaseConfig);

        SoccerBot soccerBot = new SoccerBot(username, token, dataService);
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(soccerBot);

        System.out.println("SoccerBot iniciado correctamente como @" + username);
        System.out.println("Conexión PostgreSQL activa: " + databaseConfig.url());
    }

    private static String requireEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Debes definir la variable de entorno " + name + " antes de iniciar el bot.");
        }
        return value;
    }
}
