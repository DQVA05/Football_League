package project.bd.demo;

import java.time.LocalDate;
import java.util.HashMap;

import project.bd.logic.Defense;
import project.bd.logic.Football_Federation;
import project.bd.logic.GoalKeeper;
import project.bd.logic.Gol;
import project.bd.logic.Kind_of_Goal;
import project.bd.logic.League;
import project.bd.logic.Match;
import project.bd.logic.Midfielder;
import project.bd.logic.Province;
import project.bd.logic.Season;
import project.bd.logic.SoccerPlayer;
import project.bd.logic.Stadium;
import project.bd.logic.Striker;
import project.bd.logic.Team;
import project.bd.logic.Trainer;

/**
 * Datos de demostración para probar todos los reportes sin base de datos.
 * En producción, Main debe sustituir esta fábrica por el repositorio/JDBC.
 */
public final class DemoFederationFactory {

    private DemoFederationFactory() {
    }

    public static Football_Federation create() {
        Football_Federation federation = new Football_Federation();
        federation.setId("FED-CUBA");
        federation.setName("Federación de Fútbol");

        Province province = new Province();
        province.setId_province("HAB");
        province.setName("La Habana");

        Team lions = createTeam("TEAM-LIONS", "Leones", "Rojo");
        Team sharks = createTeam("TEAM-SHARKS", "Tiburones", "Azul");
        Team hawks = createTeam("TEAM-HAWKS", "Halcones", "Negro");

        lions.setProvince(province);
        sharks.setProvince(province);
        hawks.setProvince(province);

        League league = new League();
        league.setID_league("LIGA-2026");
        league.setName("Liga Nacional");
        league.setYear(2026);

        HashMap<String, Team> teams = new HashMap<>();
        teams.put(lions.getId_team(), lions);
        teams.put(sharks.getId_team(), sharks);
        teams.put(hawks.getId_team(), hawks);
        league.setTeams(teams);

        configureLeagueHistory(lions, sharks, hawks, league);
        configureTrainer(lions, "TR-1", "Carlos Medina", 10, 18);
        configureTrainer(sharks, "TR-2", "Miguel Torres", 20, 12);
        configureTrainer(hawks, "TR-3", "Ana Suárez", 30, 9);

        addPlayers(lions, "L", 8, 65, 32, 48);
        addPlayers(sharks, "S", 6, 72, 38, 42);
        addPlayers(hawks, "H", 11, 58, 45, 51);

        Stadium lionsStadium = createStadium("ST-1", "Estadio de los Leones", 40_000, lions, province);
        Stadium sharksStadium = createStadium("ST-2", "Arena Azul", 32_000, sharks, province);
        Stadium hawksStadium = createStadium("ST-3", "Nido Central", 28_000, hawks, province);

        HashMap<String, Stadium> stadiums = new HashMap<>();
        stadiums.put(lionsStadium.getId_stadium(), lionsStadium);
        stadiums.put(sharksStadium.getId_stadium(), sharksStadium);
        stadiums.put(hawksStadium.getId_stadium(), hawksStadium);
        province.setStadiums(stadiums);
        province.setTeams(teams);

        Season season = new Season();
        season.setId_Season("Temporada 2026");
        season.setStartDate(LocalDate.of(2026, 1, 1));
        season.setEndDate(LocalDate.of(2026, 12, 20));

        HashMap<String, Season> seasons = new HashMap<>();
        seasons.put(season.getId_Season(), season);
        league.setSeason(seasons);

        registerMatch(
                "M-1", league, season, lionsStadium, sharks,
                LocalDate.of(2026, 3, 10), 35_000,
                goal("G-1", lions, lions.getBestStriker(), lions.getBestMidfielder(), Kind_of_Goal.Goal),
                goal("G-2", lions, lions.getBestMidfielder(), null, Kind_of_Goal.Goal),
                goal("G-3", sharks, sharks.getBestStriker(), sharks.getBestMidfielder(), Kind_of_Goal.Goal));

        registerMatch(
                "M-2", league, season, sharksStadium, hawks,
                LocalDate.of(2026, 4, 5), 24_500,
                goal("G-4", sharks, sharks.getBestStriker(), null, Kind_of_Goal.Penalty),
                goal("G-5", hawks, hawks.getBestStriker(), hawks.getBestMidfielder(), Kind_of_Goal.Goal));

        registerMatch(
                "M-3", league, season, hawksStadium, lions,
                LocalDate.of(2026, 5, 21), 26_000,
                goal("G-6", lions, lions.getBestStriker(), lions.getBestMidfielder(), Kind_of_Goal.Goal),
                goal("G-7", lions, lions.getBestDefense(), null, Kind_of_Goal.Goal));

        HashMap<String, League> leagues = new HashMap<>();
        leagues.put(league.getID_league(), league);
        federation.setLeagues(leagues);
        federation.setTeams(teams);

        HashMap<String, Province> provinces = new HashMap<>();
        provinces.put(province.getId_province(), province);
        federation.setProvinces(provinces);

        return federation;
    }

