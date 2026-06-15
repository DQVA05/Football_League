package project.bd.logic;

public abstract class member_team {

    protected String name;
    protected String ID_Member;
    protected Team team;
    
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }
    public String getID_Member() {
        return ID_Member;
    }
    public void setID_Member(String iD_Member) {
        ID_Member = iD_Member;
    }
    public Team getTeam() {
        return team;
    }
    public void setTeam(Team team) {
        this.team = team;
    }
    

}
