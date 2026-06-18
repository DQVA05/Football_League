package project.bd.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import project.bd.logic.Defense;
import project.bd.logic.GoalKeeper;
import project.bd.logic.Midfielder;
import project.bd.logic.SoccerPlayer;
import project.bd.logic.Striker;

/** Define los campos que se solicitan para crear o modificar cada entidad. */
public final class DataFormFactory {

    private DataFormFactory() {
    }

    public static List<FormField> createFields(ManagedEntity entity, Map<String, Object> values) {
        List<FormField> fields = new ArrayList<>();
        switch (entity) {
            case FEDERATION -> addFederationFields(fields);
            case PROVINCE -> addProvinceFields(fields);
            case STADIUM -> addStadiumFields(fields);
            case LEAGUE -> addLeagueFields(fields);
            case SEASON -> addSeasonFields(fields);
            case TEAM -> addTeamFields(fields);
            case TRAINER -> addTrainerFields(fields);
            case PLAYER -> addPlayerFields(fields, values);
            case MATCH -> addMatchFields(fields);
            case GOAL -> addGoalFields(fields);
        }
        return fields;
    }

    public static List<FormField> updateFields(ManagedEntity entity, Object record) {
        List<FormField> fields = createFields(entity, Map.of());
        if (entity == ManagedEntity.PLAYER && record instanceof SoccerPlayer player) {
            fields = playerFieldsForPosition(player);
        }
        return fields;
    }

    public static FormField findField(ManagedEntity entity, Object record, String key) {
        FormField result = null;
        for (FormField field : updateFields(entity, record)) {
            if (field.key().equals(key)) {
                result = field;
            }
        }
        return result;
    }

