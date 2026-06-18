package project.bd.bot;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import project.bd.logic.Football_Federation;
import project.bd.logic.Gol;
import project.bd.logic.Kind_of_Goal;
import project.bd.logic.League;
import project.bd.logic.Match;
import project.bd.logic.Season;
import project.bd.logic.SoccerPlayer;
import project.bd.logic.Stadium;
import project.bd.logic.Team;
import project.bd.logic.Trainer;
import project.bd.service.InMemoryLeagueDataService;
import project.bd.service.LeagueDataService;
import project.bd.service.OperationResult;

/**
 * Controlador conversacional del bot.
 *
 * El bot presenta menús y recopila datos. Todas las operaciones CRUD se delegan
 * a LeagueDataService para que la implementación en memoria pueda sustituirse
 * posteriormente por una implementación JDBC.
 */
public class SoccerBot extends TelegramLongPollingBot {

    private static final int TELEGRAM_MESSAGE_LIMIT = 4000;

    private static final List<DateTimeFormatter> ACCEPTED_DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT)
    );

    private final ConcurrentHashMap<Long, UserBot> users = new ConcurrentHashMap<>();
    private final LeagueDataService dataService;
    private final String botUsername;
    private final String botToken;

    public SoccerBot(String botUsername, String botToken, Football_Federation federation) {
        this(botUsername, botToken, new InMemoryLeagueDataService(federation));
    }

    public SoccerBot(String botUsername, String botToken, LeagueDataService dataService) {
        this.botUsername = requireText(botUsername, "El nombre del bot no puede estar vacío.");
        this.botToken = requireText(botToken, "El token del bot no puede estar vacío.");
        this.dataService = Objects.requireNonNull(dataService, "El servicio de datos no puede ser null.");
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update != null) {
            try {
                if (update.hasCallbackQuery()) {
                    processCallback(update);
                } else if (update.hasMessage()) {
                    processMessage(update);
                }
            } catch (RuntimeException exception) {
                exception.printStackTrace();
                Long chatId = extractChatId(update);
                if (chatId != null) {
                    sendMessage(chatId,
                            "❌ Ocurrió un error al procesar la operación. "
                            + "Usa /menu para recuperar la navegación.");
                }
            }
        }
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    // ───────────────────────────── Mensajes ───────────────────────────────────

    private void processMessage(Update update) {
        if (update.getMessage() != null) {
            long chatId = update.getMessage().getChatId();
            String username = update.getMessage().getFrom() == null
                    ? null
                    : update.getMessage().getFrom().getUserName();
            UserBot user = getOrCreateUser(chatId, username);

            if (!update.getMessage().hasText()) {
                sendMessage(chatId, "ℹ️ Usa los botones o envía el texto solicitado.");
                showCurrentMenu(user);
            } else {
                processText(user, update.getMessage().getText().trim());
            }
        }
    }

    private void processText(UserBot user, String text) {
        boolean commandHandled = true;
        if ("/start".equalsIgnoreCase(text)) {
            user.resetAll();
            sendWelcome(user);
            showMainMenu(user);
        } else if ("/menu".equalsIgnoreCase(text)) {
            showCurrentMenu(user);
        } else if ("/cancel".equalsIgnoreCase(text)) {
            cancelCurrentOperation(user);
        } else {
            commandHandled = false;
        }

        if (!commandHandled) {
            switch (user.getState()) {
                case ASKING_DATE -> processReportDateInput(user, text);
                case ASKING_SEARCH_QUERY -> processSearchInput(user, text);
                case ASKING_FORM_VALUE -> processFormTextInput(user, text);
                default -> {
                    sendMessage(user.getUserId(),
                            "Usa los botones del menú. Escribe /menu para recuperar la pantalla actual.");
                    showCurrentMenu(user);
                }
            }
        }
    }

    private void processSearchInput(UserBot user, String text) {
        ManagedEntity entity = user.getManagedEntity();
        if (entity == null) {
            showManagementEntityMenu(user);
        } else {
            List<Object> records = dataService.search(entity, text);
            if (records.isEmpty()) {
                sendMessage(user.getUserId(),
                        "🔎 No se encontraron " + entity.plural() + " con «" + text + "».\n"
                        + "Escribe otra búsqueda, usa * para mostrar todo o /cancel para salir.");
            } else {
                setRecordSelection(user, records);
                user.setState(UserState.SELECTING_RECORD);
                sendSelectionPage(
                        user,
                        "🔎 Resultados encontrados. Selecciona un registro:",
                        Callbacks.RECORD_PREFIX,
                        Callbacks.BACK_ENTITY_ACTIONS,
                        false);
            }
        }
    }

    private void processFormTextInput(UserBot user, String text) {
        FormField field = user.getPendingField();
        if (field == null) {
            showCrudMenu(user);
        } else {
            ParsedInput parsed = parseInput(field, text);
            if (!parsed.valid()) {
                sendMessageWithKeyboard(
                        user.getUserId(),
                        "❌ " + parsed.error() + "\n\n" + field.prompt(),
                        MenuKeyboard.buildCancelFormMenu());
            } else {
                acceptFormValue(user, parsed.value());
            }
        }
    }

    private void processReportDateInput(UserBot user, String text) {
        LocalDate date = parseDate(text);
        Season season = user.getSeasonSelected();
        boolean valid = true;

        if (date == null) {
            valid = false;
            sendMessage(user.getUserId(),
                    "❌ Fecha inválida. Escríbela como 2026-06-17 o 17/06/2026.");
        } else if (season == null) {
            valid = false;
            sendMessage(user.getUserId(), "⚠️ Primero debes seleccionar una temporada.");
            showLeagueSelection(user);
        } else if (date.isBefore(season.getStartDate()) || date.isAfter(season.getEndDate())) {
            valid = false;
            sendMessage(user.getUserId(),
                    "⚠️ La fecha está fuera de la temporada: " + formatSeasonRange(season) + ".");
        }

        if (valid) {
            user.setDateSelected(date);
            List<Stadium> stadiums = sortedStadiums(season);
            user.setState(UserState.SELECTING_STADIUM);
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "🏟️ Selecciona un estadio o consulta todos los partidos del " + date + ":",
                    MenuKeyboard.buildStadiumMenu(stadiums));
        }
    }

    // ───────────────────────────── Callbacks ──────────────────────────────────

    private void processCallback(Update update) {
        acknowledgeCallback(update);
        if (update.getCallbackQuery() != null && update.getCallbackQuery().getMessage() != null) {
            long chatId = update.getCallbackQuery().getMessage().getChatId();
            String username = update.getCallbackQuery().getFrom() == null
                    ? null
                    : update.getCallbackQuery().getFrom().getUserName();
            UserBot user = getOrCreateUser(chatId, username);
            String callback = update.getCallbackQuery().getData();
            if (callback != null) {
                dispatchCallback(user, callback);
            }
        }
    }

    private void dispatchCallback(UserBot user, String callback) {
        boolean handled = processGlobalNavigation(user, callback);

        if (!handled && callback.startsWith(Callbacks.PAGE_PREFIX)) {
            handled = true;
            changeSelectionPage(user, callback);
        }
        if (!handled && Callbacks.MAIN_REPORTS.equals(callback)) {
            handled = true;
            user.resetReportNavigation();
            showLeagueSelection(user);
        }
        if (!handled && Callbacks.MAIN_MANAGEMENT.equals(callback)) {
            handled = true;
            user.resetManagementContext();
            showManagementEntityMenu(user);
        }
        if (!handled && callback.startsWith(Callbacks.MANAGED_ENTITY_PREFIX)) {
            handled = true;
            selectManagedEntity(user, callback);
        }
        if (!handled && callback.startsWith(Callbacks.CRUD_ACTION_PREFIX)) {
            handled = true;
            selectCrudAction(user, callback);
        }
        if (!handled && callback.startsWith(Callbacks.RECORD_PREFIX)) {
            handled = true;
            selectCrudRecord(user, callback);
        }
        if (!handled && callback.startsWith(Callbacks.FIELD_PREFIX)) {
            handled = true;
            selectUpdateField(user, callback);
        }
        if (!handled && callback.startsWith(Callbacks.RELATION_PREFIX)) {
            handled = true;
            selectRelationValue(user, callback);
        }
        if (!handled && callback.startsWith(Callbacks.OPTION_PREFIX)) {
            handled = true;
            selectOptionValue(user, callback);
        }
        if (!handled && Callbacks.OPTIONAL_NONE.equals(callback)) {
            handled = true;
            acceptOptionalNone(user);
        }
        if (!handled && Callbacks.CONFIRM_DELETE.equals(callback)) {
            handled = true;
            confirmDelete(user);
        }
        if (!handled && Callbacks.CANCEL_DELETE.equals(callback)) {
            handled = true;
            showCrudMenu(user);
        }

        if (!handled) {
            handled = processReportSelection(user, callback);
        }
        if (!handled) {
            processReportCallback(user, callback);
        }
    }

    private boolean processGlobalNavigation(UserBot user, String callback) {
        boolean handled = true;
        if (Callbacks.BACK_MAIN.equals(callback)) {
            user.resetAll();
            showMainMenu(user);
        } else if (Callbacks.BACK_MANAGEMENT.equals(callback)) {
            user.resetManagementContext();
            showManagementEntityMenu(user);
        } else if (Callbacks.BACK_ENTITY_ACTIONS.equals(callback)
                || Callbacks.CANCEL_FORM.equals(callback)) {
            clearCurrentCrudOperation(user);
            showCrudMenu(user);
        } else if (Callbacks.BACK_LEAGUES.equals(callback)) {
            user.resetReportNavigation();
            showLeagueSelection(user);
        } else if (Callbacks.BACK_SEASONS.equals(callback)) {
            user.clearSeasonContext();
            showSeasonSelection(user);
        } else if (Callbacks.BACK_REPORTS.equals(callback)) {
            user.clearReportContext();
            showReportMenu(user);
        } else {
            handled = false;
        }
        return handled;
    }

    private boolean processReportSelection(UserBot user, String callback) {
        boolean handled = true;
        if (callback.startsWith(Callbacks.SELECT_LEAGUE_PREFIX)) {
            selectLeague(user, callback);
        } else if (callback.startsWith(Callbacks.SELECT_SEASON_PREFIX)) {
            selectSeason(user, callback);
        } else if (callback.startsWith(Callbacks.SELECT_TEAM_1_PREFIX)) {
            selectFirstTeam(user, callback);
        } else if (callback.startsWith(Callbacks.SELECT_TEAM_2_PREFIX)) {
            selectSecondTeam(user, callback);
        } else if (callback.startsWith(Callbacks.SELECT_STATUS_TEAM_PREFIX)) {
            selectStatusTeam(user, callback);
        } else if (Callbacks.ALL_STADIUMS.equals(callback)) {
            showMatchesBySelectedDate(user, null);
        } else if (callback.startsWith(Callbacks.SELECT_STADIUM_PREFIX)) {
            selectStadium(user, callback);
        } else {
            handled = false;
        }
        return handled;
    }

    // ───────────────────────────── Menú principal ─────────────────────────────

    private void sendWelcome(UserBot user) {
        String name = user.getUserName() == null || user.getUserName().isBlank()
                ? ""
                : " @" + user.getUserName();
        sendMessage(user.getUserId(),
                "⚽ *SOCCER BOT*\n"
                + "━━━━━━━━━━━━━━━━━━━━━\n"
                + "¡Bienvenido" + name + "!\n\n"
                + "🏟️  Gestión completa de tu liga de fútbol\n"
                + "📊  Reportes · Partidos · Estadísticas\n"
                + "🛠️  Administra equipos, jugadores y más\n"
                + "━━━━━━━━━━━━━━━━━━━━━\n"
                + "Usa los botones para navegar.");
    }

    private void showMainMenu(UserBot user) {
        user.setState(UserState.MAIN_MENU);
        sendMessageWithKeyboard(
                user.getUserId(),
                "🏠 MENÚ PRINCIPAL\n━━━━━━━━━━━━━━━━━━━━━\n¿Qué deseas hacer hoy?",
                MenuKeyboard.buildMainMenu());
    }

    private void showCurrentMenu(UserBot user) {
        sanitizeReportContext(user);
        switch (user.getState()) {
            case SELECTING_MANAGEMENT_ENTITY -> showManagementEntityMenu(user);
            case SELECTING_CRUD_ACTION, ASKING_SEARCH_QUERY, SELECTING_RECORD,
                    SELECTING_FIELD, ASKING_FORM_VALUE, SELECTING_RELATION,
                    SELECTING_OPTION, CONFIRMING_DELETE -> showCrudRecoveryMenu(user);
            case SELECTING_LEAGUE -> showLeagueSelection(user);
            case SELECTING_SEASON -> showSeasonSelection(user);
            case SELECTING_REPORT, SELECTING_TEAM_1, SELECTING_TEAM_2,
                    ASKING_DATE, SELECTING_STADIUM, SELECTING_TEAM_STATUS -> showReportMenu(user);
            default -> showMainMenu(user);
        }
    }

    private void cancelCurrentOperation(UserBot user) {
        boolean managementFlow = user.getManagedEntity() != null
                && user.getState() != UserState.SELECTING_REPORT;
        if (managementFlow) {
            clearCurrentCrudOperation(user);
            showCrudMenu(user);
        } else if (user.getLeagueSelected() != null && user.getSeasonSelected() != null) {
            user.clearReportContext();
            showReportMenu(user);
        } else {
            showMainMenu(user);
        }
    }

    // ───────────────────────────── Administración ─────────────────────────────

    private void showManagementEntityMenu(UserBot user) {
        user.setState(UserState.SELECTING_MANAGEMENT_ENTITY);
        sendMessageWithKeyboard(
                user.getUserId(),
                "🛠️ ADMINISTRACIÓN DE DATOS\n"
                + "━━━━━━━━━━━━━━━━━━━━━\n"
                + "Selecciona qué tipo de dato deseas gestionar:",
                MenuKeyboard.buildManagementEntityMenu());
    }

    private void selectManagedEntity(UserBot user, String callback) {
        ManagedEntity entity = parseEnum(
                callback.substring(Callbacks.MANAGED_ENTITY_PREFIX.length()),
                ManagedEntity.class);
        if (entity == null) {
            sendMessage(user.getUserId(), "⚠️ Tipo de dato no válido.");
            showManagementEntityMenu(user);
        } else {
            user.resetManagementContext();
            user.setManagedEntity(entity);
            showCrudMenu(user);
        }
    }

    private void showCrudMenu(UserBot user) {
        ManagedEntity entity = user.getManagedEntity();
        if (entity == null) {
            showManagementEntityMenu(user);
        } else {
            user.setState(UserState.SELECTING_CRUD_ACTION);
            int total = dataService.findAll(entity).size();
            sendMessageWithKeyboard(
                    user.getUserId(),
                    MenuKeyboard.entityIcon(entity) + " " + entity.plural().toUpperCase(Locale.ROOT) + "\n"
                    + "━━━━━━━━━━━━━━━━━━━━━\n"
                    + "📋 Registros: " + total + "\n\n"
                    + "Elige una operación:",
                    MenuKeyboard.buildCrudMenu(entity));
        }
    }

    private void showCrudRecoveryMenu(UserBot user) {
        if (user.getManagedEntity() == null) {
            showManagementEntityMenu(user);
        } else if (user.getState() == UserState.ASKING_FORM_VALUE
                && user.getPendingField() != null) {
            showFieldPrompt(user, user.getPendingField());
        } else if (user.getState() == UserState.SELECTING_RELATION
                || user.getState() == UserState.SELECTING_RECORD) {
            showCurrentSelectionPage(user);
        } else if (user.getState() == UserState.SELECTING_OPTION
                && user.getPendingField() != null) {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    user.getPendingField().prompt(),
                    MenuKeyboard.buildOptionMenu(user.getPendingField()));
        } else {
            showCrudMenu(user);
        }
    }

    private void selectCrudAction(UserBot user, String callback) {
        CrudAction action = parseEnum(
                callback.substring(Callbacks.CRUD_ACTION_PREFIX.length()),
                CrudAction.class);
        if (action == null || user.getManagedEntity() == null) {
            sendMessage(user.getUserId(), "⚠️ Operación no válida.");
            showCrudMenu(user);
        } else {
            user.setCrudAction(action);
            user.setSelectedRecord(null);
            user.setPendingField(null);
            user.getFormValues().clear();
            switch (action) {
                case CREATE -> startCreateFlow(user);
                case SEARCH -> askSearchQuery(user);
                case UPDATE, DELETE -> showRecordsForAction(user);
            }
        }
    }

    private void startCreateFlow(UserBot user) {
        user.beginForm();
        user.setCrudAction(CrudAction.CREATE);
        promptNextCreateField(user);
    }

    private void askSearchQuery(UserBot user) {
        user.setState(UserState.ASKING_SEARCH_QUERY);
        sendMessageWithKeyboard(
                user.getUserId(),
                "🔎 Escribe el ID, nombre o cualquier dato de "
                + user.getManagedEntity().plural() + ".\n"
                + "Usa * para mostrar todos los registros.",
                MenuKeyboard.buildCancelFormMenu());
    }

    private void showRecordsForAction(UserBot user) {
        ManagedEntity entity = user.getManagedEntity();
        List<Object> records = dataService.findAll(entity);
        if (records.isEmpty()) {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📭 No hay " + entity.plural() + " disponibles para "
                    + user.getCrudAction().label().toLowerCase(Locale.ROOT) + ".",
                    MenuKeyboard.buildOperationResultMenu());
        } else {
            setRecordSelection(user, records);
            user.setState(UserState.SELECTING_RECORD);
            sendSelectionPage(
                    user,
                    "Selecciona el registro que deseas "
                    + user.getCrudAction().label().toLowerCase(Locale.ROOT) + ":",
                    Callbacks.RECORD_PREFIX,
                    Callbacks.BACK_ENTITY_ACTIONS,
                    false);
        }
    }

    private void setRecordSelection(UserBot user, List<Object> records) {
        List<String> labels = new ArrayList<>();
        for (Object record : records) {
            labels.add(dataService.label(user.getManagedEntity(), record));
        }
        user.setSelectionData(records, labels);
    }

    private void selectCrudRecord(UserBot user, String callback) {
        Integer index = parseIndex(callback, Callbacks.RECORD_PREFIX);
        Object record = getByIndex(user.getSelectionOptions(), index);
        if (record == null || user.getManagedEntity() == null || user.getCrudAction() == null) {
            sendMessage(user.getUserId(), "⚠️ El registro ya no está disponible.");
            showRecordsForAction(user);
        } else {
            user.setSelectedRecord(record);
            switch (user.getCrudAction()) {
                case SEARCH -> showRecordDetails(user, record);
                case UPDATE -> showUpdateFields(user);
                case DELETE -> askDeleteConfirmation(user);
                case CREATE -> showCrudMenu(user);
            }
        }
    }

    private void showRecordDetails(UserBot user, Object record) {
        sendLongMessage(
                user.getUserId(),
                dataService.details(user.getManagedEntity(), record),
                MenuKeyboard.buildOperationResultMenu());
    }

    private void showUpdateFields(UserBot user) {
        List<FormField> fields = DataFormFactory.updateFields(
                user.getManagedEntity(),
                user.getSelectedRecord());
        user.setState(UserState.SELECTING_FIELD);
        sendMessageWithKeyboard(
                user.getUserId(),
                dataService.details(user.getManagedEntity(), user.getSelectedRecord())
                + "\n\n✏️ Selecciona el campo que deseas modificar:",
                MenuKeyboard.buildFieldMenu(fields));
    }

    private void selectUpdateField(UserBot user, String callback) {
        List<FormField> fields = DataFormFactory.updateFields(
                user.getManagedEntity(),
                user.getSelectedRecord());
        Integer index = parseIndex(callback, Callbacks.FIELD_PREFIX);
        FormField field = getByIndex(fields, index);
        if (field == null) {
            sendMessage(user.getUserId(), "⚠️ Campo no válido.");
            showUpdateFields(user);
        } else {
            user.setPendingField(field);
            showFieldPrompt(user, field);
        }
    }

    private void askDeleteConfirmation(UserBot user) {
        user.setState(UserState.CONFIRMING_DELETE);
        sendMessageWithKeyboard(
                user.getUserId(),
                "⚠️ CONFIRMAR ELIMINACIÓN\n\n"
                + dataService.details(user.getManagedEntity(), user.getSelectedRecord())
                + "\n\nLa eliminación puede afectar partidos y reportes relacionados.",
                MenuKeyboard.buildDeleteConfirmationMenu());
    }

    private void confirmDelete(UserBot user) {
        if (user.getState() != UserState.CONFIRMING_DELETE || user.getSelectedRecord() == null) {
            showCrudMenu(user);
        } else {
            OperationResult result = dataService.delete(
                    user.getManagedEntity(),
                    user.getSelectedRecord());
            user.setSelectedRecord(null);
            user.setPendingField(null);
            user.getFormValues().clear();
            showOperationResult(user, result);
        }
    }

    private void promptNextCreateField(UserBot user) {
        List<FormField> fields = DataFormFactory.createFields(
                user.getManagedEntity(),
                user.getFormValues());
        FormField next = null;
        for (FormField field : fields) {
            if (!user.getFormValues().containsKey(field.key()) && next == null) {
                next = field;
            }
        }

        if (next == null) {
            OperationResult result = dataService.create(
                    user.getManagedEntity(),
                    user.getFormValues());
            user.setSelectedRecord(result.record());
            showOperationResult(user, result);
        } else {
            user.setPendingField(next);
            showFieldPrompt(user, next);
        }
    }

    private void showFieldPrompt(UserBot user, FormField field) {
        switch (field.kind()) {
            case TEXT, INTEGER, DATE -> {
                user.setState(UserState.ASKING_FORM_VALUE);
                sendMessageWithKeyboard(
                        user.getUserId(),
                        formProgress(user) + "\n\n" + field.prompt(),
                        MenuKeyboard.buildCancelFormMenu());
            }
            case RELATION -> showRelationOptions(user, field);
            case OPTION -> {
                user.setState(UserState.SELECTING_OPTION);
                sendMessageWithKeyboard(
                        user.getUserId(),
                        formProgress(user) + "\n\n" + field.prompt(),
                        MenuKeyboard.buildOptionMenu(field));
            }
        }
    }

    private void showRelationOptions(UserBot user, FormField field) {
        List<Object> options = dataService.relationOptions(
                field,
                user.getFormValues(),
                user.getSelectedRecord());
        if (options.isEmpty() && field.required()) {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📭 No existen opciones válidas para «" + field.label() + "».\n"
                    + "Agrega primero los datos relacionados y vuelve a intentarlo.",
                    MenuKeyboard.buildOperationResultMenu());
        } else {
            List<String> labels = new ArrayList<>();
            for (Object option : options) {
                labels.add(dataService.label(field.relationType(), option));
            }
            user.setSelectionData(options, labels);
            user.setState(UserState.SELECTING_RELATION);
            sendSelectionPage(
                    user,
                    formProgress(user) + "\n\n" + field.prompt(),
                    Callbacks.RELATION_PREFIX,
                    Callbacks.CANCEL_FORM,
                    !field.required());
        }
    }

    private void selectRelationValue(UserBot user, String callback) {
        Integer index = parseIndex(callback, Callbacks.RELATION_PREFIX);
        Object selected = getByIndex(user.getSelectionOptions(), index);
        if (selected == null || user.getPendingField() == null) {
            sendMessage(user.getUserId(), "⚠️ La opción seleccionada ya no está disponible.");
            showFieldPrompt(user, user.getPendingField());
        } else {
            acceptFormValue(user, selected);
        }
    }

    private void selectOptionValue(UserBot user, String callback) {
        FormField field = user.getPendingField();
        Integer index = parseIndex(callback, Callbacks.OPTION_PREFIX);
        String selected = field == null ? null : getByIndex(field.options(), index);
        if (selected == null) {
            sendMessage(user.getUserId(), "⚠️ Opción no válida.");
            showCrudMenu(user);
        } else {
            acceptFormValue(user, selected);
        }
    }

    private void acceptOptionalNone(UserBot user) {
        FormField field = user.getPendingField();
        if (field != null && !field.required()) {
            acceptFormValue(user, null);
        } else {
            sendMessage(user.getUserId(), "⚠️ Ese campo es obligatorio.");
            showFieldPrompt(user, field);
        }
    }

    private void acceptFormValue(UserBot user, Object value) {
        FormField field = user.getPendingField();
        if (field == null) {
            showCrudMenu(user);
        } else if (user.getCrudAction() == CrudAction.CREATE) {
            user.getFormValues().put(field.key(), value);
            user.setPendingField(null);
            promptNextCreateField(user);
        } else if (user.getCrudAction() == CrudAction.UPDATE) {
            OperationResult result = dataService.update(
                    user.getManagedEntity(),
                    user.getSelectedRecord(),
                    field.key(),
                    value);
            if (result.success() && result.record() != null) {
                user.setSelectedRecord(result.record());
            }
            user.setPendingField(null);
            showOperationResult(user, result);
        } else {
            showCrudMenu(user);
        }
    }

    private void showOperationResult(UserBot user, OperationResult result) {
        String icon = result.success() ? "✅" : "❌";
        StringBuilder text = new StringBuilder(icon).append(' ').append(result.message());
        if (result.success() && result.record() != null) {
            text.append("\n━━━━━━━━━━━━━━━━━━━━━\n")
                .append(dataService.details(user.getManagedEntity(), result.record()));
        }
        sendLongMessage(user.getUserId(), text.toString(), MenuKeyboard.buildOperationResultMenu());
    }

    private String formProgress(UserBot user) {
        String operation = user.getCrudAction() == CrudAction.UPDATE ? "Modificar" : "Agregar";
        String entity = user.getManagedEntity().singular().toLowerCase(Locale.ROOT);
        if (user.getCrudAction() == CrudAction.CREATE) {
            int completed = user.getFormValues().size();
            int total = DataFormFactory.createFields(
                    user.getManagedEntity(),
                    user.getFormValues()).size();
            return "📝 " + operation + " " + entity
                    + "\n┌ Progreso: " + completed + "/" + total
                    + " " + progressBar(completed, total);
        }
        return "✏️ " + operation + " " + entity;
    }

    /** Barra de progreso para el formulario CRUD (máx 5 bloques). */
    private static String progressBar(int done, int total) {
        if (total <= 0) return "";
        int filled = (int) Math.round((double) done / total * 5);
        filled = Math.max(0, Math.min(5, filled));
        return "[" + "■".repeat(filled) + "□".repeat(5 - filled) + "]";
    }

    private void clearCurrentCrudOperation(UserBot user) {
        user.setCrudAction(null);
        user.setSelectedRecord(null);
        user.setPendingField(null);
        user.getFormValues().clear();
        user.getSelectionOptions().clear();
        user.getSelectionLabels().clear();
    }

    private void changeSelectionPage(UserBot user, String callback) {
        Integer page = parseIndex(callback, Callbacks.PAGE_PREFIX);
        if (page != null) {
            user.setSelectionPage(page);
        }
        showCurrentSelectionPage(user);
    }

    private void showCurrentSelectionPage(UserBot user) {
        if (user.getState() == UserState.SELECTING_RELATION && user.getPendingField() != null) {
            sendSelectionPage(
                    user,
                    user.getPendingField().prompt(),
                    Callbacks.RELATION_PREFIX,
                    Callbacks.CANCEL_FORM,
                    !user.getPendingField().required());
        } else if (user.getState() == UserState.SELECTING_RECORD) {
            sendSelectionPage(
                    user,
                    "Selecciona un registro:",
                    Callbacks.RECORD_PREFIX,
                    Callbacks.BACK_ENTITY_ACTIONS,
                    false);
        } else {
            showCrudMenu(user);
        }
    }

    private void sendSelectionPage(
            UserBot user,
            String title,
            String prefix,
            String backCallback,
            boolean includeNone) {
        sendMessageWithKeyboard(
                user.getUserId(),
                title,
                MenuKeyboard.buildSelectionMenu(
                        user.getSelectionLabels(),
                        prefix,
                        user.getSelectionPage(),
                        backCallback,
                        includeNone));
    }

    // ───────────────────────────── Reportes ───────────────────────────────────

    private void showLeagueSelection(UserBot user) {
        List<League> leagues = sortedLeagues();
        user.setState(UserState.SELECTING_LEAGUE);
        if (leagues.isEmpty()) {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📭 No hay ligas cargadas. Puedes agregarlas desde Administración de datos.",
                    MenuKeyboard.buildMainMenu());
        } else {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "🏆 LIGAS DISPONIBLES\n"
                    + "━━━━━━━━━━━━━━━━━━━━━\n"
                    + "Selecciona la liga:",
                    MenuKeyboard.buildLeagueMenu(leagues));
        }
    }

    private void showSeasonSelection(UserBot user) {
        League league = user.getLeagueSelected();
        if (league == null) {
            showLeagueSelection(user);
        } else {
            List<Season> seasons = sortedSeasons(league);
            user.setState(UserState.SELECTING_SEASON);
            String text = seasons.isEmpty()
                    ? "📭 La liga " + leagueName(league) + " no tiene temporadas cargadas."
                    : "📅 TEMPORADAS\n━━━━━━━━━━━━━━━━━━━━━\n🏆 " + leagueName(league) + "\nSelecciona la temporada:";
            sendMessageWithKeyboard(
                    user.getUserId(),
                    text,
                    MenuKeyboard.buildSeasonMenu(seasons));
        }
    }

    private void showReportMenu(UserBot user) {
        sanitizeReportContext(user);
        if (user.getLeagueSelected() == null) {
            showLeagueSelection(user);
        } else if (user.getSeasonSelected() == null) {
            showSeasonSelection(user);
        } else {
            user.setState(UserState.SELECTING_REPORT);
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📊 REPORTES\n"
                    + "━━━━━━━━━━━━━━━━━━━━━\n"
                    + "🏆 " + leagueName(user.getLeagueSelected()) + "\n"
                    + "📅 " + seasonName(user.getSeasonSelected()) + "\n"
                    + "━━━━━━━━━━━━━━━━━━━━━\n"
                    + "Elige el reporte:",
                    MenuKeyboard.buildReportMenu());
        }
    }

    private void selectLeague(UserBot user, String callback) {
        List<League> leagues = sortedLeagues();
        League league = getByIndex(leagues, parseIndex(callback, Callbacks.SELECT_LEAGUE_PREFIX));
        if (league == null) {
            sendMessage(user.getUserId(), "⚠️ No se pudo encontrar esa liga.");
            showLeagueSelection(user);
        } else {
            user.setLeagueSelected(league);
            user.clearSeasonContext();
            showSeasonSelection(user);
        }
    }

    private void selectSeason(UserBot user, String callback) {
        League league = user.getLeagueSelected();
        Season season = league == null
                ? null
                : getByIndex(
                        sortedSeasons(league),
                        parseIndex(callback, Callbacks.SELECT_SEASON_PREFIX));
        if (season == null) {
            sendMessage(user.getUserId(), "⚠️ No se pudo encontrar esa temporada.");
            showSeasonSelection(user);
        } else {
            user.setSeasonSelected(season);
            user.clearReportContext();
            showReportMenu(user);
        }
    }

    private boolean ensureLeagueAndSeason(UserBot user) {
        sanitizeReportContext(user);
        boolean ready = user.getLeagueSelected() != null && user.getSeasonSelected() != null;
        if (!ready) {
            showReportMenu(user);
        }
        return ready;
    }

    private void processReportCallback(UserBot user, String callback) {
        if (ensureLeagueAndSeason(user)) {
            switch (callback) {
                case Callbacks.SHOW_POSITION_TABLE -> showPositionTable(user);
                case Callbacks.SHOW_MATCHES_BY_TEAM -> askFirstTeam(user);
                case Callbacks.SHOW_MATCHES_BY_DATE -> askDate(user);
                case Callbacks.SHOW_BEST_TRAINERS -> showBestTrainers(user);
                case Callbacks.SHOW_STADIUMS_AUDIENCE -> showStadiumsByAudience(user);
                case Callbacks.SHOW_TEAM_STATUS -> askStatusTeam(user);
                case Callbacks.SHOW_DREAM_TEAM -> showDreamTeam(user);
                default -> {
                    sendMessage(user.getUserId(), "⚠️ La opción seleccionada no está disponible.");
                    showReportMenu(user);
                }
            }
        }
    }

    private void askFirstTeam(UserBot user) {
        List<Team> teams = sortedTeams(user);
        user.clearReportContext();
        user.setState(UserState.SELECTING_TEAM_1);
        if (teams.size() < 2) {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📭 Se necesitan al menos dos equipos.",
                    MenuKeyboard.buildBackToReportsMenu());
        } else {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "⚽ Selecciona el primer equipo:",
                    MenuKeyboard.buildTeamMenu(teams, Callbacks.SELECT_TEAM_1_PREFIX, null));
        }
    }

    private void selectFirstTeam(UserBot user, String callback) {
        List<Team> teams = sortedTeams(user);
        Team team = getByIndex(teams, parseIndex(callback, Callbacks.SELECT_TEAM_1_PREFIX));
        if (team == null) {
            sendMessage(user.getUserId(), "⚠️ Primer equipo no válido.");
            askFirstTeam(user);
        } else {
            user.setTeam1Selected(team);
            user.setTeam2Selected(null);
            user.setState(UserState.SELECTING_TEAM_2);
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "Primer equipo: " + teamName(team) + "\nSelecciona el segundo:",
                    MenuKeyboard.buildTeamMenu(teams, Callbacks.SELECT_TEAM_2_PREFIX, team));
        }
    }

    private void selectSecondTeam(UserBot user, String callback) {
        List<Team> teams = sortedTeams(user);
        Team team = getByIndex(teams, parseIndex(callback, Callbacks.SELECT_TEAM_2_PREFIX));
        if (team == null || team == user.getTeam1Selected()) {
            sendMessage(user.getUserId(), "⚠️ Selecciona un equipo diferente.");
            askFirstTeam(user);
        } else {
            user.setTeam2Selected(team);
            showMatchesByTeams(user);
        }
    }

    private void askDate(UserBot user) {
        user.clearReportContext();
        user.setState(UserState.ASKING_DATE);
        sendMessage(user.getUserId(),
                "📅 Escribe la fecha de los partidos.\n"
                + "Formatos: 2026-06-17, 17/06/2026 o 17-06-2026.\n"
                + "Rango: " + formatSeasonRange(user.getSeasonSelected()) + ".\n\n"
                + "Usa /cancel para volver.");
    }

    private void selectStadium(UserBot user, String callback) {
        Season season = user.getSeasonSelected();
        Stadium stadium = season == null
                ? null
                : getByIndex(
                        sortedStadiums(season),
                        parseIndex(callback, Callbacks.SELECT_STADIUM_PREFIX));
        if (stadium == null || user.getDateSelected() == null) {
            sendMessage(user.getUserId(), "⚠️ Estadio no válido.");
            askDate(user);
        } else {
            showMatchesBySelectedDate(user, stadium);
        }
    }

    private void askStatusTeam(UserBot user) {
        List<Team> teams = sortedTeams(user);
        user.clearReportContext();
        user.setState(UserState.SELECTING_TEAM_STATUS);
        if (teams.isEmpty()) {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📭 No hay equipos registrados.",
                    MenuKeyboard.buildBackToReportsMenu());
        } else {
            sendMessageWithKeyboard(
                    user.getUserId(),
                    "📈 Selecciona un equipo:",
                    MenuKeyboard.buildTeamMenu(teams, Callbacks.SELECT_STATUS_TEAM_PREFIX, null));
        }
    }

    private void selectStatusTeam(UserBot user, String callback) {
        List<Team> teams = sortedTeams(user);
        Team team = getByIndex(teams, parseIndex(callback, Callbacks.SELECT_STATUS_TEAM_PREFIX));
        if (team == null) {
            sendMessage(user.getUserId(), "⚠️ Equipo no válido.");
            askStatusTeam(user);
        } else {
            showTeamStatus(user, team);
        }
    }

    private void showPositionTable(UserBot user) {
        Season season = user.getSeasonSelected();
        List<Team> table = season == null ? List.of() : season.getPositionTable();
        StringBuilder report = new StringBuilder();
        report.append("📊 TABLA DE POSICIONES\n")
              .append("━━━━━━━━━━━━━━━━━━━━━\n")
              .append("🏆 ").append(leagueName(user.getLeagueSelected())).append("\n")
              .append("📅 ").append(seasonName(season)).append("\n")
              .append("━━━━━━━━━━━━━━━━━━━━━\n");
        if (table.isEmpty()) {
            report.append("No hay partidos registrados para calcular puntos.");
        } else {
            String[] medals = {"🥇", "🥈", "🥉"};
            for (int i = 0; i < table.size(); i++) {
                Team team = table.get(i);
                String pos = i < medals.length ? medals[i] : (i + 1) + ".";
                report.append(pos).append(" ").append(teamName(team))
                        .append("  —  ").append(season.getTeamPoints(team)).append(" pts\n");
            }
        }
        sendReport(user, report.toString());
    }

    private void showMatchesByTeams(UserBot user) {
        Season season = user.getSeasonSelected();
        Team first = user.getTeam1Selected();
        Team second = user.getTeam2Selected();
        List<Match> matches = season == null || first == null || second == null
                ? List.of()
                : season.getMatchesByTeam(first, second);
        matches = new ArrayList<>(matches);
        matches.sort(Comparator.comparing(Match::getDate, Comparator.nullsLast(Comparator.naturalOrder())));

        StringBuilder report = new StringBuilder();
        report.append("⚽ PARTIDOS ENTRE EQUIPOS\n")
                .append("━━━━━━━━━━━━━━━━━━━━━\n")
                .append(teamName(first)).append(" vs ").append(teamName(second)).append("\n")
                .append("━━━━━━━━━━━━━━━━━━━━━\n");
        if (matches.isEmpty()) {
            report.append("No existen enfrentamientos registrados.");
        } else {
            for (Match match : matches) {
                report.append("🥅 ").append(matchSummary(match)).append('\n');
                appendGoalsForTeam(report, match, match.getLocalTeam());
                appendGoalsForTeam(report, match, match.getVisitor_Team());
                report.append('\n');
            }
        }
        sendReport(user, report.toString());
    }

    private void showMatchesBySelectedDate(UserBot user, Stadium stadium) {
        Season season = user.getSeasonSelected();
        LocalDate date = user.getDateSelected();
        List<Match> matches = season == null || date == null
                ? List.of()
                : season.getMatchesByDateAndStadium(date, stadium);
        matches = new ArrayList<>(matches);
        matches.sort(Comparator.comparing(this::matchSummary, String.CASE_INSENSITIVE_ORDER));

        StringBuilder report = new StringBuilder();
        report.append("📅 PARTIDOS POR FECHA\n")
                .append("━━━━━━━━━━━━━━━━━━━━━\n")
                .append("📆 ").append(date).append('\n')
                .append("🏟️ ").append(stadium == null ? "Todos los estadios" : stadiumName(stadium))
                .append("\n━━━━━━━━━━━━━━━━━━━━━\n");
        if (matches.isEmpty()) {
            report.append("No hay partidos con esos criterios.");
        } else {
            for (Match match : matches) {
                report.append("⚽ ").append(matchSummary(match))
                        .append("\n   👥 Audiencia: ").append(match.getNumber_of_audience())
                        .append("\n\n");
            }
        }
        sendReport(user, report.toString());
    }

    private void showBestTrainers(UserBot user) {
        League league = user.getLeagueSelected();
        List<Trainer> trainers = league == null ? List.of() : league.BestTrainers();
        StringBuilder report = new StringBuilder();
        report.append("🏆 ENTRENADORES DESTACADOS\n")
              .append("━━━━━━━━━━━━━━━━━━━━━\n");
        if (trainers.isEmpty()) {
            report.append("No hay entrenadores registrados.");
        } else {
            String[] medals = {"🥇", "🥈", "🥉"};
            for (int i = 0; i < trainers.size(); i++) {
                Trainer trainer = trainers.get(i);
                String pos = i < medals.length ? medals[i] : (i + 1) + ".";
                report.append(pos).append(" ").append(memberName(trainer.getName())).append('\n')
                        .append("   🔢 Número: ").append(trainer.getNumber()).append('\n')
                        .append("   📅 Experiencia: ").append(trainer.getYearsOfExperience()).append(" años\n")
                        .append("   ⚽ Equipo: ").append(teamName(trainer.getTeam())).append('\n')
                        .append("   🏆 Campeonatos: ").append(trainer.getLeagues_Won()).append('\n')
                        .append('\n');
            }
        }
        sendReport(user, report.toString());
    }

    private void showStadiumsByAudience(UserBot user) {
        Season season = user.getSeasonSelected();
        List<Map.Entry<Stadium, Double>> stadiums = season == null
                ? List.of()
                : season.getStadiumsByAudience();
        StringBuilder report = new StringBuilder();
        report.append("🏟️ ESTADIOS POR AUDIENCIA\n")
              .append("━━━━━━━━━━━━━━━━━━━━━\n");
        if (stadiums.isEmpty()) {
            report.append("No hay información de audiencia.");
        } else {
            String[] medals = {"🥇", "🥈", "🥉"};
            for (int i = 0; i < stadiums.size(); i++) {
                Map.Entry<Stadium, Double> entry = stadiums.get(i);
                double pct = entry.getValue();
                String bar = audienceBar(pct);
                String pos = i < medals.length ? medals[i] : (i + 1) + ".";
                report.append(pos).append(" ").append(stadiumName(entry.getKey())).append('\n')
                        .append("   ").append(bar)
                        .append(String.format(Locale.ROOT, " %.1f%%", pct)).append('\n')
                        .append("   🪑 Capacidad: ").append(entry.getKey().getCapacity())
                        .append('\n').append('\n');
            }
        }
        sendReport(user, report.toString());
    }

    /** Genera una barra de progreso ASCII para el porcentaje de ocupación. */
    private static String audienceBar(double pct) {
        int filled = (int) Math.round(pct / 10.0);
        filled = Math.max(0, Math.min(10, filled));
        return "▓".repeat(filled) + "░".repeat(10 - filled);
    }

    private void showTeamStatus(UserBot user, Team team) {
        Season season = user.getSeasonSelected();
        if (season == null) {
            showReportMenu(user);
        } else {
            int wins   = season.getWins(team);
            int draws  = season.getDraws(team);
            int losses = season.getLosses(team);
            int total  = wins + draws + losses;
            String report = "📈 ESTADO DEL EQUIPO\n"
                    + "━━━━━━━━━━━━━━━━━━━━━\n"
                    + "⚽ " + teamName(team) + "\n"
                    + "📋 Partidos jugados: " + total + "\n"
                    + "━━━━━━━━━━━━━━━━━━━━━\n"
                    + "✅ GANADOS\n"
                    + "   Total: " + wins + "  |  Local: " + season.getWinsAsLocal(team)
                    + "  |  Visitante: " + season.getWinsAsVisitor(team) + "\n\n"
                    + "➖ EMPATADOS\n"
                    + "   Total: " + draws + "  |  Local: " + season.getDrawsAsLocal(team)
                    + "  |  Visitante: " + season.getDrawsAsVisitor(team) + "\n\n"
                    + "❌ PERDIDOS\n"
                    + "   Total: " + losses + "  |  Local: " + season.getLossesAsLocal(team)
                    + "  |  Visitante: " + season.getLossesAsVisitor(team);
            sendReport(user, report);
        }
    }

    private void showDreamTeam(UserBot user) {
        League league = user.getLeagueSelected();
        refreshPlayerPoints(league);
        List<SoccerPlayer> players = league == null ? List.of() : league.DreamTeamLeague();
        StringBuilder report = new StringBuilder();
        report.append("⭐ EQUIPO TODO ESTRELLAS\n")
              .append("━━━━━━━━━━━━━━━━━━━━━\n")
              .append("🏆 ").append(leagueName(league)).append('\n')
              .append("━━━━━━━━━━━━━━━━━━━━━\n");
        if (players.isEmpty()) {
            report.append("No hay suficientes jugadores o estadísticas.");
        } else {
            for (SoccerPlayer player : players) {
                report.append('\n')
                        .append(positionIcon(player.getPosition()))
                        .append(" ").append(player.getPosition().toUpperCase(Locale.ROOT)).append('\n')
                        .append("   👤 ").append(memberName(player.getName())).append('\n')
                        .append("   ⚽ ").append(teamName(player.getTeam())).append('\n')
                        .append("   📊 ").append(player.getStats()).append('\n')
                        .append("   ⭐ Puntuación: ").append(player.getPoints()).append('\n');
            }
        }
        sendReport(user, report.toString());
    }

    /** Icono por posición para el Dream Team. */
    private static String positionIcon(String position) {
        if (position == null) return "🏅";
        return switch (position) {
            case "Delantero"     -> "⚡";
            case "Mediocampista" -> "🔄";
            case "Defensa"       -> "🛡️";
            case "Portero"       -> "🥅";
            default              -> "🏅";
        };
    }

    private void appendGoalsForTeam(StringBuilder report, Match match, Team team) {
        if (team != null) {
            List<Gol> goals = match.getGoalListByTeam(team);
            report.append("   ").append(teamName(team)).append(":\n");
            if (goals.isEmpty()) {
                report.append("   • Sin goles\n");
            } else {
                for (Gol goal : goals) {
                    report.append("   • ");
                    if (goal.getKind() == Kind_of_Goal.Own_Goal) {
                        report.append("Autogol de ")
                                .append(goal.getPlayer() == null
                                        ? "jugador desconocido"
                                        : memberName(goal.getPlayer().getName()));
                    } else {
                        report.append(goal.getPlayer() == null
                                        ? "Jugador desconocido"
                                        : memberName(goal.getPlayer().getName()))
                                .append(" (").append(goalType(goal.getKind())).append(')');
                        if (goal.getAssistPlayer() == null) {
                            report.append(" — Sin asistencia");
                        } else {
                            report.append(" — Asistencia: ")
                                    .append(memberName(goal.getAssistPlayer().getName()));
                        }
                    }
                    report.append('\n');
                }
            }
        }
    }

    // ───────────────────────────── Datos y formato ────────────────────────────

    private List<League> sortedLeagues() {
        List<League> leagues = new ArrayList<>();
        for (Object value : dataService.findAll(ManagedEntity.LEAGUE)) {
            if (value instanceof League league) {
                leagues.add(league);
            }
        }
        leagues.sort(Comparator.comparing(this::leagueName, String.CASE_INSENSITIVE_ORDER));
        return leagues;
    }

    private List<Season> sortedSeasons(League league) {
        List<Season> seasons = new ArrayList<>();
        if (league != null && league.getSeason() != null) {
            seasons.addAll(league.getSeason().values());
        }
        seasons.removeIf(Objects::isNull);
        seasons.sort(Comparator
                .comparing(Season::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(this::seasonName, String.CASE_INSENSITIVE_ORDER));
        return seasons;
    }

    private List<Team> sortedTeams(UserBot user) {
        Set<Team> unique = new LinkedHashSet<>();
        League league = user.getLeagueSelected();
        Season season = user.getSeasonSelected();
        if (league != null && league.getTeams() != null) {
            unique.addAll(league.getTeams().values());
        }
        if (season != null && season.getMatch() != null) {
            for (Match match : season.getMatch().values()) {
                if (match != null) {
                    if (match.getLocalTeam() != null) {
                        unique.add(match.getLocalTeam());
                    }
                    if (match.getVisitor_Team() != null) {
                        unique.add(match.getVisitor_Team());
                    }
                }
            }
        }
        List<Team> teams = new ArrayList<>(unique);
        teams.removeIf(Objects::isNull);
        teams.sort(Comparator.comparing(this::teamName, String.CASE_INSENSITIVE_ORDER));
        return teams;
    }

    private List<Stadium> sortedStadiums(Season season) {
        Set<Stadium> unique = new HashSet<>();
        if (season != null && season.getMatch() != null) {
            for (Match match : season.getMatch().values()) {
                if (match != null && match.getStadium() != null) {
                    unique.add(match.getStadium());
                }
            }
        }
        List<Stadium> stadiums = new ArrayList<>(unique);
        stadiums.sort(Comparator.comparing(this::stadiumName, String.CASE_INSENSITIVE_ORDER));
        return stadiums;
    }

    private void sanitizeReportContext(UserBot user) {
        League league = user.getLeagueSelected();
        if (league != null && !dataService.findAll(ManagedEntity.LEAGUE).contains(league)) {
            user.resetReportNavigation();
        } else if (league != null && user.getSeasonSelected() != null
                && (league.getSeason() == null
                || !league.getSeason().containsValue(user.getSeasonSelected()))) {
            user.clearSeasonContext();
        }
    }

    private void refreshPlayerPoints(League league) {
        if (league != null && league.getTeams() != null) {
            for (Team team : league.getTeams().values()) {
                if (team != null) {
                    for (SoccerPlayer player : team.getAllPlayers()) {
                        if (player != null) {
                            player.setPoints();
                        }
                    }
                }
            }
        }
    }

    private String goalType(Kind_of_Goal kind) {
        String result = "Gol";
        if (kind == Kind_of_Goal.Penalty) {
            result = "Penal";
        } else if (kind == Kind_of_Goal.Own_Goal) {
            result = "Autogol";
        }
        return result;
    }

    private String matchSummary(Match match) {
        return match == null ? "Partido sin información" : match.getSummary();
    }

    private String leagueName(League league) {
        return league == null || league.getName() == null || league.getName().isBlank()
                ? "Liga sin nombre"
                : league.getName();
    }

    private String seasonName(Season season) {
        String result = "Temporada no seleccionada";
        if (season != null) {
            String id = season.getId_Season() == null || season.getId_Season().isBlank()
                    ? "Temporada"
                    : season.getId_Season();
            result = id + " (" + formatSeasonRange(season) + ")";
        }
        return result;
    }

    private String formatSeasonRange(Season season) {
        String result = "sin rango";
        if (season != null) {
            String start = season.getStartDate() == null ? "?" : season.getStartDate().toString();
            String end = season.getEndDate() == null ? "?" : season.getEndDate().toString();
            result = start + " a " + end;
        }
        return result;
    }

    private String teamName(Team team) {
        return team == null || team.getMascot() == null || team.getMascot().isBlank()
                ? "Equipo sin nombre"
                : team.getMascot();
    }

    private String stadiumName(Stadium stadium) {
        return stadium == null || stadium.getName() == null || stadium.getName().isBlank()
                ? "Estadio desconocido"
                : stadium.getName();
    }

    private String memberName(String name) {
        return name == null || name.isBlank() ? "Sin nombre" : name;
    }

    // ───────────────────────────── Utilidades ─────────────────────────────────

    private UserBot getOrCreateUser(long chatId, String username) {
        UserBot user = users.computeIfAbsent(chatId, id -> new UserBot(id, username));
        if (username != null && !username.equals(user.getUserName())) {
            user.setUserName(username);
        }
        return user;
    }

    private ParsedInput parseInput(FormField field, String text) {
        ParsedInput result;
        String value = text == null ? "" : text.trim();
        if (value.isBlank()) {
            result = new ParsedInput(false, null, "El valor no puede estar vacío.");
        } else if (field.kind() == InputKind.INTEGER) {
            try {
                int number = Integer.parseInt(value);
                result = number < 0
                        ? new ParsedInput(false, null, "El número no puede ser negativo.")
                        : new ParsedInput(true, number, null);
            } catch (NumberFormatException exception) {
                result = new ParsedInput(false, null, "Debes escribir un número entero válido.");
            }
        } else if (field.kind() == InputKind.DATE) {
            LocalDate date = parseDate(value);
            result = date == null
                    ? new ParsedInput(false, null, "La fecha no tiene un formato válido.")
                    : new ParsedInput(true, date, null);
        } else {
            result = new ParsedInput(true, value, null);
        }
        return result;
    }

    private LocalDate parseDate(String text) {
        LocalDate result = null;
        for (DateTimeFormatter formatter : ACCEPTED_DATE_FORMATS) {
            if (result == null) {
                try {
                    result = LocalDate.parse(text, formatter);
                } catch (DateTimeParseException ignored) {
                    // Se prueba el siguiente formato.
                }
            }
        }
        return result;
    }

    private Integer parseIndex(String callback, String prefix) {
        Integer result = null;
        try {
            result = Integer.valueOf(callback.substring(prefix.length()));
        } catch (RuntimeException ignored) {
            // Un callback mal formado se trata como selección inválida.
        }
        return result;
    }

    private <T> T getByIndex(List<T> values, Integer index) {
        T result = null;
        if (index != null && index >= 0 && index < values.size()) {
            result = values.get(index);
        }
        return result;
    }

    private <E extends Enum<E>> E parseEnum(String value, Class<E> type) {
        E result = null;
        try {
            result = Enum.valueOf(type, value);
        } catch (RuntimeException ignored) {
            // Se conserva null para indicar un callback inválido.
        }
        return result;
    }

    private void acknowledgeCallback(Update update) {
        if (update.getCallbackQuery() != null) {
            AnswerCallbackQuery answer = new AnswerCallbackQuery();
            answer.setCallbackQueryId(update.getCallbackQuery().getId());
            try {
                execute(answer);
            } catch (TelegramApiException exception) {
                exception.printStackTrace();
            }
        }
    }

    private void sendReport(UserBot user, String report) {
        user.clearReportContext();
        user.setState(UserState.SELECTING_REPORT);
        sendLongMessage(user.getUserId(), report, MenuKeyboard.buildBackToReportsMenu());
    }

    public void sendMessage(long chatId, String text) {
        sendMessageWithKeyboard(chatId, text, null);
    }

    public void sendMessageWithKeyboard(long chatId, String text, InlineKeyboardMarkup keyboard) {
        SendMessage message = new SendMessage();
        message.setChatId(Long.toString(chatId));
        message.setText(text);
        if (keyboard != null) {
            message.setReplyMarkup(keyboard);
        }
        try {
            execute(message);
        } catch (TelegramApiException exception) {
            exception.printStackTrace();
        }
    }

    private void sendLongMessage(long chatId, String text, InlineKeyboardMarkup finalKeyboard) {
        List<String> chunks = splitMessage(text, TELEGRAM_MESSAGE_LIMIT);
        for (int i = 0; i < chunks.size(); i++) {
            InlineKeyboardMarkup keyboard = i == chunks.size() - 1 ? finalKeyboard : null;
            sendMessageWithKeyboard(chatId, chunks.get(i), keyboard);
        }
    }

    private List<String> splitMessage(String text, int maxLength) {
        List<String> chunks = new ArrayList<>();
        String safeText = text == null || text.isEmpty() ? "Sin información." : text;
        StringBuilder current = new StringBuilder();
        String[] lines = safeText.split("\\n", -1);

        for (String line : lines) {
            String remaining = line;
            while (remaining.length() > maxLength) {
                if (current.length() > 0) {
                    chunks.add(current.toString());
                    current.setLength(0);
                }
                chunks.add(remaining.substring(0, maxLength));
                remaining = remaining.substring(maxLength);
            }
            int extraLength = remaining.length() + (current.length() == 0 ? 0 : 1);
            if (current.length() + extraLength > maxLength) {
                chunks.add(current.toString());
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append('\n');
            }
            current.append(remaining);
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    private Long extractChatId(Update update) {
        Long result = null;
        if (update.hasMessage() && update.getMessage() != null) {
            result = update.getMessage().getChatId();
        } else if (update.hasCallbackQuery()
                && update.getCallbackQuery() != null
                && update.getCallbackQuery().getMessage() != null) {
            result = update.getCallbackQuery().getMessage().getChatId();
        }
        return result;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private record ParsedInput(boolean valid, Object value, String error) {
    }
}
