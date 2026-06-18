package project.bd.logic;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Representa un partido de fútbol dentro de una temporada.
 *
 * Atributos clave:
 * - stadium        → estadio donde se juega (define quién es local).
 * - localTeam      → equipo local (mismo que stadium.getLocal_Team()).
 * - visitorTeam    → equipo visitante (atributo directo, no deducido).
 * - winnerTeam     → null si hay empate.
 * - losserTeam     → null si hay empate.
 * - isDraw         → true si el partido terminó empatado.
 * - goals          → mapa de todos los goles del partido.
 * - number_of_audience → audiencia real del partido (varía por partido).
 *
 * FLUJO CORRECTO PARA REGISTRAR UN PARTIDO (usado por el bot de Telegram):
 *   1. Crear Match y asignar: season, league, stadium, localTeam, visitorTeam, date, audience.
 *   2. Agregar goles con addGol().
 *   3. Llamar calculateResult() → calcula ganador/perdedor/empate.
 *   4. Llamar season.registerMatch(match) → actualiza puntos en la tabla.
 */
public class Match {

    private Stadium stadium;
    private Team visitorTeam;          // AGREGADO como atributo directo (antes se deducía y fallaba en empates)
    private Team localTeam;            // Equipo local (redundante con stadium.getLocal_Team(), pero más claro)
    private Team winnerTeam;           // null si isDraw == true
    private Team losserTeam;           // null si isDraw == true
    private int score1;                // Goles del equipo local
    private int score2;                // Goles del equipo visitante
    private LocalDate date;
    private Season season;
    private League league;
    private String id_match;
    private HashMap<String, Gol> goals;
    private int number_of_audience;    // Audiencia real de este partido
    private boolean isDraw;

    // ─── Getters y Setters básicos ─────────────────────────────────────────────

    public Stadium getStadium() {
        return stadium;
    }

    public void setStadium(Stadium stadium) {
        this.stadium = stadium;
        // Al asignar el estadio, el equipo local se sincroniza automáticamente
        this.localTeam = stadium.getLocal_Team();
    }

    public Team getLocalTeam() {
        return localTeam;
    }

    /**
     * No exponer setter público: el local se determina por el estadio.
     * Si necesitas cambiarlo, usa setStadium().
     */
    public Team getVisitor_Team() {
        return visitorTeam;
    }

    public void setVisitor_Team(Team visitorTeam) {
        this.visitorTeam = visitorTeam;
    }

    public Team getWinnerTeam() {
        return winnerTeam;
    }

    public void setWinnerTeam(Team winnerTeam) {
        this.winnerTeam = winnerTeam;
    }

    public Team getLosserTeam() {
        return losserTeam;
    }

    public void setLosserTeam(Team losserTeam) {
        this.losserTeam = losserTeam;
    }

    public int getScore1() {
        return score1;
    }

    public void setScore1(int score1) {
        this.score1 = score1;
    }

    public int getScore2() {
        return score2;
    }

    public void setScore2(int score2) {
        this.score2 = score2;
    }

    public LocalDate getDate() {
        return date;
    }

    /**
     * TRIGGER DE NEGOCIO: la fecha del partido debe estar dentro del rango
     * de la temporada (startDate..endDate inclusive).
     *
     * BUG CORREGIDO: la condición original estaba INVERTIDA
     * (lanzaba excepción cuando la fecha SÍ era válida).
     *
     * IMPORTANTE: setSeason() debe llamarse ANTES que setDate().
     */
    public void setDate(LocalDate date) {
        if (season == null) {
            throw new IllegalStateException("Se debe asignar la temporada antes de establecer la fecha.");
        }
        if (date.isBefore(season.getStartDate()) || date.isAfter(season.getEndDate())) {
            throw new IllegalArgumentException(
                "La fecha " + date + " no está dentro del rango de la temporada ("
                + season.getStartDate() + " a " + season.getEndDate() + ")."
            );
        }
        this.date = date;
    }

    public Season getSeason() {
        return season;
    }

    public void setSeason(Season season) {
        this.season = season;
    }

    public League getLeague() {
        return league;
    }

    public void setLeague(League league) {
        this.league = league;
    }

