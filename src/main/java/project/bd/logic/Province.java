package project.bd.logic;

import java.util.HashMap;
// a province can have multiple stadiums 
public class Province{
    private String id_province;
    private HashMap<String, Stadium> stadiums; 
     private HashMap<String, Team> teams;
     public String getId_province() {
         return id_province;
     }
     public void setId_province(String id_province) {
         this.id_province = id_province;
     }
     public HashMap<String, Stadium> getStadiums() {
         return stadiums;
     }
     public void setStadiums(HashMap<String, Stadium> stadiums) {
         this.stadiums = stadiums;
     }
     public HashMap<String, Team> getTeams() {
         return teams;
     }
     public void setTeams(HashMap<String, Team> teams) {
         this.teams = teams;
     } 

     
}
