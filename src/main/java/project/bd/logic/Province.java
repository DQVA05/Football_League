package project.bd.logic;

import java.util.HashMap;

/**
 * Representa una provincia. Puede contener múltiples estadios y equipos.
 */
public class Province {

    private String id_province;
    private String name;
    private HashMap<String, Stadium> stadiums; // Estadios en esta provincia
    private HashMap<String, Team> teams;       // Equipos de esta provincia

    public String getId_province() {
        return id_province;
    }

    public void setId_province(String id_province) {
        this.id_province = id_province;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public HashMap<String, Stadium> getStadiums() {
        return stadiums;
    }

    public void setStadiums(HashMap<String, Stadium> stadiums) {
        this.stadiums = stadiums;
    }

    public HashMap<String, Team> getTeams() {
        return teams;
    }

    public void setTeams(HashMap<String, Team> teams) {
        this.teams = teams;
    }
}
