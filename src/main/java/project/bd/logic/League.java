package project.bd.logic;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Representa una liga de fútbol.
 *
 * Una liga contiene:
 * - Un conjunto de equipos participantes.
 * - Un conjunto de temporadas (cada temporada es un ciclo de partidos).
 *
 * REPORTES que genera League:
 *   - BestTrainers()    → Entrenadores con más campeonatos ganados (desc).
 *   - DreamTeamLeague() → Equipo todo estrellas (mejor jugador por posición).
 *   - SearchBestX()     → Métodos auxiliares para DreamTeam.
 *
 * REPORTES que genera Season (accedidos a través de League):
 *   - Tabla de posiciones    → season.getPositionTable()
 *   - Partidos por equipos   → season.getMatchesByTeam()
 *   - Partidos por fecha     → season.getMatchesByDateAndStadium()
 *   - Estadios por audiencia → season.getStadiumsByAudience()
 *   - Estado de un equipo    → season.getWins/Losses/Draws()
 */
public class League {

    private String name;
    private int year;
    private HashMap<String, Season> season;  // Temporadas de esta liga
    private String ID_league;
    private HashMap<String, Team> teams;     // Equipos participantes

    // ─── Getters y Setters ─────────────────────────────────────────────────────

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public String getID_league() {
        return ID_league;
    }

    public void setID_league(String ID_league) {
        this.ID_league = ID_league;
    }

    public HashMap<String, Team> getTeams() {
        return teams;
    }

    public void setTeams(HashMap<String, Team> teams) {
        this.teams = teams;
    }

    public HashMap<String, Season> getSeason() {
        return season;
    }

    public void setSeason(HashMap<String, Season> season) {
        this.season = season;
    }

    // ─── Reporte: Entrenadores con más experiencia ─────────────────────────────

    /**
     * REPORTE: Entrenadores ordenados descendentemente por campeonatos ganados.
     *
     * El reporte incluye (accesible desde cada Trainer):
     *   - trainer.getName()              → nombre
     *   - trainer.getNumber()            → número del entrenador
     *   - trainer.getYearsOfExperience() → años de experiencia
     *   - trainer.getLeagues_Won()       → campeonatos ganados
     *   - trainer.getTeam().getMascot()  → equipo al que pertenece
     *
     * El bot de Telegram formatea esta lista para mostrársela al usuario.
     *
     * NOTA: setLeagues_Won() en Trainer usa team.Leagues_won.size().
     * Asegúrate de llamar trainer.setLeagues_Won() después de actualizar
     * las ligas ganadas del equipo.
     */
    public ArrayList<Trainer> BestTrainers() {
        ArrayList<Trainer> trainers = new ArrayList<>();
        if (teams == null) return trainers;

        for (Team team : teams.values()) {
            Trainer t = team.getTrainer();
            if (t != null) {
                t.setLeagues_Won(); // Actualizar antes de ordenar
                trainers.add(t);
            }
        }

        // Ordenar descendentemente por campeonatos ganados
        trainers.sort((a, b) -> b.getLeagues_Won() - a.getLeagues_Won());
        return trainers;
    }

    // ─── Reporte: Equipo Todo Estrellas ────────────────────────────────────────

    /**
     * Busca el mejor delantero en todos los equipos de la liga.
     * Itera todos los equipos y compara por puntos.
     */
    public Striker SearchBestStriker() {
        Striker best = null;
        if (teams == null) return null;

        for (Team t : teams.values()) {
            Striker s = t.getBestStriker();
            if (s != null) {
                if (best == null || s.getPoints() > best.getPoints()) {
                    best = s;
                }
            }
        }
        return best;
    }

    /**
     * Busca el mejor mediocampista en todos los equipos de la liga.
     */
    public Midfielder SearchBestMidfielder() {
        Midfielder best = null;
        if (teams == null) return null;

        for (Team t : teams.values()) {
            Midfielder m = t.getBestMidfielder();
            if (m != null) {
                if (best == null || m.getPoints() > best.getPoints()) {
                    best = m;
                }
            }
        }
        return best;
    }

    /**
     * Busca el mejor portero en todos los equipos de la liga.
     */
    public GoalKeeper SearchBestGoalKeeper() {
        GoalKeeper best = null;
        if (teams == null) return null;

        for (Team t : teams.values()) {
            GoalKeeper g = t.getBestGoalKeeper();
            if (g != null) {
                if (best == null || g.getPoints() > best.getPoints()) {
                    best = g;
                }
            }
        }
        return best;
    }

    /**
     * Busca el mejor defensa en todos los equipos de la liga.
     */
    public Defense SearchBestDefense() {
        Defense best = null;
        if (teams == null) return null;

        for (Team t : teams.values()) {
            Defense d = t.getBestDefense();
            if (d != null) {
                if (best == null || d.getPoints() > best.getPoints()) {
                    best = d;
                }
            }
        }
        return best;
    }

    /**
     * REPORTE: Equipo Todo Estrellas.
     *
     * Retorna el mejor jugador de cada posición (4 jugadores en total).
     * Si una posición no tiene candidatos, no se agrega al Dream Team.
     *
     * Para el bot de Telegram, cada jugador en la lista expone:
     *   - player.getPosition()           → "Delantero", "Mediocampista", etc.
     *   - player.getName()               → nombre del jugador
     *   - player.getTeam().getMascot()   → equipo al que pertenece
     *   - player.getStats()              → estadísticas que justifican la selección
     *   - player.getPoints()             → puntuación total
     *
     * El bot formatea esta información en el mensaje de Telegram.
     */
    public ArrayList<SoccerPlayer> DreamTeamLeague() {
        ArrayList<SoccerPlayer> dreamTeam = new ArrayList<>();

        GoalKeeper gk = SearchBestGoalKeeper();
        Defense def   = SearchBestDefense();
        Midfielder mid = SearchBestMidfielder();
        Striker str   = SearchBestStriker();

        if (gk  != null) dreamTeam.add(gk);
        if (def != null) dreamTeam.add(def);
        if (mid != null) dreamTeam.add(mid);
        if (str != null) dreamTeam.add(str);

        return dreamTeam;
    }
}
