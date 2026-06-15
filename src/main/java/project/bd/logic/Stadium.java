package project.bd.logic;

public class Stadium {
    private Team local_Team;
    private String id_stadium;
    private String name;
    private Province province;  
    private int capacity;
    private int number_of_audience; // for each stadium have a differente number of audience.

    public String getId_stadium() {
        return id_stadium;
    }
    public void setId_stadium(String id_stadium) {
        this.id_stadium = id_stadium;
    }
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }
    public Province getProvince() {
        return province;
    }
    public void setProvince(Province province) {
        this.province = province;
    }
    public int getCapacity() {
        return capacity;
    }
    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
 
    public void setNumber_of_audiene(int number_of_audience) {
      if (capacity>=number_of_audience) {
        this.number_of_audience = number_of_audience;
      }else{
        throw new IllegalArgumentException("Number of audience cannot exceed stadium capacity.");
      }
    }
    public Team getLocal_Team() {
        return local_Team;
    }
    public void setLocal_Team(Team local_Team) {
        this.local_Team = local_Team;
    }
    public int getNumber_of_audience() {
        return number_of_audience;
    }
  
    
    
}
