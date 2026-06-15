package project.bd.logic;

//Para los delanteros, podrías querer almacenar tiros a puerta.
public class Striker extends SoccerPlayer {
    private int shotsOnGoal;

    public int getShotsOnGoal() {
        return shotsOnGoal;
    }

    public void setShotsOnGoal(int shotsOnGoal) {
        this.shotsOnGoal = shotsOnGoal;
    }
}
