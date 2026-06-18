package project.bd.repo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import project.bd.bot.ManagedEntity;
import project.bd.database.ConnectionFactory;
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
import project.bd.service.LeagueDataService;

/**
 * Traduce entre las tablas PostgreSQL y el modelo de objetos usado por los
 * reportes del bot.
 */
public final class LeagueDatabaseRepository {

    private final ConnectionFactory connectionFactory;

    public LeagueDatabaseRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
    }

    public Football_Federation loadFederation() {
        try (Connection connection = connectionFactory.openConnection()) {
            Football_Federation federation = loadFederationRow(connection);
            Map<String, Province> provinces = loadProvinces(connection, federation);
            Map<String, League> leagues = loadLeagues(connection, federation);
            Map<String, Team> teams = loadTeams(connection, federation, provinces);
            loadTeamLeagues(connection, teams, leagues);
            Map<String, Season> seasons = loadSeasons(connection, leagues);
            loadTrainers(connection, teams);
            Map<String, SoccerPlayer> players = loadPlayers(connection, teams);
            Map<String, Stadium> stadiums = loadStadiums(connection, provinces, teams);
            Map<String, Match> matches = loadMatches(connection, leagues, seasons, stadiums, teams);
            loadGoals(connection, matches, teams, players);
            rebuildReports(seasons);
            return federation;
        } catch (SQLException exception) {
            throw new IllegalStateException("No se pudieron cargar los datos de PostgreSQL.", exception);
        }
    }

    /**
     * Guarda una fotografía coherente del agregado completo dentro de una sola
     * transacción. Esto mantiene intacta la lógica de negocio existente.
     */
    public void saveSnapshot(LeagueDataService dataService) {
        Objects.requireNonNull(dataService);
        try (Connection connection = connectionFactory.openConnection()) {
            connection.setAutoCommit(false);
            try {
                clearTables(connection);
                Football_Federation federation = dataService.getFederation();
                if (hasText(federation.getId()) && hasText(federation.getName())) {
                    insertFederation(connection, federation);
                    insertProvinces(connection, federation);
                    insertLeagues(connection, federation);
                    insertTeams(connection, federation);
                    insertTeamLeagues(connection, federation);
                    insertSeasons(connection, federation);
                    insertTrainers(connection, dataService);
                    insertPlayers(connection, dataService);
                    insertStadiums(connection, dataService);
                    insertMatches(connection, dataService);
                    insertGoals(connection, dataService);
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No se pudieron guardar los cambios en PostgreSQL.", exception);
        }
    }

    private Football_Federation loadFederationRow(Connection connection) throws SQLException {
        Football_Federation federation = new Football_Federation();
        federation.setProvinces(new HashMap<>());
        federation.setTeams(new HashMap<>());
        federation.setLeagues(new HashMap<>());

        String sql = "SELECT id, name FROM football_federation ORDER BY id LIMIT 1";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            if (result.next()) {
                federation.setId(result.getString("id"));
                federation.setName(result.getString("name"));
            }
        }
        return federation;
    }

    private Map<String, Province> loadProvinces(
            Connection connection,
            Football_Federation federation) throws SQLException {
        Map<String, Province> provinces = new LinkedHashMap<>();
        String sql = "SELECT id, name FROM province ORDER BY id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Province province = new Province();
                province.setId_province(result.getString("id"));
                province.setName(result.getString("name"));
                province.setTeams(new HashMap<>());
                province.setStadiums(new HashMap<>());
                provinces.put(province.getId_province(), province);
            }
        }
        federation.setProvinces(new HashMap<>(provinces));
        return provinces;
    }

    private Map<String, League> loadLeagues(
            Connection connection,
            Football_Federation federation) throws SQLException {
        Map<String, League> leagues = new LinkedHashMap<>();
        String sql = "SELECT id, name, league_year FROM league ORDER BY id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                League league = new League();
                league.setID_league(result.getString("id"));
                league.setName(result.getString("name"));
                league.setYear(result.getInt("league_year"));
                league.setTeams(new HashMap<>());
                league.setSeason(new HashMap<>());
                leagues.put(league.getID_league(), league);
            }
        }
        federation.setLeagues(new HashMap<>(leagues));
        return leagues;
    }

    private Map<String, Team> loadTeams(
            Connection connection,
            Football_Federation federation,
            Map<String, Province> provinces) throws SQLException {
        Map<String, Team> teams = new LinkedHashMap<>();
        String sql = "SELECT id, mascot, color, province_id FROM team ORDER BY id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Team team = new Team();
                team.setId_team(result.getString("id"));
                team.setMascot(result.getString("mascot"));
                team.setColor(result.getString("color"));
                team.setPlayers(new HashMap<>());
                team.setLeagues_participated(new HashMap<>());
                team.setLeagues_won(new HashMap<>());
                Province province = provinces.get(result.getString("province_id"));
                team.setProvince(province);
                if (province != null) {
                    province.getTeams().put(team.getId_team(), team);
                }
                teams.put(team.getId_team(), team);
            }
        }
        federation.setTeams(new HashMap<>(teams));
        return teams;
    }

    private void loadTeamLeagues(
            Connection connection,
            Map<String, Team> teams,
            Map<String, League> leagues) throws SQLException {
        String sql = "SELECT team_id, league_id, won FROM team_league ORDER BY team_id, league_id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Team team = teams.get(result.getString("team_id"));
                League league = leagues.get(result.getString("league_id"));
                if (team != null && league != null) {
                    team.getLeagues_participated().put(league.getID_league(), league);
                    league.getTeams().put(team.getId_team(), team);
                    if (result.getBoolean("won")) {
                        team.getLeagues_won().put(league.getID_league(), league);
                    }
                }
            }
        }
    }

    private Map<String, Season> loadSeasons(
            Connection connection,
            Map<String, League> leagues) throws SQLException {
        Map<String, Season> seasons = new LinkedHashMap<>();
        String sql = "SELECT id, league_id, start_date, end_date FROM season ORDER BY id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                League league = leagues.get(result.getString("league_id"));
                if (league != null) {
                    Season season = new Season();
                    season.setId_Season(result.getString("id"));
                    season.setStartDate(result.getDate("start_date").toLocalDate());
                    season.setEndDate(result.getDate("end_date").toLocalDate());
                    season.setMatch(new HashMap<>());
                    league.getSeason().put(season.getId_Season(), season);
                    seasons.put(season.getId_Season(), season);
                }
            }
        }
        return seasons;
    }

    private void loadTrainers(Connection connection, Map<String, Team> teams) throws SQLException {
        String sql = "SELECT id, name, team_id, trainer_number, years_experience FROM trainer ORDER BY id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Team team = teams.get(result.getString("team_id"));
                if (team != null) {
                    Trainer trainer = new Trainer();
                    trainer.setId_Trainer(result.getString("id"));
                    trainer.setID_Member(trainer.getId_Trainer());
                    trainer.setName(result.getString("name"));
                    trainer.setTeam(team);
                    trainer.setNumber(result.getInt("trainer_number"));
                    trainer.setYearsOfExperience(result.getInt("years_experience"));
                    trainer.setLeagues_Won();
                    team.setTrainer(trainer);
                }
            }
        }
    }

    private Map<String, SoccerPlayer> loadPlayers(
            Connection connection,
            Map<String, Team> teams) throws SQLException {
        Map<String, SoccerPlayer> players = new LinkedHashMap<>();
        String sql = """
                SELECT id, name, team_id, shirt_number, age, assists, position,
                       shots_on_goal, passes_completed, interceptions, entries_count,
                       blocks_count, saves_count, goals_conceded
                FROM player
                ORDER BY id
                """;
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Team team = teams.get(result.getString("team_id"));
                if (team != null) {
                    SoccerPlayer player = createPlayerByPosition(result.getString("position"));
                    player.setId_player(result.getString("id"));
                    player.setID_Member(player.getId_player());
                    player.setName(result.getString("name"));
                    player.setTeam(team);
                    player.setNumber(result.getInt("shirt_number"));
                    player.setAge(result.getInt("age"));
                    player.setAssist(result.getInt("assists"));
                    loadPositionStatistics(result, player);
                    player.setPoints();
                    team.getPlayers().put(player.getId_player(), player);
                    players.put(player.getId_player(), player);
                }
            }
        }
        return players;
    }

    private Map<String, Stadium> loadStadiums(
            Connection connection,
            Map<String, Province> provinces,
            Map<String, Team> teams) throws SQLException {
        Map<String, Stadium> stadiums = new LinkedHashMap<>();
        String sql = "SELECT id, name, capacity, province_id, local_team_id FROM stadium ORDER BY id";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Stadium stadium = new Stadium();
                stadium.setId_stadium(result.getString("id"));
                stadium.setName(result.getString("name"));
                stadium.setCapacity(result.getInt("capacity"));
                Province province = provinces.get(result.getString("province_id"));
                stadium.setProvince(province);
                stadium.setLocal_Team(teams.get(result.getString("local_team_id")));
                if (province != null) {
                    province.getStadiums().put(stadium.getId_stadium(), stadium);
                }
                stadiums.put(stadium.getId_stadium(), stadium);
            }
        }
        return stadiums;
    }

    private Map<String, Match> loadMatches(
            Connection connection,
            Map<String, League> leagues,
            Map<String, Season> seasons,
            Map<String, Stadium> stadiums,
            Map<String, Team> teams) throws SQLException {
        Map<String, Match> matches = new LinkedHashMap<>();
        String sql = """
                SELECT id, league_id, season_id, stadium_id, visitor_team_id, match_date, audience
                FROM matches
                ORDER BY id
                """;
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                League league = leagues.get(result.getString("league_id"));
                Season season = seasons.get(result.getString("season_id"));
                Stadium stadium = stadiums.get(result.getString("stadium_id"));
                Team visitor = teams.get(result.getString("visitor_team_id"));
                if (league != null && season != null && stadium != null && visitor != null) {
                    Match match = new Match();
                    match.setId_match(result.getString("id"));
                    match.setLeague(league);
                    match.setSeason(season);
                    match.setStadium(stadium);
                    match.setVisitor_Team(visitor);
                    match.setDate(result.getDate("match_date").toLocalDate());
                    match.setNumber_of_audiene(result.getInt("audience"));
                    match.setGoals(new HashMap<>());
                    season.getMatch().put(match.getId_match(), match);
                    matches.put(match.getId_match(), match);
                }
            }
        }
        return matches;
    }

    private void loadGoals(
            Connection connection,
            Map<String, Match> matches,
            Map<String, Team> teams,
            Map<String, SoccerPlayer> players) throws SQLException {
        String sql = """
                SELECT id, match_id, team_id, player_id, assist_player_id, kind
                FROM goal
                ORDER BY id
                """;
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Match match = matches.get(result.getString("match_id"));
                if (match != null) {
                    Gol goal = new Gol();
                    goal.setId_gol(result.getString("id"));
                    goal.setTeam(teams.get(result.getString("team_id")));
                    goal.setPlayer(players.get(result.getString("player_id")));
                    goal.setAssistPlayer(players.get(result.getString("assist_player_id")));
                    goal.setKind(Kind_of_Goal.valueOf(result.getString("kind")));
                    match.addGol(goal);
                }
            }
        }
    }

    private void rebuildReports(Map<String, Season> seasons) {
        for (Season season : seasons.values()) {
            season.rebuildStandings();
        }
    }

    private void clearTables(Connection connection) throws SQLException {
        String sql = "TRUNCATE TABLE goal, matches, stadium, player, trainer, season, "
                + "team_league, team, league, province, football_federation CASCADE";
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private void insertFederation(Connection connection, Football_Federation federation) throws SQLException {
        String sql = "INSERT INTO football_federation(id, name) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, federation.getId());
            statement.setString(2, federation.getName());
            statement.executeUpdate();
        }
    }

    private void insertProvinces(Connection connection, Football_Federation federation) throws SQLException {
        String sql = "INSERT INTO province(id, name, federation_id) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Province province : safeValues(federation.getProvinces())) {
                statement.setString(1, province.getId_province());
                statement.setString(2, province.getName());
                statement.setString(3, federation.getId());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertLeagues(Connection connection, Football_Federation federation) throws SQLException {
        String sql = "INSERT INTO league(id, name, league_year, federation_id) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (League league : safeValues(federation.getLeagues())) {
                statement.setString(1, league.getID_league());
                statement.setString(2, league.getName());
                statement.setInt(3, league.getYear());
                statement.setString(4, federation.getId());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertTeams(Connection connection, Football_Federation federation) throws SQLException {
        String sql = "INSERT INTO team(id, mascot, color, province_id, federation_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Team team : safeValues(federation.getTeams())) {
                statement.setString(1, team.getId_team());
                statement.setString(2, team.getMascot());
                statement.setString(3, team.getColor());
                setNullableString(statement, 4,
                        team.getProvince() == null ? null : team.getProvince().getId_province());
                statement.setString(5, federation.getId());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertTeamLeagues(Connection connection, Football_Federation federation) throws SQLException {
        String sql = "INSERT INTO team_league(team_id, league_id, won) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Team team : safeValues(federation.getTeams())) {
                Map<String, League> participated = team.getLeagues_participated();
                if (participated != null) {
                    for (League league : participated.values()) {
                        statement.setString(1, team.getId_team());
                        statement.setString(2, league.getID_league());
                        boolean won = team.getLeagues_won() != null
                                && team.getLeagues_won().containsValue(league);
                        statement.setBoolean(3, won);
                        statement.addBatch();
                    }
                }
            }
            statement.executeBatch();
        }
    }

    private void insertSeasons(Connection connection, Football_Federation federation) throws SQLException {
        String sql = """
                INSERT INTO season(id, league_id, start_date, end_date, finished, winner_team_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (League league : safeValues(federation.getLeagues())) {
                for (Season season : safeValues(league.getSeason())) {
                    statement.setString(1, season.getId_Season());
                    statement.setString(2, league.getID_league());
                    statement.setDate(3, Date.valueOf(season.getStartDate()));
                    statement.setDate(4, Date.valueOf(season.getEndDate()));
                    statement.setBoolean(5, season.isFinished());
                    setNullableString(statement, 6,
                            season.getWinnerTeam() == null ? null : season.getWinnerTeam().getId_team());
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
    }

    private void insertTrainers(Connection connection, LeagueDataService dataService) throws SQLException {
        String sql = """
                INSERT INTO trainer(id, name, team_id, trainer_number, years_experience)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object value : dataService.findAll(ManagedEntity.TRAINER)) {
                Trainer trainer = (Trainer) value;
                statement.setString(1, trainer.getId_Trainer());
                statement.setString(2, trainer.getName());
                statement.setString(3, trainer.getTeam().getId_team());
                statement.setInt(4, trainer.getNumber());
                statement.setInt(5, trainer.getYearsOfExperience());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertPlayers(Connection connection, LeagueDataService dataService) throws SQLException {
        String sql = """
                INSERT INTO player(
                    id, name, team_id, shirt_number, age, assists, position,
                    shots_on_goal, passes_completed, interceptions, entries_count,
                    blocks_count, saves_count, goals_conceded)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object value : dataService.findAll(ManagedEntity.PLAYER)) {
                SoccerPlayer player = (SoccerPlayer) value;
                statement.setString(1, player.getId_player());
                statement.setString(2, player.getName());
                statement.setString(3, player.getTeam().getId_team());
                statement.setInt(4, player.getNumber());
                statement.setInt(5, player.getAge());
                statement.setInt(6, player.getAssist());
                statement.setString(7, player.getPosition());
                setPlayerStatistics(statement, player);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertStadiums(Connection connection, LeagueDataService dataService) throws SQLException {
        String sql = "INSERT INTO stadium(id, name, capacity, province_id, local_team_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object value : dataService.findAll(ManagedEntity.STADIUM)) {
                Stadium stadium = (Stadium) value;
                statement.setString(1, stadium.getId_stadium());
                statement.setString(2, stadium.getName());
                statement.setInt(3, stadium.getCapacity());
                setNullableString(statement, 4,
                        stadium.getProvince() == null ? null : stadium.getProvince().getId_province());
                setNullableString(statement, 5,
                        stadium.getLocal_Team() == null ? null : stadium.getLocal_Team().getId_team());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertMatches(Connection connection, LeagueDataService dataService) throws SQLException {
        String sql = """
                INSERT INTO matches(
                    id, league_id, season_id, stadium_id, visitor_team_id, match_date, audience)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object value : dataService.findAll(ManagedEntity.MATCH)) {
                Match match = (Match) value;
                statement.setString(1, match.getId_match());
                statement.setString(2, match.getLeague().getID_league());
                statement.setString(3, match.getSeason().getId_Season());
                statement.setString(4, match.getStadium().getId_stadium());
                statement.setString(5, match.getVisitor_Team().getId_team());
                statement.setDate(6, Date.valueOf(match.getDate()));
                statement.setInt(7, match.getNumber_of_audience());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void insertGoals(Connection connection, LeagueDataService dataService) throws SQLException {
        Map<Gol, Match> ownerByGoal = indexGoalOwners(dataService);
        String sql = """
                INSERT INTO goal(id, match_id, team_id, player_id, assist_player_id, kind)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object value : dataService.findAll(ManagedEntity.GOAL)) {
                Gol goal = (Gol) value;
                Match match = ownerByGoal.get(goal);
                if (match != null) {
                    statement.setString(1, goal.getId_gol());
                    statement.setString(2, match.getId_match());
                    setNullableString(statement, 3,
                            goal.getTeam() == null ? null : goal.getTeam().getId_team());
                    setNullableString(statement, 4,
                            goal.getPlayer() == null ? null : goal.getPlayer().getId_player());
                    setNullableString(statement, 5,
                            goal.getAssistPlayer() == null ? null : goal.getAssistPlayer().getId_player());
                    statement.setString(6, goal.getKind().name());
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
    }

    private Map<Gol, Match> indexGoalOwners(LeagueDataService dataService) {
        Map<Gol, Match> result = new HashMap<>();
        for (Object value : dataService.findAll(ManagedEntity.MATCH)) {
            Match match = (Match) value;
            if (match.getGoals() != null) {
                for (Gol goal : match.getGoals().values()) {
                    result.put(goal, match);
                }
            }
        }
        return result;
    }

    private SoccerPlayer createPlayerByPosition(String position) {
        SoccerPlayer player = switch (position) {
            case "Delantero" -> new Striker();
            case "Mediocampista" -> new Midfielder();
            case "Defensa" -> new Defense();
            case "Portero" -> new GoalKeeper();
            default -> throw new IllegalArgumentException("Posición almacenada no válida: " + position);
        };
        return player;
    }

    private void loadPositionStatistics(ResultSet result, SoccerPlayer player) throws SQLException {
        if (player instanceof Striker striker) {
            striker.setShotsOnGoal(result.getInt("shots_on_goal"));
        } else if (player instanceof Midfielder midfielder) {
            midfielder.setPassesCompleted(result.getInt("passes_completed"));
            midfielder.setInterceptions(result.getInt("interceptions"));
        } else if (player instanceof Defense defense) {
            defense.setEntries(result.getInt("entries_count"));
            defense.setBlocks(result.getInt("blocks_count"));
        } else if (player instanceof GoalKeeper goalkeeper) {
            goalkeeper.setSaves(result.getInt("saves_count"));
            goalkeeper.setGoalsConceded(result.getInt("goals_conceded"));
        }
    }

    private void setPlayerStatistics(PreparedStatement statement, SoccerPlayer player) throws SQLException {
        int shots = 0;
        int passes = 0;
        int interceptions = 0;
        int entries = 0;
        int blocks = 0;
        int saves = 0;
        int conceded = 0;
        if (player instanceof Striker striker) {
            shots = striker.getShotsOnGoal();
        } else if (player instanceof Midfielder midfielder) {
            passes = midfielder.getPassesCompleted();
            interceptions = midfielder.getInterceptions();
        } else if (player instanceof Defense defense) {
            entries = defense.getEntries();
            blocks = defense.getBlocks();
        } else if (player instanceof GoalKeeper goalkeeper) {
            saves = goalkeeper.getSaves();
            conceded = goalkeeper.getGoalsConceded();
        }
        statement.setInt(8, shots);
        statement.setInt(9, passes);
        statement.setInt(10, interceptions);
        statement.setInt(11, entries);
        statement.setInt(12, blocks);
        statement.setInt(13, saves);
        statement.setInt(14, conceded);
    }

    private void setNullableString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            original.addSuppressed(rollbackException);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private <T> List<T> safeValues(Map<String, T> map) {
        List<T> values = new ArrayList<>();
        if (map != null) {
            values.addAll(map.values());
        }
        return values;
    }
}
