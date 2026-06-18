package project.bd.logic;

/**
 * Mediocampista. Estadísticas principales: pases completados e intercepciones.
 *
 * BUG CORREGIDO: setPoints() acumulaba sobre sí mismo (getPoints() + ...).
 *                Ahora calcula desde cero para evitar inflación infinita
 *                al llamar el método más de una vez.
 */
public class Midfielder extends SoccerPlayer {

    private int passesCompleted;  // Pases completados
    private int interceptions;    // Intercepciones

    public int getPassesCompleted() {
        return passesCompleted;
    }

    public void setPassesCompleted(int passesCompleted) {
        this.passesCompleted = passesCompleted;
    }

    public int getInterceptions() {
        return interceptions;
    }

    public void setInterceptions(int interceptions) {
        this.interceptions = interceptions;
    }

    /**
     * Puntos = asistencias + intercepciones + pases completados.
     * Siempre recalcula desde cero.
     */
    @Override
    public void setPoints() {
        this.points = getAssist() + getInterceptions() + getPassesCompleted();
    }

    /**
     * Estadísticas relevantes para el reporte Dream Team.
     */
    @Override
    public String getStats() {
        return "Pases completados: " + passesCompleted +
               " | Intercepciones: " + interceptions +
               " | Asistencias: " + assist;
    }

    @Override
    public String getPosition() {
        return "Mediocampista";
    }
}
