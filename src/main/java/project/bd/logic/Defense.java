package project.bd.logic;

/**
 * Defensa. Estadísticas principales: entradas (tackles) y bloqueos.
 *
 * BUG CORREGIDO: setPoints() sumaba getAssist() dos veces.
 *                Ahora cada componente se suma una sola vez.
 */
public class Defense extends SoccerPlayer {

    private int entries; // Entradas / tackles
    private int blocks;  // Bloqueos

    public int getEntries() {
        return entries;
    }

    public void setEntries(int entries) {
        this.entries = entries;
    }

    public int getBlocks() {
        return blocks;
    }

    public void setBlocks(int blocks) {
        this.blocks = blocks;
    }

    /**
     * Puntos = asistencias + bloqueos + entradas.
     * Siempre recalcula desde cero.
     */
    @Override
    public void setPoints() {
        this.points = getAssist() + getBlocks() + getEntries();
    }

    /**
     * Estadísticas relevantes para el reporte Dream Team.
     */
    @Override
    public String getStats() {
        return "Entradas: " + entries +
               " | Bloqueos: " + blocks +
               " | Asistencias: " + assist;
    }

    @Override
    public String getPosition() {
        return "Defensa";
    }
}