    private static Team createTeam(String id, String mascot, String color) {
        Team team = new Team();
        team.setId_team(id);
        team.setMascot(mascot);
        team.setColor(color);
        team.setPlayers(new HashMap<>());
        team.setLeagues_participated(new HashMap<>());
        team.setLeagues_won(new HashMap<>());
        return team;
    }

    private static void configureLeagueHistory(Team lions, Team sharks, Team hawks, League currentLeague) {
        League previous1 = new League();
        previous1.setID_league("HIST-1");
        previous1.setName("Liga Histórica 1");

        League previous2 = new League();
        previous2.setID_league("HIST-2");
        previous2.setName("Liga Histórica 2");

        lions.getLeagues_participated().put(currentLeague.getID_league(), currentLeague);
        sharks.getLeagues_participated().put(currentLeague.getID_league(), currentLeague);
        hawks.getLeagues_participated().put(currentLeague.getID_league(), currentLeague);

        lions.getLeagues_won().put(previous1.getID_league(), previous1);
        lions.getLeagues_won().put(previous2.getID_league(), previous2);
        sharks.getLeagues_won().put(previous1.getID_league(), previous1);
    }

    private static void configureTrainer(
            Team team,
            String id,
            String name,
            int number,
            int experience) {

        Trainer trainer = new Trainer();
        trainer.setId_Trainer(id);
        trainer.setID_Member(id);
        trainer.setName(name);
        trainer.setNumber(number);
        trainer.setYearsOfExperience(experience);
        trainer.setTeam(team);
        team.setTrainer(trainer);
    }

    private static void addPlayers(
            Team team,
            String prefix,
            int strikerShots,
            int midfielderPasses,
            int defenseEntries,
            int goalkeeperSaves) {

        Striker striker = new Striker();
        preparePlayer(striker, prefix + "-ST", "Delantero " + team.getMascot(), 9, 24, team, 5);
        striker.setShotsOnGoal(strikerShots);
        striker.setPoints();

        Midfielder midfielder = new Midfielder();
        preparePlayer(midfielder, prefix + "-MI", "Medio " + team.getMascot(), 8, 26, team, 7);
        midfielder.setPassesCompleted(midfielderPasses);
        midfielder.setInterceptions(14);
        midfielder.setPoints();

        Defense defense = new Defense();
        preparePlayer(defense, prefix + "-DE", "Defensa " + team.getMascot(), 4, 28, team, 2);
        defense.setEntries(defenseEntries);
        defense.setBlocks(18);
        defense.setPoints();

        GoalKeeper goalkeeper = new GoalKeeper();
        preparePlayer(goalkeeper, prefix + "-GK", "Portero " + team.getMascot(), 1, 29, team, 1);
        goalkeeper.setSaves(goalkeeperSaves);
        goalkeeper.setGoalsConceded(10);
        goalkeeper.setPoints();

        team.getPlayers().put(striker.getId_player(), striker);
        team.getPlayers().put(midfielder.getId_player(), midfielder);
        team.getPlayers().put(defense.getId_player(), defense);
        team.getPlayers().put(goalkeeper.getId_player(), goalkeeper);
    }

    private static void preparePlayer(
            SoccerPlayer player,
            String id,
            String name,
            int number,
            int age,
            Team team,
            int assists) {

        player.setId_player(id);
        player.setID_Member(id);
        player.setName(name);
        player.setNumber(number);
        player.setAge(age);
        player.setTeam(team);
        player.setAssist(assists);
    }

    private static Stadium createStadium(
            String id,
            String name,
            int capacity,
            Team localTeam,
            Province province) {

        Stadium stadium = new Stadium();
        stadium.setId_stadium(id);
        stadium.setName(name);
        stadium.setCapacity(capacity);
        stadium.setLocal_Team(localTeam);
        stadium.setProvince(province);
        return stadium;
    }

    private static Gol goal(
            String id,
            Team team,
            SoccerPlayer scorer,
            SoccerPlayer assistant,
            Kind_of_Goal kind) {

        Gol goal = new Gol();
        goal.setId_gol(id);
        goal.setTeam(team);
        goal.setPlayer(scorer);
        goal.setAssistPlayer(assistant);
        goal.setKind(kind);
        return goal;
    }

    private static void registerMatch(
            String id,
            League league,
            Season season,
            Stadium stadium,
            Team visitor,
            LocalDate date,
            int audience,
            Gol... goals) {

        Match match = new Match();
        match.setId_match(id);
        match.setLeague(league);
        match.setSeason(season);       // Debe ir antes de setDate: trigger de fechas.
        match.setStadium(stadium);
        match.setVisitor_Team(visitor);
        match.setDate(date);
        match.setNumber_of_audiene(audience);

        for (Gol goal : goals) {
            match.addGol(goal);
        }

        match.calculateResult();
        season.registerMatch(match);
    }
}
