package project.bd.logic;

/**
 * Portero. Estadísticas principales: paradas y goles encajados.
 *
 * BUG CORREGIDO: setPoints() acumulaba sobre sí mismo (getPoints() + ...).
 *                Ahora calcula desde cero.
 */
public class GoalKeeper extends SoccerPlayer {

    private int saves;          // Paradas
    private int goalsConceded;  // Goles encajados (resta puntos)

    public int getSaves() {
        return saves;
    }

    public void setSaves(int saves) {
        this.saves = saves;
    }

    public int getGoalsConceded() {
        return goalsConceded;
    }

    public void setGoalsConceded(int goalsConceded) {
        this.goalsConceded = goalsConceded;
    }

    /**
     * Puntos = asistencias + paradas - goles encajados.
     * Siempre recalcula desde cero.
     * Un portero que encaja muchos goles tiene puntuación baja.
     */
    @Override
    public void setPoints() {
        this.points = getAssist() + getSaves() - getGoalsConceded();
    }

    /**
     * Estadísticas relevantes para el reporte Dream Team.
     */
    @Override
    public String getStats() {
        return "Paradas: " + saves +
               " | Goles encajados: " + goalsConceded +
               " | Asistencias: " + assist;
    }

    @Override
    public String getPosition() {
        return "Portero";
    }
}
