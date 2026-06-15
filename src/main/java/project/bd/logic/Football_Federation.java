package project.bd.logic;

import java.util.HashMap;

public class Football_Federation {
    private String name;
    private String id;
    private HashMap<String, Province> provinces;
    private HashMap<String, Team> teams;
    private HashMap<String, League> leagues;
    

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
