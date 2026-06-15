package project.bd.logic;
//Para los defensas entradas y bloqueos.
public class Defense extends SoccerPlayer {
    private int entries;
    private int blocks;

    public int getEntries() {
        return entries;
    }

    public void setEntries(int entries) {
        this.entries = entries;
    }

    public int getBlocks() {
        return blocks;
    }

    public void setBlocks(int blocks) {
        this.blocks = blocks;
    }
}
