package project.bd.logic;

import java.time.LocalDate;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Representa una temporada de la liga.
 *
 * Una temporada tiene:
 * - Rango de fechas (startDate..endDate) → el trigger de Match.setDate() lo
 * usa.
 * - Un mapa de partidos jugados.
 * - Un mapa de puntos acumulados por equipo (teamPoints).
 * - El equipo ganador (se asigna al finalizar).
 *
 * RESPONSABILIDADES DE Season (Ley de Demeter):
 * Season es quien sabe de partidos y puntos. Team no navega hasta Match.
 * El bot de Telegram llama a Season para obtener todos los reportes.
 *
 * FLUJO PARA REGISTRAR UN PARTIDO:
 * match.setSeason(season)
 * match.setDate(fecha) ← trigger de fechas
 * match.addGol(gol1) × N
 * match.calculateResult() ← calcula ganador
 * season.registerMatch(match) ← actualiza puntos en la tabla
 */
public class Season {

    private Team winnerTeam;
    private String id_Season;
    private LocalDate startDate;
    private LocalDate endDate;
    private HashMap<String, Match> match; // Partidos de la temporada
    private HashMap<Team, Integer> teamPoints; // Puntos acumulados por equipo
    private boolean isFinished;

    // ─── Getters y Setters básicos ─────────────────────────────────────────────

    public String getId_Season() {
        return id_Season;
    }

