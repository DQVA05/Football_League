package project.bd.logic;

/**
 * Delantero. Estadística principal: tiros a puerta (shotsOnGoal) y asistencias.
 *
 * BUG CORREGIDO: setPoints() asignaba a this.assist en lugar de this.points.
 * BUG CORREGIDO: setPoints() acumulaba sobre sí mismo (getPoints() + ...).
 *                Ahora calcula desde cero.
 */
public class Striker extends SoccerPlayer {

    private int shotsOnGoal; // Tiros a puerta

    public int getShotsOnGoal() {
        return shotsOnGoal;
    }

    public void setShotsOnGoal(int shotsOnGoal) {
        this.shotsOnGoal = shotsOnGoal;
    }

    /**
     * Puntos = tiros a puerta + asistencias.
     * Siempre recalcula desde cero.
     */
    @Override
    public void setPoints() {
        this.points = getShotsOnGoal() + getAssist();
    }

    /**
     * Estadísticas relevantes para el reporte Dream Team.
     * El bot de Telegram mostrará esto al listar el equipo todo estrellas.
     */
    @Override
    public String getStats() {
        return "Tiros a puerta: " + shotsOnGoal + " | Asistencias: " + assist;
    }

    @Override
    public String getPosition() {
        return "Delantero";
    }
}
