package project.bd.logic;

import java.time.LocalDate;
import java.util.HashMap;

public class Match {
    private Stadium stadium;
    private Team winnerTeam;
    private Team losserTeam;
    private int score1;
    private int score2;
    private LocalDate date;
    private Season season;
    private League league;
    private String id_match;
    private HashMap<String, Gol> goals;
    private int number_of_audiene; // for each match have a differente number of audience.
    private boolean isDraw;
    
    public Team getWinnerTeam() {
        return winnerTeam;
    }
    public void setWinnerTeam(Team winnerTeam) {
        this.winnerTeam = winnerTeam;
    }
    public Team getLosserTeam() {
        return losserTeam;
    }
    public void setLosserTeam(Team visitanTeam) {
        this.losserTeam = visitanTeam;
    }
    public int getScore1() {
        return score1;
    }
    public void setScore1(int score1) {
        this.score1 = score1;
    }
    public int getScore2() {
        return score2;
    }
    public void setScore2(int score2) {
        this.score2 = score2;
    }
    public LocalDate getDate() {
        return date;
    }
    public void setDate(LocalDate date) {
        if (season.getStartDate().isBefore(date) && season.getEndDate().isAfter(date)) { //logica de negocio un poco rara pq según estos metodo no pueden ser el mismo día kind of crazy 
                   throw new IllegalArgumentException("Date is not within the season.");
        }else{
                    this.date = date;
        }

    }
    public Season getSeason() {
        return season;
    }
    public void setSeason(Season season) {
        this.season = season;
    }
    public League getLeague() {
        return league;
    }
    public void setLeague(League league) {
        this.league = league;
    }
    public String getId_match() {
        return id_match;
    }
    public void setId_match(String id_match) {
        this.id_match = id_match;
    }
    public HashMap<String, Gol> getGoals() {
        return goals;
    }
    public void setGoals(HashMap<String, Gol> goals) {
        this.goals = goals;
    }
    public int getNumber_of_audiene() {
        return number_of_audiene;
    }
    public void setNumber_of_audiene(int number_of_audiene) {
        this.number_of_audiene = number_of_audiene;
    }
    public boolean isDraw() {
        return isDraw;
    }
    public void setDraw(boolean isDraw) {
        this.isDraw = isDraw;
    }
    public Stadium getStadium() {
        return stadium;
    }
    public void setStadium(Stadium stadium) {
        this.stadium = stadium;
    }

    

    /* Objective 
    - match calculates how many goals have the match of each team 
    -match says who wins and lose by taking the goals
    
    */


}