    public void setId_Season(String id_Season) {
        this.id_Season = id_Season;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    /**
     * BUG CORREGIDO: la comparación original usaba != (referencia) en vez de
     * .equals().
     * Para LocalDate (objetos) siempre usar .equals() o .isEqual().
     */
    public void setEndDate(LocalDate endDate) {
        if (startDate != null && endDate.isEqual(startDate)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser igual a la fecha de inicio.");
        }
        if (startDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        this.endDate = endDate;
    }

    public Team getWinnerTeam() {
        return winnerTeam;
    }

    /**
     * Solo se puede asignar el ganador si la temporada está finalizada.
     */
    public void setWinnerTeam(Team winnerTeam) {
        if (isFinished) {
            this.winnerTeam = winnerTeam;
        } else {
            throw new IllegalStateException("No se puede asignar un ganador hasta que la temporada finalice.");
        }
    }

    public boolean isFinished() {
        return isFinished;
    }

    /**
     * Marca la temporada como finalizada y calcula el equipo ganador
     * automáticamente.
     */
    public void finishSeason() {
        this.isFinished = true;
        // Calcula el ganador como el equipo con más puntos
        ArrayList<Team> table = getPositionTable();
        if (!table.isEmpty()) {
            this.winnerTeam = table.get(0);
        }
    }

    public HashMap<String, Match> getMatch() {
        return match;
    }

    public void setMatch(HashMap<String, Match> match) {
        this.match = match;
    }

    /**
     * Reconstruye la tabla de puntos desde cero usando los partidos actuales.
     * Debe llamarse después de modificar o eliminar un partido o un gol.
     */
    public void rebuildStandings() {
        teamPoints = new HashMap<>();
        if (match != null) {
            for (Match currentMatch : match.values()) {
                if (currentMatch != null) {
                    currentMatch.calculateResult();
                    if (currentMatch.isDraw()) {
                        addPoints(currentMatch.getLocalTeam(), 1);
                        addPoints(currentMatch.getVisitor_Team(), 1);
                    } else {
                        addPoints(currentMatch.getWinnerTeam(), 3);
                    }
                }
            }
        }
    }

    // ─── Registro de partidos y puntos ─────────────────────────────────────────

    /**
     * Registra un partido ya jugado en la temporada y actualiza la tabla de puntos.
     *
     * PRE-CONDICIÓN: match.calculateResult() debe haberse llamado antes.
     *
     * Reglas de puntos:
     * Ganador → +3 puntos
     * Empate → +1 punto para cada equipo
     * Perdedor → +0 puntos
     */
    public void registerMatch(Match m) {
        if (match == null) {
            match = new HashMap<>();
        }
        if (teamPoints == null) {
            teamPoints = new HashMap<>();
        }
        match.put(m.getId_match(), m);

        if (m.isDraw()) {
            // Empate: ambos suman 1
            addPoints(m.getLocalTeam(), 1);
            addPoints(m.getVisitor_Team(), 1);
        } else {
            // Victoria: ganador suma 3
            addPoints(m.getWinnerTeam(), 3);
            // Perdedor suma 0 (no se hace nada)
        }
    }

    /**
     * Suma puntos a un equipo en la tabla. Inicializa en 0 si es la primera vez.
     */
    private void addPoints(Team team, int pts) {
        if (team == null)
            return;
        teamPoints.put(team, teamPoints.getOrDefault(team, 0) + pts);
    }

    /**
     * Retorna los puntos acumulados de un equipo en esta temporada.
     * Retorna 0 si el equipo no ha jugado o no está en la tabla.
     */
    public int getTeamPoints(Team team) {
        if (teamPoints == null)
            return 0;
        return teamPoints.getOrDefault(team, 0);
    }

    // ─── Tabla de posiciones ───────────────────────────────────────────────────

    /**
     * REPORTE: Tabla de posiciones.
     * Retorna los equipos ordenados descendentemente por puntos.
     *
     * Para el bot de Telegram, iterar esta lista e imprimir:
     * (posición) equipo.getMascot() → season.getTeamPoints(equipo) pts
     *
     * NOTA: Se usa ArrayList (no HashMap) porque dos equipos pueden tener
     * los mismos puntos y el HashMap sobrescribiría entradas duplicadas.
     */
    public ArrayList<Team> getPositionTable() {
        ArrayList<Team> table = new ArrayList<>();

        if (teamPoints != null) {
            table = new ArrayList<>(teamPoints.keySet());
            table.sort((a, b) -> teamPoints.getOrDefault(b, 0) - teamPoints.getOrDefault(a, 0));
        }

        return table;
    }

    // ─── Estado de un equipo (9 valores: total/local/visitante ×
    // ganados/empatados/perdidos) ──

    /**
     * REPORTE: Partidos ganados en total.
     */
    public int getWins(Team team) {
        if (match == null)
            return 0;
        int wins = 0;
        for (Match m : match.values()) {
            if (!m.isDraw() && m.getWinnerTeam() == team) {
                wins++;
            }
        }
        return wins;
    }

    /**
     * REPORTE: Partidos ganados como local.
     */
    public int getWinsAsLocal(Team team) {
        if (match == null)
            return 0;
        int wins = 0;
        for (Match m : match.values()) {
            boolean isLocal = m.getLocalTeam() == team;
            if (!m.isDraw() && isLocal && m.getWinnerTeam() == team) {
                wins++;
            }
        }
        return wins;
    }

    /**
     * REPORTE: Partidos ganados como visitante.
     * BUG CORREGIDO: el original no verificaba que el equipo fuera el ganador.
     */
    public int getWinsAsVisitor(Team team) {
        if (match == null)
            return 0;
        int wins = 0;
        for (Match m : match.values()) {
            boolean isVisitor = m.getVisitor_Team() == team;
            if (!m.isDraw() && isVisitor && m.getWinnerTeam() == team) {
                wins++;
            }
        }
        return wins;
    }

    /**
     * REPORTE: Partidos perdidos en total.
     * BUG CORREGIDO: el original contaba empates como derrotas. que fuerte
     */
    public int getLosses(Team team) {
        if (match == null)
            return 0;
        int losses = 0;
        for (Match m : match.values()) {
            if (!m.isDraw() && m.getLosserTeam() == team) {
                losses++;
            }
        }
        return losses;
    }

    /**
     * REPORTE: Partidos perdidos como local.
     */
    public int getLossesAsLocal(Team team) {
        if (match == null)
            return 0;
        int losses = 0;
        for (Match m : match.values()) {
            boolean isLocal = m.getLocalTeam() == team;
            if (!m.isDraw() && isLocal && m.getLosserTeam() == team) {
                losses++;
            }
        }
        return losses;
    }

    /**
     * REPORTE: Partidos perdidos como visitante.
     * BUG CORREGIDO: el original no filtraba por equipo perdedor correctamente.
     */
    public int getLossesAsVisitor(Team team) {
        if (match == null)
            return 0;
        int losses = 0;
        for (Match m : match.values()) {
            boolean isVisitor = m.getVisitor_Team() == team;
            if (!m.isDraw() && isVisitor && m.getLosserTeam() == team) {
                losses++;
            }
        }
        return losses;
    }

    /**
     * REPORTE: Partidos empatados en total.
     */
    public int getDraws(Team team) {
        if (match == null)
            return 0;
        int draws = 0;
        for (Match m : match.values()) {
            if (m.isDraw() && (m.getLocalTeam() == team || m.getVisitor_Team() == team)) {
                draws++;
            }
        }
        return draws;
    }

    /**
     * REPORTE: Partidos empatados como local.
     */
    public int getDrawsAsLocal(Team team) {
        if (match == null)
            return 0;
        int draws = 0;
        for (Match m : match.values()) {
            if (m.isDraw() && m.getLocalTeam() == team) {
                draws++;
            }
        }
        return draws;
    }

    /**
     * REPORTE: Partidos empatados como visitante.
     */
    public int getDrawsAsVisitor(Team team) {
        if (match == null)
            return 0;
        int draws = 0;
        for (Match m : match.values()) {
            if (m.isDraw() && m.getVisitor_Team() == team) {
                draws++;
            }
        }
        return draws;
    }

    // ─── Partidos por fecha y estadio ──────────────────────────────────────────

    /**
     * REPORTE: Partidos jugados por fecha (y opcionalmente por estadio).
     *
     * @param date    Fecha a buscar (obligatorio).
     * @param stadium Estadio a filtrar. Si es null, retorna TODOS los partidos de
     *                esa fecha.
     *
     *                El bot de Telegram llama este método y luego formatea cada
     *                Match con getSummary().
     */
    public ArrayList<Match> getMatchesByDateAndStadium(LocalDate date, Stadium stadium) {
        ArrayList<Match> matches = new ArrayList<>();
        if (match == null)
            return matches;
        for (Match m : match.values()) {
            if (m.getDate().equals(date)) {
                if (stadium == null || m.getStadium() == stadium) {
                    matches.add(m);
                }
            }
        }
        return matches;
    }

    // ─── Partidos por equipos ──────────────────────────────────────────────────

    /**
     * REPORTE: Partidos que involucran a dos equipos específicos.
     * Incluye partidos donde team es local y opponent es visitante, y viceversa.
     *
     * Para mostrar goles y asistencias, el bot itera match.getGoalListByTeam(team).
     */
    public ArrayList<Match> getMatchesByTeam(Team team, Team opponent) {
        ArrayList<Match> matches = new ArrayList<>();
        if (match == null)
            return matches;
        for (Match m : match.values()) {
            boolean teamVsOpponent = (m.getLocalTeam() == team && m.getVisitor_Team() == opponent);
            boolean opponentVsTeam = (m.getLocalTeam() == opponent && m.getVisitor_Team() == team);
            if (teamVsOpponent || opponentVsTeam) {
                matches.add(m);
            }
        }
        return matches;
    }

    // ─── Estadios con mayor audiencia ──────────────────────────────────────────

    /**
     * REPORTE: Estadios ordenados por porcentaje de audiencia descendente.
     *
     * Fórmula: (audiencia total acumulada del estadio / (partidos * capacidad)) *
     * 100
     *
     * BUG CORREGIDO: el original sobreescribía el mismo estadio si aparecía en
     * múltiples partidos. Ahora acumula la audiencia de todos los partidos del
     * estadio.
     *
     * Retorna lista de pares (Estadio, Porcentaje) ordenada desc.
     * El bot itera esta lista para mostrar el ranking.
     */
    public ArrayList<Map.Entry<Stadium, Double>> getStadiumsByAudience() {
        if (match == null)
            return new ArrayList<>();

        // Acumular: audiencia total y cantidad de partidos por estadio
        HashMap<Stadium, int[]> accumulated = new HashMap<>();
        // int[0] = audiencia total acumulada
        // int[1] = número de partidos jugados en ese estadio

        for (Match m : match.values()) {
            Stadium s = m.getStadium();
            if (s == null || s.getCapacity() <= 0)
                continue;

            accumulated.computeIfAbsent(s, k -> new int[] { 0, 0 });
            accumulated.get(s)[0] += m.getNumber_of_audience(); // suma audiencia real
            accumulated.get(s)[1] += 1; // cuenta el partido
        }

        // Calcular porcentaje: audiencia_total / (partidos * capacidad) * 100
        ArrayList<Map.Entry<Stadium, Double>> result = new ArrayList<>();
        for (Map.Entry<Stadium, int[]> entry : accumulated.entrySet()) {
            Stadium s = entry.getKey();
            int totalAudience = entry.getValue()[0];
            int numMatches = entry.getValue()[1];
            double maxPossible = (double) numMatches * s.getCapacity();
            double percentage = (totalAudience / maxPossible) * 100.0;
            result.add(new AbstractMap.SimpleEntry<>(s, percentage));
        }

        // Ordenar descendentemente por porcentaje
        result.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        return result;
    }
}
