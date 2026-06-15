package project.bd.logic;

public class Trainer extends SoccerPlayer {
    private int yearsOfExperience;
    private String id_Trainer;
    private int Leagues_Won;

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
        return Leagues_Won;
    }
    public void setLeagues_Won() {
        Leagues_Won = getTeam().Leagues_won.size();//the size give you how many leagues the team has won when was its trainer
    }
    
}
