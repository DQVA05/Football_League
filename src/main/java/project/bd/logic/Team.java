package project.bd.logic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map.Entry;

/**
 * Representa un equipo de fútbol.
 *
 * BUGS CORREGIDOS en los métodos getX():
 *   - iterator.next() casteaba a SoccerPlayer directamente en lugar de llamar .getValue().
 *     Esto causaba ClassCastException en runtime porque next() retorna Entry<String, SoccerPlayer>.
 *   - getBestX() hacía get(0) sin verificar si la lista estaba vacía → IndexOutOfBoundsException.
 *
 * NOTA sobre "Estado de un equipo":
 *   Los métodos de wins/losses/draws están en Season.java (no en Team).
 *   Esto respeta la Ley de Demeter: Team no debe navegar League → Season → Match.
 *   Season recibe el equipo como parámetro y hace los cálculos.
 */
public class Team {

    protected HashMap<String, League> Leagues_participated; // Ligas en las que participó
    protected HashMap<String, League> Leagues_won;          // Ligas que ganó
    private HashMap<String, SoccerPlayer> players;
    private Trainer trainer;
    protected String mascot;   // Nombre/mascota del equipo (usado como identificador visual)
    protected String color;
    protected Province province;
    protected String id_team;

    // ─── Getters y Setters ─────────────────────────────────────────────────────

    public HashMap<String, League> getLeagues_participated() {
        return Leagues_participated;
    }

    public void setLeagues_participated(HashMap<String, League> leagues_participated) {
        Leagues_participated = leagues_participated;
    }

    public HashMap<String, League> getLeagues_won() {
        return Leagues_won;
    }

    public void setLeagues_won(HashMap<String, League> leagues_won) {
        Leagues_won = leagues_won;
    }

    public HashMap<String, SoccerPlayer> getPlayers() {
        return players;
    }

    public void setPlayers(HashMap<String, SoccerPlayer> players) {
        this.players = players;
    }

    public Trainer getTrainer() {
        return trainer;
    }

    public void setTrainer(Trainer trainer) {
        this.trainer = trainer;
    }

    // Alias para compatibilidad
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

    // ─── Jugadores por posición ────────────────────────────────────────────────

    /**
     * Retorna todos los delanteros del equipo.
     * BUG CORREGIDO: iterator.next() retorna Entry<String,SoccerPlayer>,
     * se debe llamar .getValue() para obtener el jugador.
     */
    public ArrayList<Striker> getStrikers() {
        ArrayList<Striker> strikers = new ArrayList<>();
        if (players == null) return strikers;
        for (SoccerPlayer p : players.values()) {
            if (p instanceof Striker) {
                strikers.add((Striker) p);
            }
        }
        return strikers;
    }

    /**
     * Retorna el mejor delantero del equipo por puntos.
     * BUG CORREGIDO: retorna null si no hay delanteros (antes lanzaba IndexOutOfBoundsException).
     */
    public Striker getBestStriker() {
        ArrayList<Striker> strikers = getStrikers();
        if (strikers.isEmpty()) return null;
        Striker best = strikers.get(0);
        for (Striker s : strikers) {
            if (s.getPoints() > best.getPoints()) best = s;
        }
        return best;
    }

    /**
     * Retorna todos los mediocampistas del equipo.
     * BUG CORREGIDO: misma corrección de .getValue() que en getStrikers().
     */
    public ArrayList<Midfielder> getMidfielders() {
        ArrayList<Midfielder> midfielders = new ArrayList<>();
        if (players == null) return midfielders;
        for (SoccerPlayer p : players.values()) {
            if (p instanceof Midfielder) {
                midfielders.add((Midfielder) p);
            }
        }
        return midfielders;
    }

    /**
     * Retorna el mejor mediocampista del equipo por puntos.
     * BUG CORREGIDO: retorna null si no hay mediocampistas.
     */
    public Midfielder getBestMidfielder() {
        ArrayList<Midfielder> midfielders = getMidfielders();
        if (midfielders.isEmpty()) return null;
        Midfielder best = midfielders.get(0);
        for (Midfielder m : midfielders) {
            if (m.getPoints() > best.getPoints()) best = m;
        }
        return best;
    }

    /**
     * Retorna todos los porteros del equipo.
     */
    public ArrayList<GoalKeeper> getGoalKeepers() {
        ArrayList<GoalKeeper> goalKeepers = new ArrayList<>();
        if (players == null) return goalKeepers;
        for (SoccerPlayer p : players.values()) {
            if (p instanceof GoalKeeper) {
                goalKeepers.add((GoalKeeper) p);
            }
        }
        return goalKeepers;
    }

    /**
     * Retorna el mejor portero del equipo por puntos.
     * BUG CORREGIDO: retorna null si no hay porteros.
     */
    public GoalKeeper getBestGoalKeeper() {
        ArrayList<GoalKeeper> goalKeepers = getGoalKeepers();
        if (goalKeepers.isEmpty()) return null;
        GoalKeeper best = goalKeepers.get(0);
        for (GoalKeeper g : goalKeepers) {
            if (g.getPoints() > best.getPoints()) best = g;
        }
        return best;
    }

    /**
     * Retorna todos los defensas del equipo.
     */
    public ArrayList<Defense> getDefenses() {
        ArrayList<Defense> defenses = new ArrayList<>();
        if (players == null) return defenses;
        for (SoccerPlayer p : players.values()) {
            if (p instanceof Defense) {
                defenses.add((Defense) p);
            }
        }
        return defenses;
    }

    /**
     * Retorna el mejor defensa del equipo por puntos.
     * BUG CORREGIDO: retorna null si no hay defensas.
     */
    public Defense getBestDefense() {
        ArrayList<Defense> defenses = getDefenses();
        if (defenses.isEmpty()) return null;
        Defense best = defenses.get(0);
        for (Defense d : defenses) {
            if (d.getPoints() > best.getPoints()) best = d;
        }
        return best;
    }

    /**
     * Retorna todos los jugadores del equipo como lista.
     * Útil para el bot cuando necesita iterar todos los jugadores.
     */
    public ArrayList<SoccerPlayer> getAllPlayers() {
        if (players == null) return new ArrayList<>();
        return new ArrayList<>(players.values());
    }
}
