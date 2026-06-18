package project.bd.bot;

import java.util.ArrayList;
import java.util.List;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import project.bd.logic.League;
import project.bd.logic.Season;
import project.bd.logic.Stadium;
import project.bd.logic.Team;

/** Construcción centralizada de todos los teclados inline del bot. */
public final class MenuKeyboard {

    private static final int PAGE_SIZE = 8;

    private MenuKeyboard() {
    }

    public static InlineKeyboardMarkup buildMainMenu() {
        return markup(List.of(
                List.of(button("📊 Ver reportes de la liga", Callbacks.MAIN_REPORTS)),
                List.of(button("🛠️ Administrar datos",       Callbacks.MAIN_MANAGEMENT))
        ));
    }

    public static InlineKeyboardMarkup buildManagementEntityMenu() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        ManagedEntity[] values = ManagedEntity.values();
        for (int i = 0; i < values.length; i += 2) {
            List<InlineKeyboardButton> row = new ArrayList<>();
            row.add(button(entityIcon(values[i]) + " " + values[i].plural(),
                    Callbacks.MANAGED_ENTITY_PREFIX + values[i].name()));
            if (i + 1 < values.length) {
                row.add(button(entityIcon(values[i + 1]) + " " + values[i + 1].plural(),
                        Callbacks.MANAGED_ENTITY_PREFIX + values[i + 1].name()));
            }
            rows.add(row);
        }
        rows.add(List.of(button("⬅️ Menú principal", Callbacks.BACK_MAIN)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildCrudMenu(ManagedEntity entity) {
        return markup(List.of(
                List.of(
                        button("➕ Agregar",  Callbacks.CRUD_ACTION_PREFIX + CrudAction.CREATE.name()),
                        button("🔎 Buscar",   Callbacks.CRUD_ACTION_PREFIX + CrudAction.SEARCH.name())),
                List.of(
                        button("✏️ Modificar", Callbacks.CRUD_ACTION_PREFIX + CrudAction.UPDATE.name()),
                        button("🗑️ Eliminar", Callbacks.CRUD_ACTION_PREFIX + CrudAction.DELETE.name())),
                List.of(
                        button("⬅️ Categorías", Callbacks.BACK_MANAGEMENT),
                        button("🏠 Inicio",      Callbacks.BACK_MAIN))
        ));
    }

    public static InlineKeyboardMarkup buildSelectionMenu(
            List<String> labels,
            String callbackPrefix,
            int page,
            String backCallback,
            boolean includeNone) {

        int totalPages = Math.max(1, (labels.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, labels.size());
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        if (includeNone) {
            rows.add(List.of(button("➖ Sin valor", Callbacks.OPTIONAL_NONE)));
        }
        for (int i = start; i < end; i++) {
            rows.add(List.of(button(shorten(labels.get(i), 56), callbackPrefix + i)));
        }

        if (totalPages > 1) {
            List<InlineKeyboardButton> navigation = new ArrayList<>();
            if (safePage > 0) {
                navigation.add(button("◀️", Callbacks.PAGE_PREFIX + (safePage - 1)));
            }
            navigation.add(button((safePage + 1) + "/" + totalPages, Callbacks.PAGE_PREFIX + safePage));
            if (safePage + 1 < totalPages) {
                navigation.add(button("▶️", Callbacks.PAGE_PREFIX + (safePage + 1)));
            }
            rows.add(navigation);
        }

        rows.add(List.of(button("⬅️ Volver", backCallback)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildFieldMenu(List<FormField> fields) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) {
            rows.add(List.of(button("✏️ " + fields.get(i).label(), Callbacks.FIELD_PREFIX + i)));
        }
        rows.add(List.of(button("⬅️ Operaciones", Callbacks.BACK_ENTITY_ACTIONS)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildOptionMenu(FormField field) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        for (int i = 0; i < field.options().size(); i++) {
            rows.add(List.of(button(field.options().get(i), Callbacks.OPTION_PREFIX + i)));
        }
        rows.add(List.of(button("❌ Cancelar", Callbacks.CANCEL_FORM)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildDeleteConfirmationMenu() {
        return markup(List.of(
                List.of(
                        button("✅ Sí, eliminar", Callbacks.CONFIRM_DELETE),
                        button("❌ No", Callbacks.CANCEL_DELETE)),
                List.of(button("⬅️ Operaciones", Callbacks.BACK_ENTITY_ACTIONS))
        ));
    }

    public static InlineKeyboardMarkup buildOperationResultMenu() {
        return markup(List.of(
                List.of(button("↩️ Seguir operando", Callbacks.BACK_ENTITY_ACTIONS),
                        button("📋 Otras categorías", Callbacks.BACK_MANAGEMENT)),
                List.of(button("🏠 Menú principal",   Callbacks.BACK_MAIN))
        ));
    }

    public static InlineKeyboardMarkup buildCancelFormMenu() {
        return markup(List.of(
                List.of(button("❌ Cancelar operación", Callbacks.CANCEL_FORM))
        ));
    }

    public static InlineKeyboardMarkup buildLeagueMenu(List<League> leagues) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        for (int i = 0; i < leagues.size(); i++) {
            League league = leagues.get(i);
            String label = valueOrDefault(league.getName(), "Liga " + (i + 1));
            String year = league.getYear() > 0 ? "  " + league.getYear() : "";
            rows.add(List.of(button("🏆 " + label + year, Callbacks.SELECT_LEAGUE_PREFIX + i)));
        }
        rows.add(List.of(button("🏠 Menú principal", Callbacks.BACK_MAIN)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildSeasonMenu(List<Season> seasons) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        for (int i = 0; i < seasons.size(); i++) {
            Season season = seasons.get(i);
            String id = valueOrDefault(season.getId_Season(), "Temporada " + (i + 1));
            String dates = season.getStartDate() != null && season.getEndDate() != null
                    ? "  " + season.getStartDate() + " → " + season.getEndDate()
                    : "";
            String finished = season.isFinished() ? " ✔" : "";
            rows.add(List.of(button("📅 " + id + dates + finished, Callbacks.SELECT_SEASON_PREFIX + i)));
        }
        rows.add(List.of(button("⬅️ Cambiar liga", Callbacks.BACK_LEAGUES),
                         button("🏠 Inicio",        Callbacks.BACK_MAIN)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildReportMenu() {
        return markup(List.of(
                List.of(button("📊 Tabla de posiciones",   Callbacks.SHOW_POSITION_TABLE),
                        button("📈 Estado de un equipo",   Callbacks.SHOW_TEAM_STATUS)),
                List.of(button("⚽ Partidos por equipos",  Callbacks.SHOW_MATCHES_BY_TEAM),
                        button("📅 Partidos por fecha",    Callbacks.SHOW_MATCHES_BY_DATE)),
                List.of(button("🏆 Entrenadores dest.",    Callbacks.SHOW_BEST_TRAINERS),
                        button("🏟️ Estadios audiencia",   Callbacks.SHOW_STADIUMS_AUDIENCE)),
                List.of(button("⭐ Equipo Todo Estrellas", Callbacks.SHOW_DREAM_TEAM)),
                List.of(button("⬅️ Cambiar temporada",    Callbacks.BACK_SEASONS),
                        button("🏠 Inicio",               Callbacks.BACK_MAIN))
        ));
    }

    public static InlineKeyboardMarkup buildTeamMenu(
            List<Team> teams,
            String callbackPrefix,
            Team excludedTeam) {

        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            if (team != excludedTeam) {
                String label = valueOrDefault(team.getMascot(), "Equipo " + (i + 1));
                rows.add(List.of(button("⚽ " + label, callbackPrefix + i)));
            }
        }
        rows.add(List.of(button("⬅️ Volver a reportes", Callbacks.BACK_REPORTS)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildStadiumMenu(List<Stadium> stadiums) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        rows.add(List.of(button("🌐 Todos los estadios", Callbacks.ALL_STADIUMS)));
        for (int i = 0; i < stadiums.size(); i++) {
            Stadium stadium = stadiums.get(i);
            String label = valueOrDefault(stadium.getName(), "Estadio " + (i + 1));
            rows.add(List.of(button("🏟️ " + label, Callbacks.SELECT_STADIUM_PREFIX + i)));
        }
        rows.add(List.of(button("⬅️ Volver a reportes", Callbacks.BACK_REPORTS)));
        return markup(rows);
    }

    public static InlineKeyboardMarkup buildBackToReportsMenu() {
        return markup(List.of(
                List.of(button("⬅️ Volver al menú de reportes", Callbacks.BACK_REPORTS)),
                List.of(button("🏠 Menú principal", Callbacks.BACK_MAIN))
        ));
    }

    private static InlineKeyboardButton button(String text, String callbackData) {
        return InlineKeyboardButton.builder()
                .text(text)
                .callbackData(callbackData)
                .build();
    }

    private static InlineKeyboardMarkup markup(List<List<InlineKeyboardButton>> rows) {
        return InlineKeyboardMarkup.builder()
                .keyboard(rows)
                .build();
    }

    private static String valueOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static String shorten(String value, int max) {
        String result = value == null ? "Sin nombre" : value;
        if (result.length() > max) {
            result = result.substring(0, max - 1) + "…";
        }
        return result;
    }

    public static String entityIcon(ManagedEntity entity) {
        return switch (entity) {
            case FEDERATION -> "🏛️";
            case PROVINCE -> "🗺️";
            case STADIUM -> "🏟️";
            case LEAGUE -> "🏆";
            case SEASON -> "📅";
            case TEAM -> "⚽";
            case TRAINER -> "🧑‍🏫";
            case PLAYER -> "👤";
            case MATCH -> "🥅";
            case GOAL -> "⚽";
        };
    }
}
