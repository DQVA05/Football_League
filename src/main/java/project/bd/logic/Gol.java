package project.bd.logic;

/**
 * Representa un gol anotado en un partido.
 * Contiene quién anotó, quién asistió, a qué equipo pertenece el gol y el tipo.
 *
 * IMPORTANTE para el bot de Telegram:
 * - getPlayer()      → jugador que anotó
 * - getAssistPlayer()→ jugador que dio la asistencia (puede ser null)
 * - getTeam()        → equipo al que se le suma el gol
 * - getKind()        → tipo de gol (Penalty, Goal, Own_Goal)
 *
 * En caso de Own_Goal, el gol se registra a favor del equipo CONTRARIO,
 * pero getTeam() apunta al equipo del jugador que lo anotó.
 * Esta lógica debe manejarse en Match.getGoalsByTeam().
 */
public class Gol {

    private Team team;                // Equipo al que se le acredita el gol
    private Kind_of_Goal kind;        // Tipo de gol
    private SoccerPlayer player;      // Jugador que anotó
    private SoccerPlayer assistPlayer;// Jugador que asistió (puede ser null)
    private String id_gol;

    public String getId_gol() {
        return id_gol;
    }

    public void setId_gol(String id_gol) {
        this.id_gol = id_gol;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }

    public Kind_of_Goal getKind() {
        return kind;
    }

    public void setKind(Kind_of_Goal kind) {
        this.kind = kind;
    }

    public SoccerPlayer getPlayer() {
        return player;
    }

    public void setPlayer(SoccerPlayer player) {
        this.player = player;
    }

    public SoccerPlayer getAssistPlayer() {
        return assistPlayer;
    }

    public void setAssistPlayer(SoccerPlayer assistPlayer) {
        this.assistPlayer = assistPlayer;
    }
}