    private static void addFederationFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador de la federación:"));
        fields.add(FormField.text("name", "Nombre", "Escribe el nombre de la federación:"));
    }

    private static void addProvinceFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador de la provincia:"));
        fields.add(FormField.text("name", "Nombre", "Escribe el nombre de la provincia:"));
    }

    private static void addStadiumFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador del estadio:"));
        fields.add(FormField.text("name", "Nombre", "Escribe el nombre del estadio:"));
        fields.add(FormField.integer("capacity", "Capacidad", "Escribe la capacidad máxima del estadio:"));
        fields.add(FormField.relation("province", "Provincia", "Selecciona la provincia del estadio:", ManagedEntity.PROVINCE, true));
        fields.add(FormField.relation("localTeam", "Equipo local", "Selecciona el equipo dueño del estadio:", ManagedEntity.TEAM, true));
    }

    private static void addLeagueFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador de la liga:"));
        fields.add(FormField.text("name", "Nombre", "Escribe el nombre de la liga:"));
        fields.add(FormField.integer("year", "Año", "Escribe el año de la liga:"));
    }

    private static void addSeasonFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador de la temporada:"));
        fields.add(FormField.date("startDate", "Fecha inicial", "Escribe la fecha inicial (AAAA-MM-DD o DD/MM/AAAA):"));
        fields.add(FormField.date("endDate", "Fecha final", "Escribe la fecha final (AAAA-MM-DD o DD/MM/AAAA):"));
        fields.add(FormField.relation("league", "Liga", "Selecciona la liga de la temporada:", ManagedEntity.LEAGUE, true));
    }

    private static void addTeamFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador del equipo:"));
        fields.add(FormField.text("mascot", "Nombre o mascota", "Escribe el nombre o mascota del equipo:"));
        fields.add(FormField.text("color", "Color", "Escribe el color representativo del equipo:"));
        fields.add(FormField.relation("province", "Provincia", "Selecciona la provincia representada:", ManagedEntity.PROVINCE, true));
        fields.add(FormField.relation("league", "Liga", "Selecciona la liga en la que participa:", ManagedEntity.LEAGUE, true));
    }

    private static void addTrainerFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador del entrenador:"));
        fields.add(FormField.text("name", "Nombre", "Escribe el nombre del entrenador:"));
        fields.add(FormField.relation("team", "Equipo", "Selecciona el equipo del entrenador:", ManagedEntity.TEAM, true));
        fields.add(FormField.integer("number", "Número", "Escribe el número del entrenador:"));
        fields.add(FormField.integer("experience", "Años de experiencia", "Escribe sus años de experiencia:"));
    }

    private static void addPlayerFields(List<FormField> fields, Map<String, Object> values) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador del jugador:"));
        fields.add(FormField.text("name", "Nombre", "Escribe el nombre del jugador:"));
        fields.add(FormField.relation("team", "Equipo", "Selecciona el equipo del jugador:", ManagedEntity.TEAM, true));
        fields.add(FormField.integer("number", "Número", "Escribe el número de camiseta:"));
        fields.add(FormField.integer("age", "Edad", "Escribe la edad del jugador:"));
        fields.add(FormField.integer("assists", "Asistencias", "Escribe la cantidad de asistencias:"));
        fields.add(FormField.option(
                "position",
                "Posición",
                "Selecciona la posición principal:",
                List.of("Delantero", "Mediocampista", "Defensa", "Portero")));

        Object position = values.get("position");
        if (position != null) {
            addPositionFields(fields, position.toString());
        }
    }

    private static List<FormField> playerFieldsForPosition(SoccerPlayer player) {
        List<FormField> fields = new ArrayList<>();
        addPlayerFields(fields, Map.of("position", player.getPosition()));
        return fields;
    }

    private static void addPositionFields(List<FormField> fields, String position) {
        switch (position) {
            case "Delantero" -> fields.add(FormField.integer("shotsOnGoal", "Tiros a puerta", "Escribe los tiros a puerta:"));
            case "Mediocampista" -> {
                fields.add(FormField.integer("passesCompleted", "Pases completados", "Escribe los pases completados:"));
                fields.add(FormField.integer("interceptions", "Intercepciones", "Escribe las intercepciones:"));
            }
            case "Defensa" -> {
                fields.add(FormField.integer("entries", "Entradas", "Escribe la cantidad de entradas:"));
                fields.add(FormField.integer("blocks", "Bloqueos", "Escribe la cantidad de bloqueos:"));
            }
            case "Portero" -> {
                fields.add(FormField.integer("saves", "Paradas", "Escribe la cantidad de paradas:"));
                fields.add(FormField.integer("goalsConceded", "Goles encajados", "Escribe los goles encajados:"));
            }
            default -> {
                // La posición será validada por el formulario antes de llegar aquí.
            }
        }
    }

    private static void addMatchFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador del partido:"));
        fields.add(FormField.relation("league", "Liga", "Selecciona la liga del partido:", ManagedEntity.LEAGUE, true));
        fields.add(FormField.relation("season", "Temporada", "Selecciona la temporada:", ManagedEntity.SEASON, true));
        fields.add(FormField.relation("stadium", "Estadio/local", "Selecciona el estadio; su dueño será el equipo local:", ManagedEntity.STADIUM, true));
        fields.add(FormField.relation("visitorTeam", "Equipo visitante", "Selecciona el equipo visitante:", ManagedEntity.TEAM, true));
        fields.add(FormField.date("date", "Fecha", "Escribe la fecha del partido:"));
        fields.add(FormField.integer("audience", "Audiencia", "Escribe la audiencia del partido:"));
    }

    private static void addGoalFields(List<FormField> fields) {
        fields.add(FormField.text("id", "ID", "Escribe el identificador del gol:"));
        fields.add(FormField.relation("match", "Partido", "Selecciona el partido:", ManagedEntity.MATCH, true));
        fields.add(FormField.relation("team", "Equipo del jugador", "Selecciona el equipo del jugador que marcó:", ManagedEntity.TEAM, true));
        fields.add(FormField.relation("player", "Goleador", "Selecciona el jugador que marcó:", ManagedEntity.PLAYER, true));
        fields.add(FormField.relation("assist", "Asistente", "Selecciona el asistente o usa «Sin valor»:", ManagedEntity.PLAYER, false));
        fields.add(FormField.option(
                "kind",
                "Tipo de gol",
                "Selecciona el tipo de gol:",
                List.of("Gol", "Penal", "Autogol")));
    }
}
