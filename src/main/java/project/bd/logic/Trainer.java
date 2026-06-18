package project.bd.logic;

/**
 * Entrenador de un equipo. Extiende member_team.
 *
 * AGREGADO: atributo 'number' (número de entrenador), requerido por el enunciado
 *           en el reporte "Entrenadores con más experiencia".
 *
 * NOTA sobre setLeagues_Won(): usa el tamaño de Leagues_won del equipo actual.
 * Esto asume que el entrenador siempre estuvo con el mismo equipo.
 * Es una limitación del modelo de datos actual.
 */
public class Trainer extends member_team {

    private int number;            // Número del entrenador (requerido por el enunciado)
    private int yearsOfExperience; // Años de experiencia
    private String id_Trainer;
    private int leagues_Won;       // Cantidad de ligas ganadas

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public int getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(int yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getId_Trainer() {
        return id_Trainer;
    }

    public void setId_Trainer(String id_Trainer) {
        this.id_Trainer = id_Trainer;
    }

    public int getLeagues_Won() {
        return leagues_Won;
    }

    /**
     * Actualiza la cantidad de ligas ganadas basándose en el equipo actual.
     * Se debe llamar después de actualizar Leagues_won del equipo.
     */
    public void setLeagues_Won() {
        if (getTeam() != null && getTeam().getLeagues_won() != null) {
            leagues_Won = getTeam().getLeagues_won().size();
        } else {
            leagues_Won = 0;
        }
    }
}
