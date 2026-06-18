package project.bd;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import project.bd.bot.SoccerBot;
import project.bd.demo.DemoFederationFactory;
import project.bd.logic.Football_Federation;

/** Punto de entrada: solamente construye y registra SoccerBot. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws TelegramApiException {
        String username = requireEnvironmentVariable("TELEGRAM_BOT_USERNAME");
        String token = requireEnvironmentVariable("TELEGRAM_BOT_TOKEN");

        // Para probar el bot inmediatamente se cargan datos de demostración.
        // Sustituye esta línea por tu servicio JDBC cuando conectes PostgreSQL.
        Football_Federation federation = DemoFederationFactory.create();

        SoccerBot soccerBot = new SoccerBot(username, token, federation);
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(soccerBot);

        System.out.println("SoccerBot iniciado correctamente como @" + username);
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
