package project.bd.logic;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map.Entry;

//Championships Participated, Championships Won, Mascot, Color, Province
public class Team {
    protected HashMap<String, League> Leagues_participated; // also known as League
    protected HashMap<String, League> Leagues_won;
    protected String mascot;
    protected String color;
    protected Province province;
    protected String id_team;

    public HashMap<String, League> getChampionships_participated() {
        return Leagues_participated;
    }

    public void setChampionships_participated(HashMap<String, League> championships_participated) {
        this.Leagues_participated = championships_participated;
    }

    public HashMap<String, League> getChampionships_won() {
        return Leagues_won;
    }

    public void setChampionships_won(HashMap<String, League> championships_won) {
        this.Leagues_won = championships_won;
    }

    public String getMascot() {
        return mascot;
    }

    public void setMascot(String mascot) {
        this.mascot = mascot;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Province getProvince() {
        return province;
    }

    public void setProvince(Province province) {
        this.province = province;
    }

    public String getId_team() {
        return id_team;
    }

    public void setId_team(String id_team) {
        this.id_team = id_team;
    }

    /*
     * Estado de un equipo: se mostrará, dado un equipo, la cantidad de juegos que
     * ganó, empató y
     * perdió (la cantidad total, la cantidad como visitante y la cantidad como
     * local).
     */


    /*public int getWins() {
        // Implementation to calculate the number of wins
        // championships_participated.values().stream().forEach(league -> {
        // // Logic to count wins in each league

        // });
        Iterator<Entry<String, League>> it = Leagues_participated.entrySet().iterator(); // what is this ???
        League l;

        HashMap<String, Match> match;
        Match m;
        int wins = 0;
        while (it.hasNext()) {
            l = (League) it.next();
            // Each season in l.getSeasons().values() must be processed separately.
            Iterator<Entry<String, Match>> matchIterator = match.entrySet().iterator();
            while (matchIterator.hasNext()) {
                // Process each match
                m = (Match) matchIterator.next();
                if (!m.isDraw()) {
                    if (m.getWinnerTeam() == this) {
                        wins++;
                    }
                }
            }

        }

        return wins;
    } en este codigo rompiste una regla de software 
    no se cual pero la rompiste 
    ya que no se puede integrar un metodo en una clase para sacar la informacion
     de los partidos teniendo una clase de intermedio */
    

    

}
