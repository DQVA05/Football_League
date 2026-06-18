package project.bd.logic;

/**
 * Representa un estadio de fútbol.
 *
 * ACLARACIÓN IMPORTANTE sobre audiencia:
 * - capacity          → aforo máximo del estadio (fijo, no cambia).
 * - number_of_audience→ audiencia registrada en el ÚLTIMO partido aquí jugado.
 *                       Este campo es legacy/confuso. La audiencia real por partido
 *                       se almacena en Match.number_of_audience.
 *                       Para el reporte "Estadios con mayor audiencia", Season
 *                       acumula la audiencia de todos los partidos del estadio
 *                       y divide por (partidos * capacity). No uses este campo
 *                       para ese cálculo.
 *
 * local_Team → equipo local (dueño del estadio). Determina quién es local en Match.
 */
public class Stadium {

    private Team local_Team;        // Equipo local (dueño del estadio)
    private String id_stadium;
    private String name;
    private Province province;
    private int capacity;           // Aforo máximo (usado para % de audiencia)
    private int number_of_audience; // Audiencia del último partido (legacy, ver nota arriba)

    public String getId_stadium() {
        return id_stadium;
    }

    public void setId_stadium(String id_stadium) {
        this.id_stadium = id_stadium;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Province getProvince() {
        return province;
    }

    public void setProvince(Province province) {
        this.province = province;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    /**
     * Setter con validación: la audiencia no puede exceder la capacidad del estadio.
     */
    public void setNumber_of_audience(int number_of_audience) {
        if (capacity >= number_of_audience) {
            this.number_of_audience = number_of_audience;
        } else {
            throw new IllegalArgumentException(
                "La audiencia (" + number_of_audience + ") no puede superar la capacidad del estadio (" + capacity + ")."
            );
        }
    }

    public Team getLocal_Team() {
        return local_Team;
    }

    public void setLocal_Team(Team local_Team) {
        this.local_Team = local_Team;
    }

    public int getNumber_of_audience() {
        return number_of_audience;
    }
}
