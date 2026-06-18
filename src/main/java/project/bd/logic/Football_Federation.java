package project.bd.logic;

import java.util.HashMap;

/**
 * Federación de fútbol. Es la entidad raíz del sistema.
 *
 * Contiene:
 * - Provincias (con sus estadios y equipos locales).
 * - Equipos registrados en la federación.
 * - Ligas organizadas por la federación.
 *
 * Para el bot de Telegram, Football_Federation es el punto de entrada:
 * desde aquí se accede a leagues → seasons → matches para todos los reportes.
 *
 * Ejemplo de acceso típico desde el bot:
 *   federation.getLeagues().get(leagueId).getSeason().get(seasonId).getPositionTable()
 */
public class Football_Federation {

    private String name;
    private String id;
    private HashMap<String, Province> provinces; // Provincias del país
    private HashMap<String, Team> teams;          // Equipos registrados
    private HashMap<String, League> leagues;      // Ligas organizadas

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public HashMap<String, Province> getProvinces() {
        return provinces;
    }

    public void setProvinces(HashMap<String, Province> provinces) {
        this.provinces = provinces;
    }

    public HashMap<String, Team> getTeams() {
        return teams;
    }

    public void setTeams(HashMap<String, Team> teams) {
        this.teams = teams;
    }

    public HashMap<String, League> getLeagues() {
        return leagues;
    }

    public void setLeagues(HashMap<String, League> leagues) {
        this.leagues = leagues;
    }
}
