package project.bd.bot;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

public class SoccerBot extends TelegramLongPollingBot {

    /* >PRINCIPAL METHODS< */
        @Override
    public void onUpdateReceived(Update update) {
        System.out.println("Mensaje recibido");
        
           if (update.hasMessage()) {
            processMessage(update);
        }

        if (update.hasCallbackQuery()) {
            processCallback(update);

        }
    }

    @Override
    public String getBotUsername() {
        return "nombre_de_tu_bot";
    }

    @Override
    public String getBotToken() {
        return "TOKEN_DEL_BOT";
    }





        /* >PROCESS METHODS */
        private void processMessage(Update update) {

        UserBot user = searchUserBot(update);
        TodoTask task;
        if (user == null) {
            user = createUser(update);
        }

        String text = update.getMessage()
                .getText();

        if ("/start".equals(text)) {

            sendMainMenu(user);

            return;
        }
        switch (user.getState()) {
            case ADDING_TASK:
                if (user.searchTask(text) != null) {
                     //si la tarea ya existe, no se crea 
                    sendMessage(
                            user.getUserId(),
                            "⚠️ Ya existe una tarea con ese nombre");

                    return;

                }
                task = user.CreateTask(text);

                sendMessage(
                        user.getUserId(),
                        "✅ Tarea creada");

                user.setState(
                        UserState.IDLE);

                sendMainMenu(user);

                break;
            case EDITING_TASK:

                task = user.searchTask(text);

                if (task == null) {

                    sendMessage(
                            user.getUserId(),
                            "❌ No existe esa tarea");
                    sendMainMenu(user);

                    return;
                }

                user.setTaskAtmoment(task);

                sendMessage(
                        user.getUserId(),
                        "Tarea seleccionada");
                          sendMessage(
                        user.getUserId(),
                        "Cambie el nombre de la tarea  seleccionada");
                user.setState(UserState.MODYFING_TASK);

                break;
            case MODYFING_TASK:
               task = user.getTodoTask().get(user.getTaskAtmoment().getTaskName());
               user.getTodoTask().remove(task.getTaskName());
               task.setTaskName(text);
                user.getTodoTask().put(text, task);
                user.getTodoTask().get(user.getTaskAtmoment().getTaskName()).setTaskName(text);
                System.out.println("Task name modified to: " + text);
                user.getTaskAtmoment().setTaskName(text);

                
                sendMessage(
                        user.getUserId(),
                        "Tarea modificada");
                user.setState(UserState.IDLE);
                sendMainMenu(user);
                break;

            case DELETING_TASK:

                task = user.searchTask(text);

                if (task == null) {

                    sendMessage(
                            user.getUserId(),
                            "❌ Tarea no encontrada");

                    return;
                }

                user.getTodoTask().remove(text);

                sendMessage(
                        user.getUserId(),
                        "🗑 Tarea eliminada");
                sendMainMenu(user);

                user.setState(UserState.IDLE);

                break;
            default:
                break;
        }

    }
    private void processCallback(Update update) { /*
                                                   * Normalmente se responde primero el callback y luego se procesa la
                                                   * lógica:*/
                                                   

        try {

            AnswerCallbackQuery answer = new AnswerCallbackQuery();

            answer.setCallbackQueryId(
                    update.getCallbackQuery().getId());

            execute(answer);

        } catch (TelegramApiException e) {
            e.printStackTrace();
        }

        String callback = update.getCallbackQuery()
                .getData();

        Long chatId = update.getCallbackQuery()
                .getMessage()
                .getChatId();

        UserBot user = data.getDataHash()
                .get(chatId);

        receiveButton(callback, user);
    }


    /*<Send Message Methods> its like interface */

    public void sendText(Long who, String what) { // interfaz
        SendMessage sm = SendMessage.builder()
                .chatId(who.toString()) // Who are we sending a message to
                .text(what).build(); // Message content
        try {
            execute(sm); // Actually sending the message
        } catch (TelegramApiException e) {
            throw new RuntimeException(e); // Any error will be printed here
        }

    }

    public void sendMessage(Long user_id, String text) {
        // Implementa el envío de mensajes aquí
        sendText(user_id, text);
    }

    public void sendButtons(Update update) {
        var next = InlineKeyboardButton.builder()
                .text("Next").callbackData("next")
                .build();

        var back = InlineKeyboardButton.builder()
                .text("Back").callbackData("back")
                .build();

        var url = InlineKeyboardButton.builder()
                .text("Tutorial")
                .url("https://core.telegram.org/bots/api")
                .build();
    }

    public void showTasks(UserBot user) {

        if (user.getTodoTask().isEmpty()) {

            sendMessage(
                    user.getUserId(),
                    "📭 No tienes tareas registradas");

            return;
        }

        StringBuilder sb = new StringBuilder();

        sb.append("📋 Tus tareas:\n\n");

        for (TodoTask task : user.getTodoTask().values()) {

            sb.append("- ")
                    .append(task.getTaskName())
                    .append("\n");
        }

        sendMessage(
                user.getUserId(),
                sb.toString());
    }

    /* <User Methods> */

    public UserBot createUser(Update update) {
        var msg = update.getMessage();
        var user = msg.getFrom();
        long chatId = user.getId();
        UserBot userBot = searchUserBot(update);

        if (userBot == null) { // sospecha #1 creo que todavía no entiendo el uso de los equals estudiarlo más
                               // a fondo.
            userBot = new UserBot(chatId, user.getUserName());
            data.getDataHash().put(chatId, userBot);
        }
        System.out.println("Created User!");
        return userBot;
    }

    public UserBot searchUserBot(Update update) {
        var user_id = update.getMessage().getFrom().getId();
        UserBot userBot = data.getDataHash().get(user_id);
        return userBot;

    }
    /* <ReceiveButton Methods> */
     public void receiveButton(String callback, UserBot user) {

        switch (callback) {

            case "ADD_TASK":

                user.setState(
                        UserState.ADDING_TASK);

                sendMessage(
                        user.getUserId(),
                        "✍️ Escribe el nombre de la tarea");

                break;

            case "MODIFY_TASK":

                user.setState(
                        UserState.EDITING_TASK);

                sendMessage(
                        user.getUserId(),
                        "✏️ Escribe el nombre de la tarea a modificar");

                break;

            case "VIEW_TASKS":

                //showTasks(user);

                break;

            case "DELETE_TASK":

                user.setState(
                        UserState.DELETING_TASK);

                sendMessage(
                        user.getUserId(),
                        "🗑 Escribe el nombre de la tarea a eliminar");

                break;

            case "BACK_MAIN":

                sendMainMenu(user);

                break;
        }
    }


    /* <Menu Methods> */

      public void sendMainMenu(UserBot user) {

        SendMessage msg = new SendMessage();

        msg.setChatId(user.getUserId());

        msg.setText(
                """
                        📝 Todo Bot

                        Selecciona una opción:
                        """);

        msg.setReplyMarkup(
                MenuKeyboard.buildMainMenu());

        try {
            execute(msg);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    

    /* Repair this Method */


}
