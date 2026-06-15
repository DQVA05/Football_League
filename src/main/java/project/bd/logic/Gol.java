package project.bd.logic;

public class Gol {
    
    private Team team;
    private Kind_of_Goal kind; 
    private SoccerPlayer player;
    private SoccerPlayer assistPlayer;
    private String id_gol;


    public String getId_gol() {
        return id_gol;
    }
    public void setId_gol(String id_gol) {
        this.id_gol = id_gol;
    }
    public Team getTeam() {
        return team;
    }
    public void setTeam(Team team) {
        this.team = team;
    }
    public Kind_of_Goal getKind() {
        return kind;
    }
    public void setKind(Kind_of_Goal kind) {
        this.kind = kind;
    }
    public SoccerPlayer getPlayer() {
        return player;
    }
    public void setPlayer(SoccerPlayer player) {
        this.player = player;
    }
    public SoccerPlayer getAssistPlayer() {
        return assistPlayer;
    }
    public void setAssistPlayer(SoccerPlayer assistPlayer) {
        this.assistPlayer = assistPlayer;
    }
    
    
}