    public String getId_match() {
        return id_match;
    }

    public void setId_match(String id_match) {
        this.id_match = id_match;
    }

    public HashMap<String, Gol> getGoals() {
        return goals;
    }

    public void setGoals(HashMap<String, Gol> goals) {
        this.goals = goals;
    }

    /**
     * Agrega un gol al partido. Inicializa el mapa si es necesario.
     * Usar este método en lugar de setGoals() para agregar goles uno a uno.
     */
    public void addGol(Gol gol) {
        if (goals == null) {
            goals = new HashMap<>();
        }
        goals.put(gol.getId_gol(), gol);
    }

    public int getNumber_of_audience() {
        return number_of_audience;
    }

    public void setNumber_of_audiene(int number_of_audience) {
        // Validar que no supere la capacidad del estadio
        if (stadium != null && number_of_audience > stadium.getCapacity()) {
            throw new IllegalArgumentException(
                "La audiencia no puede superar la capacidad del estadio (" + stadium.getCapacity() + ")."
            );
        }
        this.number_of_audience = number_of_audience;
    }

    public boolean isDraw() {
        return isDraw;
    }

    public void setDraw(boolean isDraw) {
        this.isDraw = isDraw;
    }

    // ─── Lógica de negocio ─────────────────────────────────────────────────────

    /**
     * Cuenta los goles anotados por un equipo en este partido.
     * Considera autogoles: un Own_Goal del equipo A cuenta como gol PARA el equipo B.
     *
     * Usado por calculateResult() y por el bot para mostrar "Partidos por equipos".
     */
    public int getGoalsByTeam(Team team) {
        if (goals == null) return 0;
        int count = 0;
        for (Gol gol : goals.values()) {
            if (gol.getKind() == Kind_of_Goal.Own_Goal) {
                // Autogol: cuenta para el equipo CONTRARIO al que lo anotó
                if (gol.getTeam() != team) {
                    count++;
                }
            } else {
                // Gol normal o penal: cuenta para el equipo del jugador
                if (gol.getTeam() == team) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Retorna todos los goles anotados a favor de un equipo en este partido.
     * Usado por el bot para mostrar detalles del partido (quién anotó, quién asistió).
     */
    public ArrayList<Gol> getGoalListByTeam(Team team) {
        ArrayList<Gol> result = new ArrayList<>();
        if (goals == null) return result;
        for (Gol gol : goals.values()) {
            if (gol.getKind() == Kind_of_Goal.Own_Goal) {
                if (gol.getTeam() != team) result.add(gol);
            } else {
                if (gol.getTeam() == team) result.add(gol);
            }
        }
        return result;
    }

    /**
     * Calcula el resultado del partido a partir de los goles registrados.
     * Debe llamarse DESPUÉS de agregar todos los goles.
     *
     * Asigna: score1/score2, isDraw, winnerTeam, losserTeam.
     *
     * FLUJO: addGol() × N → calculateResult() → season.registerMatch(this)
     */
    public void calculateResult() {
        int localGoals   = getGoalsByTeam(localTeam);
        int visitorGoals = getGoalsByTeam(visitorTeam);

        this.score1 = localGoals;
        this.score2 = visitorGoals;

        if (localGoals == visitorGoals) {
            isDraw     = true;
            winnerTeam = null;
            losserTeam = null;
        } else if (localGoals > visitorGoals) {
            isDraw     = false;
            winnerTeam = localTeam;
            losserTeam = visitorTeam;
        } else {
            isDraw     = false;
            winnerTeam = visitorTeam;
            losserTeam = localTeam;
        }
    }

    /**
     * Genera un resumen del partido para mostrar en el bot de Telegram.
     * Ejemplo: "Real Madrid 2 - 1 Barcelona | 2024-05-10 | Estadio Bernabéu"
     */
    public String getSummary() {
        String local   = localTeam   != null ? localTeam.getMascot()   : "Local";
        String visitor = visitorTeam != null ? visitorTeam.getMascot() : "Visitante";
        String stadiumName = stadium != null ? stadium.getName() : "Estadio desconocido";
        return local + " " + score1 + " - " + score2 + " " + visitor
             + " | " + date
             + " | " + stadiumName;
    }
}
