package project.bd.logic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map.Entry;

public class League {
    private String name;
    private int year;
    private HashMap<String, Season>  season;
    private String ID_league;
    private HashMap<String, Team> teams;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public String getID_league() {
        return ID_league;
    }

    public void setID_league(String ID_league) {
        this.ID_league = ID_league;
    }

    public HashMap<String, Team> getTeams() {
        return teams;
    }

    public void setTeams(HashMap<String, Team> teams) {
        this.teams = teams;
    }

   


    /* Entrenadores con más experiencia "claramente en todas las temporadas de una liga en especifico": El reporte deberá incluir el nombre, el número y los años
de experiencia del entrenador y equipo al que pertenece, y estar ordenado descendentemente por
la cantidad de campeonatos ganados por los mismos. */
public ArrayList<Trainer> BestTrainers() {
    ArrayList<Trainer> trainers = new ArrayList<>();
    
    // Implementation to retrieve the best trainers based on experience and championships won
    return new ArrayList<>();
}

public HashMap<String, Season> getSeason() {
    return season;
}

public void setSeason(HashMap<String, Season> season) {
    this.season = season;
}

}
