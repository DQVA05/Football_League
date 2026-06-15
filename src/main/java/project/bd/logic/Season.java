package project.bd.logic;

import java.lang.reflect.Array;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;

//Start Date and End date
public class Season {
    private Team winnerTeam;
    private String id_Season;
    private LocalDate startDate;
    private LocalDate endDate;
    private HashMap<String, Match> match; //match has the atribbute of stadium 
    private HashMap<Integer, Team> Table_teams;
    private boolean isFinished;

    public String getId_Season() {
        return id_Season;
    }

    public void setId_Season(String id_Season) {
        this.id_Season = id_Season;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        if (endDate != this.startDate) {
            this.endDate = endDate;

        }else{
            throw new IllegalArgumentException("It can't be the endDate equals to startDate");
        }
    }

    public Team getWinnerTeam() {
        return winnerTeam;
    }

    public void setWinnerTeam(Team winnerTeam) {
        if (isFinished) {
            this.winnerTeam = winnerTeam;
        }
    }

    public HashMap<String, Match> getMatch() {
        return match;
    }

    public void setMatch(HashMap<String, Match> match) {
        this.match = match;
    }

    public int getWins(Team team) {
        int wins = 0;
        for (Match match : match.values()) {
            if (!match.isDraw() && match.getWinnerTeam() == team) {
                wins++;
            }
        }
        return wins;
    }

    public int getWinsAsVisitor(Team team) {
        int wins = 0;
        for (Match match : match.values()) {
            if (!match.isDraw() && match.getStadium().getLocal_Team() != team) {
                wins++;
            }
        }
        return wins;
    }

    public int getLosses(Team team) {
        int losses = 0;
        for (Match match : match.values()) {
            if (!match.isDraw() && match.getWinnerTeam() != team) {
                losses++;
            }
        }
        return losses;
    }

    public int getLossessVisitor(Team team) {
        int losses = 0;
        for (Match match : match.values()) {
            if (!match.isDraw() && match.getStadium().getLocal_Team() != team) {
                losses++;
            }
        }
        return losses;
    }

    public int getDrawasLocal(Team team) {
        int draw = 0;
        for (Match match : match.values()) {
            if (match.isDraw() && match.getStadium().getLocal_Team() == team) {
                draw++;
            }
        }
        return draw;
    }

    public int getDrawasVisitor(Team team) {
        int draw = 0;
        for (Match match : match.values()) {
            if (match.isDraw() && match.getStadium().getLocal_Team() != team) {
                draw++;
            }
        }
        return draw;
    }

    /*
     * Partidos jugados por fecha: se mostrará, dada una fecha y un estadio, la
     * información del
     * partido realizado que cumpla con esos parámetros. Si el estadio no se pasa
     * como parámetro, se
     * mostrará la información correspondiente a todos los partidos realizados en
     * esa fecha.
     */
    /*
     * Después el bot se encarga de mostrar la información del partido deseado o de
     * lo deseados
     */
    public ArrayList<Match> getMatchesByDateAndStadium(LocalDate date, Stadium stadium) {
        // Implementation to retrieve matches by date and stadium
        ArrayList<Match> matches = new ArrayList<>();
        for (Match match : match.values()) {
            if (match.getDate().equals(date)) {
                if (stadium == null) {
                    matches.add(match);
                } else if (match.getStadium() == stadium) {
                    matches.add(match);
                }
            }
        }
        return matches;
    }
    /*
     * Estadios con mayor audiencia: se mostrará el listado de los estadios
     * ordenados a partir de su
     * porcentaje de audiencia, es decir, la audiencia total que ha tenido el
     * estadio / la audiencia total
     * que pudo haber tenido * 100.
     */

    public HashMap<Stadium, Double> getStadiumsByAudience() {
        // Implementation to retrieve stadiums ordered by audience percentage
        HashMap<Stadium, Double> stadiumsByAudience = new HashMap<>();
        for (Match match : match.values()) {
            Stadium stadium = match.getStadium();
            int audience = match.getNumber_of_audiene();
            int maxAudience = stadium.getNumber_of_audience();
            if (maxAudience > 0) {
                double percentage = (double) audience / maxAudience * 100;
                stadiumsByAudience.put(stadium, percentage);
            }
        }
        return stadiumsByAudience;
    } // arreglar este codigo ya que se puede tomar el mismo estadio se debe calcular
      // todos los partidos de un estadio y luego hacer la operación planteada y luego
      // meterlo en un mapa ordenado por porcentaje de audiencia

    public HashMap<Integer, Team> getTable_teams() {
        return Table_teams;
    }

    public void setTable_teams(HashMap<Integer, Team> table_teams) {
        Table_teams = table_teams;
    }
    
}