package project.bd.logic;

public abstract class SoccerPlayer extends member_team {
    protected int number;
    protected int age;
    protected String id_player;
    protected int assist;
    
    public int getNumber() {
        return number;
    }
    public void setNumber(int number) {
        this.number = number;
    }
    public int getAge() {
        return age;
    }
    public void setAge(int age) {
        this.age = age;
    }
    public String getId_player() {
        return id_player;
    }
    public void setId_player(String id_player) {
        this.id_player = id_player;
    }
    public int getAssist() {
        return assist;
    }
    public void setAssist(int assist) {
        this.assist = assist;
    }

    
}
