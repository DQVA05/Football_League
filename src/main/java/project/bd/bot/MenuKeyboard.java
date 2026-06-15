package project.bd.bot;
import java.util.List;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

public class MenuKeyboard {

    public static InlineKeyboardMarkup buildMainMenu() { // modify bc doesnt complies with project logic 

        InlineKeyboardButton add =
                InlineKeyboardButton.builder()
                        .text("➕ Añadir tarea")
                        .callbackData("ADD_TASK")
                        .build();

        InlineKeyboardButton modify =
                InlineKeyboardButton.builder()
                        .text("✏️ Modificar tarea")
                        .callbackData("MODIFY_TASK")
                        .build();

        InlineKeyboardButton view =
                InlineKeyboardButton.builder()
                        .text("📋 Ver tareas")
                        .callbackData("VIEW_TASKS")
                        .build();

        InlineKeyboardButton delete =
                InlineKeyboardButton.builder()
                        .text("🗑 Eliminar tarea")
                        .callbackData("DELETE_TASK")
                        .build();

        List<List<InlineKeyboardButton>> rows = List.of(
                List.of(add),
                List.of(modify),
                List.of(view),
                List.of(delete)
        );

        return InlineKeyboardMarkup.builder()
                .keyboard(rows)
                .build();
    }
}