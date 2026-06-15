package project.bd.logic;
//Para los porteros paradas, goles encajados.
public class GoalKeeper extends SoccerPlayer {
    private int saves;
    private int goalsConceded;

    public int getSaves() {
        return saves;
    }

    public void setSaves(int saves) {
        this.saves = saves;
    }

    public int getGoalsConceded() {
        return goalsConceded;
    }

    public void setGoalsConceded(int goalsConceded) {
        this.goalsConceded = goalsConceded;
    }
}
