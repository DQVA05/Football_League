package project.bd.bot;

/** Tipos de datos que el usuario puede administrar desde Telegram. */
public enum ManagedEntity {
    FEDERATION("Federación", "federaciones"),
    PROVINCE("Provincia", "provincias"),
    STADIUM("Estadio", "estadios"),
    LEAGUE("Liga", "ligas"),
    SEASON("Temporada", "temporadas"),
    TEAM("Equipo", "equipos"),
    TRAINER("Entrenador", "entrenadores"),
    PLAYER("Jugador", "jugadores"),
    MATCH("Partido", "partidos"),
    GOAL("Gol", "goles");

    private final String singular;
    private final String plural;

    ManagedEntity(String singular, String plural) {
        this.singular = singular;
        this.plural = plural;
    }

    public String singular() {
        return singular;
    }

    public String plural() {
        return plural;
    }
}
