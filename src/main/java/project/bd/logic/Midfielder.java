package project.bd.logic;
//Para los mediocampistas pases completados e intercepciones.
public class Midfielder extends SoccerPlayer {
    private int passesCompleted;
    private int interceptions;
    

    public int getPassesCompleted() {
        return passesCompleted;
    }

    public void setPassesCompleted(int passesCompleted) {
        this.passesCompleted = passesCompleted;
    }

    public int getInterceptions() {
        return interceptions;
    }

    public void setInterceptions(int interceptions) {
        this.interceptions = interceptions;
    }
}
