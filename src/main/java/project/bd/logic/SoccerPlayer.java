package project.bd.logic;

/**
 * Clase abstracta base para todos los jugadores de fútbol.
 * Extiende member_team y agrega atributos propios de un jugador:
 * número de camiseta, edad, asistencias y puntos.
 *
 * Cada subclase (Striker, Midfielder, Defense, GoalKeeper) debe implementar:
 *   - setPoints(): calcula los puntos según las estadísticas de la posición.
 *   - getStats(): retorna un String formateado con las estadísticas relevantes
 *                 (usado por el bot de Telegram para el reporte Dream Team).
 */
public abstract class SoccerPlayer extends member_team {

    protected int number;   // Número de camiseta
    protected int age;
    protected String id_player;
    protected int assist;   // Asistencias totales
    protected int points;   // Puntuación calculada según posición

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getId_player() {
        return id_player;
    }

    public void setId_player(String id_player) {
        this.id_player = id_player;
    }

    public int getAssist() {
        return assist;
    }

    public void setAssist(int assist) {
        this.assist = assist;
    }

    public int getPoints() {
        return points;
    }

    /**
     * Calcula y asigna los puntos del jugador según sus estadísticas.
     * IMPORTANTE: siempre calcula desde cero para evitar acumulación
     * infinita si se llama múltiples veces.
     */
    public abstract void setPoints();

    /**
     * Retorna un String con las estadísticas relevantes del jugador.
     * Usado por el bot de Telegram para el reporte "Equipo Todo Estrellas".
     * Cada subclase muestra las estadísticas que justifican su selección.
     */
    public abstract String getStats();

    /**
     * Retorna el nombre de la posición del jugador en español.
     * Usado por el bot de Telegram para el reporte "Equipo Todo Estrellas".
     */
    public abstract String getPosition();
}
