package project.bd.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import project.bd.bot.FormField;
import project.bd.bot.ManagedEntity;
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

/** CRUD en memoria sobre el modelo actual de la liga. */
public class InMemoryLeagueDataService implements LeagueDataService {

    private final Football_Federation federation;

    public InMemoryLeagueDataService(Football_Federation federation) {
        this.federation = Objects.requireNonNull(federation, "La federación no puede ser null.");
        initializeCollections();
    }

    @Override
    public Football_Federation getFederation() {
        return federation;
    }

    @Override
    public synchronized List<Object> findAll(ManagedEntity entity) {
        List<Object> records = new ArrayList<>();
        switch (entity) {
            case FEDERATION -> records.add(federation);
            case PROVINCE -> records.addAll(federation.getProvinces().values());
            case STADIUM -> collectStadiums(records);
            case LEAGUE -> records.addAll(federation.getLeagues().values());
            case SEASON -> collectSeasons(records);
            case TEAM -> records.addAll(federation.getTeams().values());
            case TRAINER -> collectTrainers(records);
            case PLAYER -> collectPlayers(records);
            case MATCH -> collectMatches(records);
            case GOAL -> collectGoals(records);
        }
        records.removeIf(Objects::isNull);
        records.sort(Comparator.comparing(value -> label(entity, value), String.CASE_INSENSITIVE_ORDER));
        return records;
    }

    @Override
    public synchronized List<Object> search(ManagedEntity entity, String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Object> result = new ArrayList<>();
        for (Object record : findAll(entity)) {
            String searchable = label(entity, record) + " " + details(entity, record);
            if (normalized.isBlank() || "*".equals(normalized)
                    || searchable.toLowerCase(Locale.ROOT).contains(normalized)) {
                result.add(record);
            }
        }
        return result;
    }

    @Override
    public synchronized List<Object> relationOptions(
            FormField field,
            Map<String, Object> formValues,
            Object recordBeingEdited) {

        List<Object> options = new ArrayList<>(findAll(field.relationType()));
        String key = field.key();

        if ("season".equals(key)) {
            League league = valueAs(formValues.get("league"), League.class);
            if (league == null && recordBeingEdited instanceof Match match) {
                league = match.getLeague();
            }
            League selectedLeague = league;
            options.removeIf(value -> !(value instanceof Season season)
                    || findLeagueOfSeason(season) != selectedLeague);
        } else if ("visitorTeam".equals(key)) {
            League league = valueAs(formValues.get("league"), League.class);
            Stadium stadium = valueAs(formValues.get("stadium"), Stadium.class);
            if (recordBeingEdited instanceof Match match) {
                if (league == null) {
                    league = match.getLeague();
                }
                if (stadium == null) {
                    stadium = match.getStadium();
                }
            }
            Team localTeam = stadium == null ? null : stadium.getLocal_Team();
            League selectedLeague = league;
            options.removeIf(value -> !(value instanceof Team team)
                    || team == localTeam
                    || selectedLeague != null && !containsTeam(selectedLeague, team));
        } else if ("localTeam".equals(key)) {
            Province province = valueAs(formValues.get("province"), Province.class);
            if (province == null && recordBeingEdited instanceof Stadium stadium) {
                province = stadium.getProvince();
            }
            Province selectedProvince = province;
            options.removeIf(value -> !(value instanceof Team team)
                    || selectedProvince != null && team.getProvince() != selectedProvince);
        } else if ("team".equals(key) && field.relationType() == ManagedEntity.TEAM) {
            Match match = valueAs(formValues.get("match"), Match.class);
            if (match == null && recordBeingEdited instanceof Gol goal) {
                match = findMatchOfGoal(goal);
            }
            if (match != null) {
                Match selectedMatch = match;
                options.removeIf(value -> value != selectedMatch.getLocalTeam()
                        && value != selectedMatch.getVisitor_Team());
            }
        } else if ("player".equals(key) || "assist".equals(key)) {
            Team team = valueAs(formValues.get("team"), Team.class);
            SoccerPlayer scorer = valueAs(formValues.get("player"), SoccerPlayer.class);
            if (recordBeingEdited instanceof Gol goal) {
                if (team == null) {
                    team = goal.getTeam();
                }
                if (scorer == null) {
                    scorer = goal.getPlayer();
                }
            }
            Team selectedTeam = team;
            SoccerPlayer selectedScorer = scorer;
            boolean selectingAssist = "assist".equals(key);
            options.removeIf(value -> !(value instanceof SoccerPlayer player)
                    || player.getTeam() != selectedTeam
                    || selectingAssist && player == selectedScorer);
        } else if ("stadium".equals(key)) {
            League league = valueAs(formValues.get("league"), League.class);
            if (league == null && recordBeingEdited instanceof Match match) {
                league = match.getLeague();
            }
            League selectedLeague = league;
            options.removeIf(value -> !(value instanceof Stadium stadium)
                    || stadium.getLocal_Team() == null
                    || selectedLeague != null && !containsTeam(selectedLeague, stadium.getLocal_Team()));
        }
        return options;
    }

    @Override
    public String label(ManagedEntity entity, Object record) {
        String result;
        switch (entity) {
            case FEDERATION -> {
                Football_Federation value = (Football_Federation) record;
                result = safe(value.getName(), "Federación") + " [" + safe(value.getId(), "sin ID") + "]";
            }
            case PROVINCE -> {
                Province value = (Province) record;
                result = safe(value.getName(), "Provincia") + " [" + safe(value.getId_province(), "sin ID") + "]";
            }
            case STADIUM -> {
                Stadium value = (Stadium) record;
                result = safe(value.getName(), "Estadio") + " [" + safe(value.getId_stadium(), "sin ID") + "]";
            }
            case LEAGUE -> {
                League value = (League) record;
                result = safe(value.getName(), "Liga") + " [" + safe(value.getID_league(), "sin ID") + "]";
            }
            case SEASON -> {
                Season value = (Season) record;
                result = safe(value.getId_Season(), "Temporada") + " · " + value.getStartDate() + " a " + value.getEndDate();
            }
            case TEAM -> {
                Team value = (Team) record;
                result = safe(value.getMascot(), "Equipo") + " [" + safe(value.getId_team(), "sin ID") + "]";
            }
            case TRAINER -> {
                Trainer value = (Trainer) record;
                result = safe(value.getName(), "Entrenador") + " [" + safe(value.getId_Trainer(), "sin ID") + "]";
            }
            case PLAYER -> {
                SoccerPlayer value = (SoccerPlayer) record;
                result = safe(value.getName(), "Jugador") + " · " + value.getPosition()
                        + " [" + safe(value.getId_player(), "sin ID") + "]";
            }
            case MATCH -> {
                Match value = (Match) record;
                result = safe(value.getId_match(), "Partido") + " · " + value.getSummary();
            }
            case GOAL -> {
                Gol value = (Gol) record;
                result = safe(value.getId_gol(), "Gol") + " · "
                        + safe(value.getPlayer() == null ? null : value.getPlayer().getName(), "Jugador desconocido");
            }
            default -> result = "Registro";
        }
        return result;
    }

    @Override
    public String details(ManagedEntity entity, Object record) {
        String result;
        switch (entity) {
            case FEDERATION -> result = federationDetails((Football_Federation) record);
            case PROVINCE -> result = provinceDetails((Province) record);
            case STADIUM -> result = stadiumDetails((Stadium) record);
            case LEAGUE -> result = leagueDetails((League) record);
            case SEASON -> result = seasonDetails((Season) record);
            case TEAM -> result = teamDetails((Team) record);
            case TRAINER -> result = trainerDetails((Trainer) record);
            case PLAYER -> result = playerDetails((SoccerPlayer) record);
            case MATCH -> result = matchDetails((Match) record);
            case GOAL -> result = goalDetails((Gol) record);
            default -> result = "Sin información.";
        }
        return result;
    }

    @Override
    public synchronized OperationResult create(ManagedEntity entity, Map<String, Object> values) {
        OperationResult result;
        try {
            result = switch (entity) {
                case FEDERATION -> createFederation(values);
                case PROVINCE -> createProvince(values);
                case STADIUM -> createStadium(values);
                case LEAGUE -> createLeague(values);
                case SEASON -> createSeason(values);
                case TEAM -> createTeam(values);
                case TRAINER -> createTrainer(values);
                case PLAYER -> createPlayer(values);
                case MATCH -> createMatch(values);
                case GOAL -> createGoal(values);
            };
        } catch (RuntimeException exception) {
            result = OperationResult.error(exception.getMessage() == null
                    ? "No se pudo crear el registro."
                    : exception.getMessage());
        }
        return result;
    }

    @Override
    public synchronized OperationResult update(
            ManagedEntity entity,
            Object record,
            String fieldKey,
            Object value) {

        OperationResult result;
        try {
            result = switch (entity) {
                case FEDERATION -> updateFederation((Football_Federation) record, fieldKey, value);
                case PROVINCE -> updateProvince((Province) record, fieldKey, value);
                case STADIUM -> updateStadium((Stadium) record, fieldKey, value);
                case LEAGUE -> updateLeague((League) record, fieldKey, value);
                case SEASON -> updateSeason((Season) record, fieldKey, value);
                case TEAM -> updateTeam((Team) record, fieldKey, value);
                case TRAINER -> updateTrainer((Trainer) record, fieldKey, value);
                case PLAYER -> updatePlayer((SoccerPlayer) record, fieldKey, value);
                case MATCH -> updateMatch((Match) record, fieldKey, value);
                case GOAL -> updateGoal((Gol) record, fieldKey, value);
            };
        } catch (RuntimeException exception) {
            result = OperationResult.error(exception.getMessage() == null
                    ? "No se pudo modificar el registro."
                    : exception.getMessage());
        }
        return result;
    }

    @Override
    public synchronized OperationResult delete(ManagedEntity entity, Object record) {
        OperationResult result;
        try {
            switch (entity) {
                case FEDERATION -> deleteFederation();
                case PROVINCE -> deleteProvince((Province) record);
                case STADIUM -> deleteStadium((Stadium) record);
                case LEAGUE -> deleteLeague((League) record);
                case SEASON -> deleteSeason((Season) record);
                case TEAM -> deleteTeam((Team) record);
                case TRAINER -> deleteTrainer((Trainer) record);
                case PLAYER -> deletePlayer((SoccerPlayer) record);
                case MATCH -> deleteMatch((Match) record);
                case GOAL -> deleteGoal((Gol) record);
            }
            result = OperationResult.ok("Registro eliminado correctamente.", null);
        } catch (RuntimeException exception) {
            result = OperationResult.error(exception.getMessage() == null
                    ? "No se pudo eliminar el registro."
                    : exception.getMessage());
        }
        return result;
    }

    private OperationResult createFederation(Map<String, Object> values) {
        String id = text(values, "id");
        String name = text(values, "name");
        if (hasText(federation.getId()) || hasText(federation.getName())) {
            throw new IllegalStateException("Ya existe una federación. Usa Modificar para cambiar sus datos.");
        }
        federation.setId(id);
        federation.setName(name);
        initializeCollections();
        return OperationResult.ok("Federación agregada correctamente.", federation);
    }

    private OperationResult createProvince(Map<String, Object> values) {
        String id = text(values, "id");
        ensureUnique(federation.getProvinces(), id, "provincia");
        Province province = new Province();
        province.setId_province(id);
        province.setName(text(values, "name"));
        province.setStadiums(new HashMap<>());
        province.setTeams(new HashMap<>());
        federation.getProvinces().put(id, province);
        return OperationResult.ok("Provincia agregada correctamente.", province);
    }

    private OperationResult createStadium(Map<String, Object> values) {
        String id = text(values, "id");
        if (findStadiumById(id) != null) {
            throw new IllegalArgumentException("Ya existe un estadio con ese ID.");
        }
        Province province = required(values, "province", Province.class);
        Team localTeam = required(values, "localTeam", Team.class);
        if (localTeam.getProvince() != province) {
            throw new IllegalArgumentException("El equipo local debe pertenecer a la provincia del estadio.");
        }
        Stadium stadium = new Stadium();
        stadium.setId_stadium(id);
        stadium.setName(text(values, "name"));
        stadium.setCapacity(nonNegativeInteger(values, "capacity"));
        stadium.setProvince(province);
        stadium.setLocal_Team(localTeam);
        ensureProvinceCollections(province);
        province.getStadiums().put(id, stadium);
        return OperationResult.ok("Estadio agregado correctamente.", stadium);
    }

    private OperationResult createLeague(Map<String, Object> values) {
        String id = text(values, "id");
        ensureUnique(federation.getLeagues(), id, "liga");
        League league = new League();
        league.setID_league(id);
        league.setName(text(values, "name"));
        league.setYear(nonNegativeInteger(values, "year"));
        league.setTeams(new HashMap<>());
        league.setSeason(new HashMap<>());
        federation.getLeagues().put(id, league);
        return OperationResult.ok("Liga agregada correctamente.", league);
    }

    private OperationResult createSeason(Map<String, Object> values) {
        String id = text(values, "id");
        League league = required(values, "league", League.class);
        ensureLeagueCollections(league);
        if (findSeasonById(id) != null) {
            throw new IllegalArgumentException("Ya existe una temporada con ese ID.");
        }
        LocalDate startDate = required(values, "startDate", LocalDate.class);
        LocalDate endDate = required(values, "endDate", LocalDate.class);
        Season season = new Season();
        season.setId_Season(id);
        season.setStartDate(startDate);
        season.setEndDate(endDate);
        season.setMatch(new HashMap<>());
        league.getSeason().put(id, season);
        return OperationResult.ok("Temporada agregada correctamente.", season);
    }

    private OperationResult createTeam(Map<String, Object> values) {
        String id = text(values, "id");
        ensureUnique(federation.getTeams(), id, "equipo");
        Province province = required(values, "province", Province.class);
        League league = required(values, "league", League.class);
        Team team = new Team();
        team.setId_team(id);
        team.setMascot(text(values, "mascot"));
        team.setColor(text(values, "color"));
        team.setProvince(province);
        team.setPlayers(new HashMap<>());
        team.setLeagues_participated(new HashMap<>());
        team.setLeagues_won(new HashMap<>());
        federation.getTeams().put(id, team);
        ensureProvinceCollections(province);
        province.getTeams().put(id, team);
        ensureLeagueCollections(league);
        league.getTeams().put(id, team);
        team.getLeagues_participated().put(league.getID_league(), league);
        return OperationResult.ok("Equipo agregado correctamente.", team);
    }

    private OperationResult createTrainer(Map<String, Object> values) {
        Team team = required(values, "team", Team.class);
        if (team.getTrainer() != null) {
            throw new IllegalStateException("Ese equipo ya tiene entrenador. Modifícalo o elimínalo primero.");
        }
        String id = text(values, "id");
        if (findTrainerById(id) != null) {
            throw new IllegalArgumentException("Ya existe un entrenador con ese ID.");
        }
        Trainer trainer = new Trainer();
        trainer.setId_Trainer(id);
        trainer.setID_Member(id);
        trainer.setName(text(values, "name"));
        trainer.setTeam(team);
        trainer.setNumber(nonNegativeInteger(values, "number"));
        trainer.setYearsOfExperience(nonNegativeInteger(values, "experience"));
        trainer.setLeagues_Won();
        team.setTrainer(trainer);
        return OperationResult.ok("Entrenador agregado correctamente.", trainer);
    }

    private OperationResult createPlayer(Map<String, Object> values) {
        Team team = required(values, "team", Team.class);
        ensureTeamCollections(team);
        String id = text(values, "id");
        if (findPlayerById(id) != null) {
            throw new IllegalArgumentException("Ya existe un jugador con ese ID.");
        }
        SoccerPlayer player = buildPlayer(values, null);
        configureCommonPlayer(player, values, team, id);
        configurePositionStats(player, values);
        player.setPoints();
        team.getPlayers().put(id, player);
        return OperationResult.ok("Jugador agregado correctamente.", player);
    }

    private OperationResult createMatch(Map<String, Object> values) {
        String id = text(values, "id");
        if (findMatchById(id) != null) {
            throw new IllegalArgumentException("Ya existe un partido con ese ID.");
        }
        League league = required(values, "league", League.class);
        Season season = required(values, "season", Season.class);
        Stadium stadium = required(values, "stadium", Stadium.class);
        Team visitor = required(values, "visitorTeam", Team.class);
        validateMatchRelations(league, season, stadium, visitor);
        Match match = new Match();
        match.setId_match(id);
        match.setLeague(league);
        match.setSeason(season);
        match.setStadium(stadium);
        match.setVisitor_Team(visitor);
        match.setDate(required(values, "date", LocalDate.class));
        match.setNumber_of_audiene(nonNegativeInteger(values, "audience"));
        match.setGoals(new HashMap<>());
        match.calculateResult();
        season.registerMatch(match);
        rebuildSeason(season);
        return OperationResult.ok(
                "Partido agregado como 0-0. Registra sus goles desde Administración → Goles.",
                match);
    }

    private OperationResult createGoal(Map<String, Object> values) {
        String id = text(values, "id");
        if (findGoalById(id) != null) {
            throw new IllegalArgumentException("Ya existe un gol con ese ID.");
        }
        Match match = required(values, "match", Match.class);
        ensureMatchGoals(match);
        Team team = required(values, "team", Team.class);
        SoccerPlayer player = required(values, "player", SoccerPlayer.class);
        SoccerPlayer assist = valueAs(values.get("assist"), SoccerPlayer.class);
        validateGoalRelations(match, team, player, assist);
        Gol goal = new Gol();
        goal.setId_gol(id);
        goal.setTeam(team);
        goal.setPlayer(player);
        goal.setAssistPlayer(assist);
        goal.setKind(parseGoalKind(text(values, "kind")));
        match.addGol(goal);
        refreshMatchAndSeason(match);
        return OperationResult.ok("Gol agregado y tabla de posiciones recalculada.", goal);
    }

    private OperationResult updateFederation(Football_Federation value, String key, Object newValue) {
        if ("id".equals(key)) {
            value.setId(asText(newValue));
        } else if ("name".equals(key)) {
            value.setName(asText(newValue));
        } else {
            throw unknownField();
        }
        return OperationResult.ok("Federación modificada correctamente.", value);
    }

    private OperationResult updateProvince(Province province, String key, Object newValue) {
        if ("id".equals(key)) {
            String newId = asText(newValue);
            remapKey(federation.getProvinces(), province.getId_province(), newId, province, "provincia");
            province.setId_province(newId);
        } else if ("name".equals(key)) {
            province.setName(asText(newValue));
        } else {
            throw unknownField();
        }
        return OperationResult.ok("Provincia modificada correctamente.", province);
    }

    private OperationResult updateStadium(Stadium stadium, String key, Object newValue) {
        if ("id".equals(key)) {
            String newId = asText(newValue);
            Stadium existing = findStadiumById(newId);
            if (existing != null && existing != stadium) {
                throw new IllegalArgumentException("Ya existe un estadio con ese ID.");
            }
            Province province = stadium.getProvince();
            ensureProvinceCollections(province);
            remapKey(province.getStadiums(), stadium.getId_stadium(), newId, stadium, "estadio");
            stadium.setId_stadium(newId);
        } else if ("name".equals(key)) {
            stadium.setName(asText(newValue));
        } else if ("capacity".equals(key)) {
            int capacity = asNonNegativeInteger(newValue);
            validateStadiumCapacity(stadium, capacity);
            stadium.setCapacity(capacity);
        } else if ("province".equals(key)) {
            Province oldProvince = stadium.getProvince();
            Province newProvince = cast(newValue, Province.class);
            if (stadium.getLocal_Team() != null && stadium.getLocal_Team().getProvince() != newProvince) {
                throw new IllegalArgumentException("La provincia debe coincidir con la del equipo local.");
            }
            ensureProvinceCollections(newProvince);
            if (oldProvince != null && oldProvince.getStadiums() != null) {
                oldProvince.getStadiums().remove(stadium.getId_stadium());
            }
            newProvince.getStadiums().put(stadium.getId_stadium(), stadium);
            stadium.setProvince(newProvince);
        } else if ("localTeam".equals(key)) {
            Team localTeam = cast(newValue, Team.class);
            if (localTeam.getProvince() != stadium.getProvince()) {
                throw new IllegalArgumentException("El equipo local debe pertenecer a la provincia del estadio.");
            }
            ensureTeamIsNotVisitorInStadiumMatches(stadium, localTeam);
            ensureTeamBelongsToStadiumMatchLeagues(stadium, localTeam);
            for (Match match : matchesAtStadium(stadium)) {
                validateExistingGoalsForTeams(match, localTeam, match.getVisitor_Team());
            }
            stadium.setLocal_Team(localTeam);
            for (Match match : matchesAtStadium(stadium)) {
                match.setStadium(stadium);
                refreshMatchAndSeason(match);
            }
        } else {
            throw unknownField();
        }
        return OperationResult.ok("Estadio modificado correctamente.", stadium);
    }

    private OperationResult updateLeague(League league, String key, Object newValue) {
        if ("id".equals(key)) {
            String oldId = league.getID_league();
            String newId = asText(newValue);
            remapKey(federation.getLeagues(), oldId, newId, league, "liga");
            league.setID_league(newId);
            for (Team team : federation.getTeams().values()) {
                if (team.getLeagues_participated() != null && team.getLeagues_participated().remove(oldId) != null) {
                    team.getLeagues_participated().put(newId, league);
                }
                if (team.getLeagues_won() != null && team.getLeagues_won().remove(oldId) != null) {
                    team.getLeagues_won().put(newId, league);
                }
            }
        } else if ("name".equals(key)) {
            league.setName(asText(newValue));
        } else if ("year".equals(key)) {
            league.setYear(asNonNegativeInteger(newValue));
        } else {
            throw unknownField();
        }
        return OperationResult.ok("Liga modificada correctamente.", league);
    }

    private OperationResult updateSeason(Season season, String key, Object newValue) {
        League oldLeague = findLeagueOfSeason(season);
        if ("id".equals(key)) {
            String newId = asText(newValue);
            Season existing = findSeasonById(newId);
            if (existing != null && existing != season) {
                throw new IllegalArgumentException("Ya existe una temporada con ese ID.");
            }
            ensureLeagueCollections(oldLeague);
            remapKey(oldLeague.getSeason(), season.getId_Season(), newId, season, "temporada");
            season.setId_Season(newId);
        } else if ("startDate".equals(key)) {
            LocalDate date = cast(newValue, LocalDate.class);
            validateSeasonRange(date, season.getEndDate(), season);
            season.setStartDate(date);
        } else if ("endDate".equals(key)) {
            LocalDate date = cast(newValue, LocalDate.class);
            validateSeasonRange(season.getStartDate(), date, season);
            season.setEndDate(date);
        } else if ("league".equals(key)) {
            League newLeague = cast(newValue, League.class);
            ensureLeagueCollections(newLeague);
            if (oldLeague != newLeague) {
                oldLeague.getSeason().remove(season.getId_Season());
                ensureUnique(newLeague.getSeason(), season.getId_Season(), "temporada");
                newLeague.getSeason().put(season.getId_Season(), season);
                for (Match match : safeMatches(season)) {
                    match.setLeague(newLeague);
                }
            }
        } else {
            throw unknownField();
        }
        return OperationResult.ok("Temporada modificada correctamente.", season);
    }

    private OperationResult updateTeam(Team team, String key, Object newValue) {
        if ("id".equals(key)) {
            updateTeamId(team, asText(newValue));
        } else if ("mascot".equals(key)) {
            team.setMascot(asText(newValue));
        } else if ("color".equals(key)) {
            team.setColor(asText(newValue));
        } else if ("province".equals(key)) {
            moveTeamToProvince(team, cast(newValue, Province.class));
        } else if ("league".equals(key)) {
            moveTeamToLeague(team, cast(newValue, League.class));
        } else {
            throw unknownField();
        }
        return OperationResult.ok("Equipo modificado correctamente.", team);
    }

    private OperationResult updateTrainer(Trainer trainer, String key, Object newValue) {
        if ("id".equals(key)) {
            String id = asText(newValue);
            Trainer existing = findTrainerById(id);
            if (existing != null && existing != trainer) {
                throw new IllegalArgumentException("Ya existe un entrenador con ese ID.");
            }
            trainer.setId_Trainer(id);
            trainer.setID_Member(id);
        } else if ("name".equals(key)) {
            trainer.setName(asText(newValue));
        } else if ("team".equals(key)) {
            Team oldTeam = trainer.getTeam();
            Team newTeam = cast(newValue, Team.class);
            if (newTeam.getTrainer() != null && newTeam.getTrainer() != trainer) {
                throw new IllegalStateException("El equipo seleccionado ya tiene entrenador.");
            }
            if (oldTeam != null) {
                oldTeam.setTrainer(null);
            }
            newTeam.setTrainer(trainer);
            trainer.setTeam(newTeam);
        } else if ("number".equals(key)) {
            trainer.setNumber(asNonNegativeInteger(newValue));
        } else if ("experience".equals(key)) {
            trainer.setYearsOfExperience(asNonNegativeInteger(newValue));
        } else {
            throw unknownField();
        }
        trainer.setLeagues_Won();
        return OperationResult.ok("Entrenador modificado correctamente.", trainer);
    }

    private OperationResult updatePlayer(SoccerPlayer player, String key, Object newValue) {
        SoccerPlayer resultingPlayer = player;
        if ("id".equals(key)) {
            updatePlayerId(player, asText(newValue));
        } else if ("name".equals(key)) {
            player.setName(asText(newValue));
        } else if ("team".equals(key)) {
            movePlayerToTeam(player, cast(newValue, Team.class));
        } else if ("number".equals(key)) {
            player.setNumber(asNonNegativeInteger(newValue));
        } else if ("age".equals(key)) {
            player.setAge(asNonNegativeInteger(newValue));
        } else if ("assists".equals(key)) {
            player.setAssist(asNonNegativeInteger(newValue));
        } else if ("position".equals(key)) {
            resultingPlayer = changePlayerPosition(player, asText(newValue));
        } else {
            updatePositionStatistic(player, key, newValue);
        }
        resultingPlayer.setPoints();
        return OperationResult.ok("Jugador modificado correctamente.", resultingPlayer);
    }

    private OperationResult updateMatch(Match match, String key, Object newValue) {
        Season oldSeason = match.getSeason();
        League league = match.getLeague();
        Season season = match.getSeason();
        Stadium stadium = match.getStadium();
        Team visitor = match.getVisitor_Team();
        LocalDate date = match.getDate();
        int audience = match.getNumber_of_audience();

        if ("id".equals(key)) {
            String newId = asText(newValue);
            Match existing = findMatchById(newId);
            if (existing != null && existing != match) {
                throw new IllegalArgumentException("Ya existe un partido con ese ID.");
            }
            ensureUniqueExcept(oldSeason.getMatch(), newId, match, "partido");
            oldSeason.getMatch().remove(match.getId_match());
            match.setId_match(newId);
            oldSeason.getMatch().put(newId, match);
        } else {
            if ("league".equals(key)) {
                league = cast(newValue, League.class);
            } else if ("season".equals(key)) {
                season = cast(newValue, Season.class);
                League owner = findLeagueOfSeason(season);
                if (owner != null) {
                    league = owner;
                }
            } else if ("stadium".equals(key)) {
                stadium = cast(newValue, Stadium.class);
            } else if ("visitorTeam".equals(key)) {
                visitor = cast(newValue, Team.class);
            } else if ("date".equals(key)) {
                date = cast(newValue, LocalDate.class);
            } else if ("audience".equals(key)) {
                audience = asNonNegativeInteger(newValue);
            } else {
                throw unknownField();
            }
            validateMatchRelations(league, season, stadium, visitor);
            validateExistingGoalsForTeams(match, stadium.getLocal_Team(), visitor);
            validateDateInSeason(date, season);
            if (audience > stadium.getCapacity()) {
                throw new IllegalArgumentException("La audiencia supera la capacidad del estadio.");
            }
            if (oldSeason != season) {
                oldSeason.getMatch().remove(match.getId_match());
            }
            match.setLeague(league);
            match.setSeason(season);
            match.setStadium(stadium);
            match.setVisitor_Team(visitor);
            match.setDate(date);
            match.setNumber_of_audiene(audience);
            ensureSeasonMatches(season);
            season.getMatch().put(match.getId_match(), match);
            refreshMatchAndSeason(match);
            if (oldSeason != season) {
                rebuildSeason(oldSeason);
            }
        }
        return OperationResult.ok("Partido modificado y reportes recalculados.", match);
    }

    private OperationResult updateGoal(Gol goal, String key, Object newValue) {
        Match oldMatch = findMatchOfGoal(goal);
        if (oldMatch == null) {
            throw new IllegalStateException("No se encontró el partido al que pertenece el gol.");
        }

        ensureMatchGoals(oldMatch);
        Match newMatch = oldMatch;
        String newId = goal.getId_gol();
        Team newTeam = goal.getTeam();
        SoccerPlayer newPlayer = goal.getPlayer();
        SoccerPlayer newAssist = goal.getAssistPlayer();
        Kind_of_Goal newKind = goal.getKind();

        if ("id".equals(key)) {
            newId = asText(newValue);
            Gol existing = findGoalById(newId);
            if (existing != null && existing != goal) {
                throw new IllegalArgumentException("Ya existe un gol con ese ID.");
            }
            ensureUniqueExcept(oldMatch.getGoals(), newId, goal, "gol");
        } else if ("match".equals(key)) {
            newMatch = cast(newValue, Match.class);
            ensureMatchGoals(newMatch);
            ensureUniqueExcept(newMatch.getGoals(), newId, goal, "gol");
        } else if ("team".equals(key)) {
            newTeam = cast(newValue, Team.class);
        } else if ("player".equals(key)) {
            newPlayer = cast(newValue, SoccerPlayer.class);
        } else if ("assist".equals(key)) {
            newAssist = valueAs(newValue, SoccerPlayer.class);
        } else if ("kind".equals(key)) {
            newKind = parseGoalKind(asText(newValue));
        } else {
            throw unknownField();
        }

        ensureMatchGoals(newMatch);
        validateGoalRelations(newMatch, newTeam, newPlayer, newAssist);

        if (oldMatch != newMatch || !Objects.equals(goal.getId_gol(), newId)) {
            oldMatch.getGoals().remove(goal.getId_gol());
        }
        goal.setId_gol(newId);
        goal.setTeam(newTeam);
        goal.setPlayer(newPlayer);
        goal.setAssistPlayer(newAssist);
        goal.setKind(newKind);
        newMatch.addGol(goal);

        refreshMatchAndSeason(oldMatch);
        if (newMatch != oldMatch) {
            refreshMatchAndSeason(newMatch);
        }
        return OperationResult.ok("Gol modificado y reportes recalculados.", goal);
    }

    private void deleteFederation() {
        federation.setId(null);
        federation.setName(null);
        federation.setProvinces(new HashMap<>());
        federation.setTeams(new HashMap<>());
        federation.setLeagues(new HashMap<>());
    }

    private void deleteProvince(Province province) {
        for (Stadium stadium : new ArrayList<>(safeValues(province.getStadiums()))) {
            deleteStadium(stadium);
        }
        for (Team team : new ArrayList<>(safeValues(province.getTeams()))) {
            deleteTeam(team);
        }
        federation.getProvinces().remove(province.getId_province());
    }

    private void deleteStadium(Stadium stadium) {
        for (Match match : new ArrayList<>(matchesAtStadium(stadium))) {
            deleteMatch(match);
        }
        for (Province province : federation.getProvinces().values()) {
            if (province.getStadiums() != null) {
                province.getStadiums().values().removeIf(value -> value == stadium);
            }
        }
    }

    private void deleteLeague(League league) {
        for (Season season : new ArrayList<>(safeValues(league.getSeason()))) {
            deleteSeason(season);
        }
        for (Team team : federation.getTeams().values()) {
            if (team.getLeagues_participated() != null) {
                team.getLeagues_participated().values().removeIf(value -> value == league);
            }
            if (team.getLeagues_won() != null) {
                team.getLeagues_won().values().removeIf(value -> value == league);
            }
        }
        federation.getLeagues().values().removeIf(value -> value == league);
    }

    private void deleteSeason(Season season) {
        League league = findLeagueOfSeason(season);
        if (league != null && league.getSeason() != null) {
            league.getSeason().values().removeIf(value -> value == season);
        }
    }

    private void deleteTeam(Team team) {
        for (Match match : new ArrayList<>(findMatchesByTeam(team))) {
            deleteMatch(match);
        }
        for (Stadium stadium : findAllTyped(ManagedEntity.STADIUM, Stadium.class)) {
            if (stadium.getLocal_Team() == team) {
                stadium.setLocal_Team(null);
            }
        }
        federation.getTeams().values().removeIf(value -> value == team);
        for (Province province : federation.getProvinces().values()) {
            if (province.getTeams() != null) {
                province.getTeams().values().removeIf(value -> value == team);
            }
        }
        for (League league : federation.getLeagues().values()) {
            if (league.getTeams() != null) {
                league.getTeams().values().removeIf(value -> value == team);
            }
        }
    }

    private void deleteTrainer(Trainer trainer) {
        Team team = trainer.getTeam();
        if (team != null && team.getTrainer() == trainer) {
            team.setTrainer(null);
        }
    }

    private void deletePlayer(SoccerPlayer player) {
        Team team = player.getTeam();
        if (team != null && team.getPlayers() != null) {
            team.getPlayers().values().removeIf(value -> value == player);
        }
        for (Gol goal : findAllTyped(ManagedEntity.GOAL, Gol.class)) {
            if (goal.getPlayer() == player) {
                goal.setPlayer(null);
            }
            if (goal.getAssistPlayer() == player) {
                goal.setAssistPlayer(null);
            }
        }
    }

    private void deleteMatch(Match match) {
        Season season = match.getSeason();
        if (season != null && season.getMatch() != null) {
            season.getMatch().values().removeIf(value -> value == match);
            rebuildSeason(season);
        }
    }

    private void deleteGoal(Gol goal) {
        Match match = findMatchOfGoal(goal);
        if (match != null && match.getGoals() != null) {
            match.getGoals().values().removeIf(value -> value == goal);
            refreshMatchAndSeason(match);
        }
    }

    private void initializeCollections() {
        if (federation.getProvinces() == null) {
            federation.setProvinces(new HashMap<>());
        }
        if (federation.getTeams() == null) {
            federation.setTeams(new HashMap<>());
        }
        if (federation.getLeagues() == null) {
            federation.setLeagues(new HashMap<>());
        }
        for (Province province : federation.getProvinces().values()) {
            ensureProvinceCollections(province);
        }
        for (League league : federation.getLeagues().values()) {
            ensureLeagueCollections(league);
        }
        for (Team team : federation.getTeams().values()) {
            ensureTeamCollections(team);
        }
        for (Season season : findAllTyped(ManagedEntity.SEASON, Season.class)) {
            ensureSeasonMatches(season);
            rebuildSeason(season);
        }
    }

    private void collectStadiums(List<Object> target) {
        Set<Stadium> unique = new LinkedHashSet<>();
        for (Province province : federation.getProvinces().values()) {
            if (province != null && province.getStadiums() != null) {
                unique.addAll(province.getStadiums().values());
            }
        }
        for (Match match : findAllTyped(ManagedEntity.MATCH, Match.class)) {
            if (match.getStadium() != null) {
                unique.add(match.getStadium());
            }
        }
        target.addAll(unique);
    }

    private void collectSeasons(List<Object> target) {
        for (League league : federation.getLeagues().values()) {
            if (league != null && league.getSeason() != null) {
                target.addAll(league.getSeason().values());
            }
        }
    }

    private void collectTrainers(List<Object> target) {
        for (Team team : federation.getTeams().values()) {
            if (team != null && team.getTrainer() != null) {
                target.add(team.getTrainer());
            }
        }
    }

    private void collectPlayers(List<Object> target) {
        for (Team team : federation.getTeams().values()) {
            if (team != null && team.getPlayers() != null) {
                target.addAll(team.getPlayers().values());
            }
        }
    }

    private void collectMatches(List<Object> target) {
        for (League league : federation.getLeagues().values()) {
            if (league != null && league.getSeason() != null) {
                for (Season season : league.getSeason().values()) {
                    if (season != null && season.getMatch() != null) {
                        target.addAll(season.getMatch().values());
                    }
                }
            }
        }
    }

    private void collectGoals(List<Object> target) {
        for (Match match : findAllTyped(ManagedEntity.MATCH, Match.class)) {
            if (match.getGoals() != null) {
                target.addAll(match.getGoals().values());
            }
        }
    }

    private String federationDetails(Football_Federation value) {
        return "🏛️ FEDERACIÓN\n"
                + "ID: " + safe(value.getId(), "Sin ID") + "\n"
                + "Nombre: " + safe(value.getName(), "Sin nombre") + "\n"
                + "Provincias: " + size(value.getProvinces()) + "\n"
                + "Equipos: " + size(value.getTeams()) + "\n"
                + "Ligas: " + size(value.getLeagues());
    }

    private String provinceDetails(Province value) {
        return "🗺️ PROVINCIA\n"
                + "ID: " + value.getId_province() + "\n"
                + "Nombre: " + value.getName() + "\n"
                + "Equipos: " + size(value.getTeams()) + "\n"
                + "Estadios: " + size(value.getStadiums());
    }

    private String stadiumDetails(Stadium value) {
        return "🏟️ ESTADIO\n"
                + "ID: " + value.getId_stadium() + "\n"
                + "Nombre: " + value.getName() + "\n"
                + "Capacidad: " + value.getCapacity() + "\n"
                + "Provincia: " + safe(value.getProvince() == null ? null : value.getProvince().getName(), "Sin provincia") + "\n"
                + "Equipo local: " + teamName(value.getLocal_Team());
    }

    private String leagueDetails(League value) {
        return "🏆 LIGA\n"
                + "ID: " + value.getID_league() + "\n"
                + "Nombre: " + value.getName() + "\n"
                + "Año: " + value.getYear() + "\n"
                + "Equipos: " + size(value.getTeams()) + "\n"
                + "Temporadas: " + size(value.getSeason());
    }

    private String seasonDetails(Season value) {
        League league = findLeagueOfSeason(value);
        return "📅 TEMPORADA\n"
                + "ID: " + value.getId_Season() + "\n"
                + "Liga: " + leagueName(league) + "\n"
                + "Inicio: " + value.getStartDate() + "\n"
                + "Fin: " + value.getEndDate() + "\n"
                + "Partidos: " + size(value.getMatch());
    }

    private String teamDetails(Team value) {
        return "⚽ EQUIPO\n"
                + "ID: " + value.getId_team() + "\n"
                + "Nombre/mascota: " + value.getMascot() + "\n"
                + "Color: " + value.getColor() + "\n"
                + "Provincia: " + safe(value.getProvince() == null ? null : value.getProvince().getName(), "Sin provincia") + "\n"
                + "Jugadores: " + size(value.getPlayers()) + "\n"
                + "Entrenador: " + safe(value.getTrainer() == null ? null : value.getTrainer().getName(), "Sin entrenador");
    }

    private String trainerDetails(Trainer value) {
        value.setLeagues_Won();
        return "🧑‍🏫 ENTRENADOR\n"
                + "ID: " + value.getId_Trainer() + "\n"
                + "Nombre: " + value.getName() + "\n"
                + "Número: " + value.getNumber() + "\n"
                + "Experiencia: " + value.getYearsOfExperience() + " años\n"
                + "Equipo: " + teamName(value.getTeam()) + "\n"
                + "Campeonatos: " + value.getLeagues_Won();
    }

    private String playerDetails(SoccerPlayer value) {
        value.setPoints();
        return "👤 JUGADOR\n"
                + "ID: " + value.getId_player() + "\n"
                + "Nombre: " + value.getName() + "\n"
                + "Equipo: " + teamName(value.getTeam()) + "\n"
                + "Número: " + value.getNumber() + "\n"
                + "Edad: " + value.getAge() + "\n"
                + "Posición: " + value.getPosition() + "\n"
                + "Asistencias: " + value.getAssist() + "\n"
                + "Estadísticas: " + value.getStats() + "\n"
                + "Puntos de rendimiento: " + value.getPoints();
    }

    private String matchDetails(Match value) {
        return "🥅 PARTIDO\n"
                + "ID: " + value.getId_match() + "\n"
                + "Liga: " + leagueName(value.getLeague()) + "\n"
                + "Temporada: " + safe(value.getSeason() == null ? null : value.getSeason().getId_Season(), "Sin temporada") + "\n"
                + "Resultado: " + value.getSummary() + "\n"
                + "Audiencia: " + value.getNumber_of_audience() + "\n"
                + "Goles registrados: " + size(value.getGoals());
    }

    private String goalDetails(Gol value) {
        Match match = findMatchOfGoal(value);
        return "⚽ GOL\n"
                + "ID: " + value.getId_gol() + "\n"
                + "Partido: " + safe(match == null ? null : match.getId_match(), "Sin partido") + "\n"
                + "Equipo del jugador: " + teamName(value.getTeam()) + "\n"
                + "Goleador: " + safe(value.getPlayer() == null ? null : value.getPlayer().getName(), "Desconocido") + "\n"
                + "Asistente: " + safe(value.getAssistPlayer() == null ? null : value.getAssistPlayer().getName(), "Sin asistencia") + "\n"
                + "Tipo: " + goalKindName(value.getKind());
    }

    private SoccerPlayer buildPlayer(Map<String, Object> values, SoccerPlayer fallback) {
        String position = values.containsKey("position")
                ? text(values, "position")
                : fallback == null ? "" : fallback.getPosition();
        SoccerPlayer player = switch (position) {
            case "Delantero" -> new Striker();
            case "Mediocampista" -> new Midfielder();
            case "Defensa" -> new Defense();
            case "Portero" -> new GoalKeeper();
            default -> throw new IllegalArgumentException("Posición de jugador no válida.");
        };
        return player;
    }

    private void configureCommonPlayer(
            SoccerPlayer player,
            Map<String, Object> values,
            Team team,
            String id) {
        player.setId_player(id);
        player.setID_Member(id);
        player.setName(text(values, "name"));
        player.setTeam(team);
        player.setNumber(nonNegativeInteger(values, "number"));
        player.setAge(nonNegativeInteger(values, "age"));
        player.setAssist(nonNegativeInteger(values, "assists"));
    }

    private void configurePositionStats(SoccerPlayer player, Map<String, Object> values) {
        if (player instanceof Striker striker) {
            striker.setShotsOnGoal(nonNegativeInteger(values, "shotsOnGoal"));
        } else if (player instanceof Midfielder midfielder) {
            midfielder.setPassesCompleted(nonNegativeInteger(values, "passesCompleted"));
            midfielder.setInterceptions(nonNegativeInteger(values, "interceptions"));
        } else if (player instanceof Defense defense) {
            defense.setEntries(nonNegativeInteger(values, "entries"));
            defense.setBlocks(nonNegativeInteger(values, "blocks"));
        } else if (player instanceof GoalKeeper goalkeeper) {
            goalkeeper.setSaves(nonNegativeInteger(values, "saves"));
            goalkeeper.setGoalsConceded(nonNegativeInteger(values, "goalsConceded"));
        }
    }

    private void updatePositionStatistic(SoccerPlayer player, String key, Object newValue) {
        int number = asNonNegativeInteger(newValue);
        boolean valid = true;
        if (player instanceof Striker striker && "shotsOnGoal".equals(key)) {
            striker.setShotsOnGoal(number);
        } else if (player instanceof Midfielder midfielder && "passesCompleted".equals(key)) {
            midfielder.setPassesCompleted(number);
        } else if (player instanceof Midfielder midfielder && "interceptions".equals(key)) {
            midfielder.setInterceptions(number);
        } else if (player instanceof Defense defense && "entries".equals(key)) {
            defense.setEntries(number);
        } else if (player instanceof Defense defense && "blocks".equals(key)) {
            defense.setBlocks(number);
        } else if (player instanceof GoalKeeper goalkeeper && "saves".equals(key)) {
            goalkeeper.setSaves(number);
        } else if (player instanceof GoalKeeper goalkeeper && "goalsConceded".equals(key)) {
            goalkeeper.setGoalsConceded(number);
        } else {
            valid = false;
        }
        if (!valid) {
            throw unknownField();
        }
    }

    private SoccerPlayer changePlayerPosition(SoccerPlayer oldPlayer, String position) {
        Map<String, Object> values = new HashMap<>();
        values.put("position", position);
        SoccerPlayer replacement = buildPlayer(values, oldPlayer);
        replacement.setId_player(oldPlayer.getId_player());
        replacement.setID_Member(oldPlayer.getID_Member());
        replacement.setName(oldPlayer.getName());
        replacement.setTeam(oldPlayer.getTeam());
        replacement.setNumber(oldPlayer.getNumber());
        replacement.setAge(oldPlayer.getAge());
        replacement.setAssist(oldPlayer.getAssist());
        replacement.setPoints();
        Team team = oldPlayer.getTeam();
        ensureTeamCollections(team);
        team.getPlayers().put(replacement.getId_player(), replacement);
        for (Gol goal : findAllTyped(ManagedEntity.GOAL, Gol.class)) {
            if (goal.getPlayer() == oldPlayer) {
                goal.setPlayer(replacement);
            }
            if (goal.getAssistPlayer() == oldPlayer) {
                goal.setAssistPlayer(replacement);
            }
        }
        return replacement;
    }

    private void updateTeamId(Team team, String newId) {
        String oldId = team.getId_team();
        remapKey(federation.getTeams(), oldId, newId, team, "equipo");
        for (Province province : federation.getProvinces().values()) {
            if (province.getTeams() != null && province.getTeams().remove(oldId) != null) {
                province.getTeams().put(newId, team);
            }
        }
        for (League league : federation.getLeagues().values()) {
            if (league.getTeams() != null && league.getTeams().remove(oldId) != null) {
                league.getTeams().put(newId, team);
            }
        }
        team.setId_team(newId);
    }

    private void updatePlayerId(SoccerPlayer player, String newId) {
        SoccerPlayer existing = findPlayerById(newId);
        if (existing != null && existing != player) {
            throw new IllegalArgumentException("Ya existe un jugador con ese ID.");
        }
        Team team = player.getTeam();
        ensureTeamCollections(team);
        team.getPlayers().remove(player.getId_player());
        player.setId_player(newId);
        player.setID_Member(newId);
        team.getPlayers().put(newId, player);
    }

    private void moveTeamToProvince(Team team, Province newProvince) {
        Province oldProvince = team.getProvince();
        ensureProvinceCollections(newProvince);
        if (oldProvince != null && oldProvince.getTeams() != null) {
            oldProvince.getTeams().values().removeIf(value -> value == team);
        }
        newProvince.getTeams().put(team.getId_team(), team);
        team.setProvince(newProvince);

        for (Stadium stadium : findAllTyped(ManagedEntity.STADIUM, Stadium.class)) {
            if (stadium.getLocal_Team() == team) {
                Province stadiumOldProvince = stadium.getProvince();
                if (stadiumOldProvince != null && stadiumOldProvince.getStadiums() != null) {
                    stadiumOldProvince.getStadiums().values().removeIf(value -> value == stadium);
                }
                newProvince.getStadiums().put(stadium.getId_stadium(), stadium);
                stadium.setProvince(newProvince);
            }
        }
    }

    private void moveTeamToLeague(Team team, League newLeague) {
        for (Match match : findMatchesByTeam(team)) {
            if (match.getLeague() != newLeague) {
                throw new IllegalStateException(
                        "No se puede cambiar de liga porque el equipo participa en el partido "
                        + match.getId_match() + ". Elimina o modifica primero ese partido.");
            }
        }
        for (League league : federation.getLeagues().values()) {
            if (league.getTeams() != null) {
                league.getTeams().values().removeIf(value -> value == team);
            }
        }
        ensureLeagueCollections(newLeague);
        newLeague.getTeams().put(team.getId_team(), team);
        ensureTeamCollections(team);
        team.getLeagues_participated().put(newLeague.getID_league(), newLeague);
    }

    private void movePlayerToTeam(SoccerPlayer player, Team newTeam) {
        for (Gol goal : findAllTyped(ManagedEntity.GOAL, Gol.class)) {
            if (goal.getPlayer() == player || goal.getAssistPlayer() == player) {
                throw new IllegalStateException(
                        "No se puede cambiar el equipo porque el jugador aparece en el gol "
                        + goal.getId_gol() + ". Modifica o elimina primero ese gol.");
            }
        }
        Team oldTeam = player.getTeam();
        if (oldTeam != null && oldTeam.getPlayers() != null) {
            oldTeam.getPlayers().values().removeIf(value -> value == player);
        }
        ensureTeamCollections(newTeam);
        newTeam.getPlayers().put(player.getId_player(), player);
        player.setTeam(newTeam);
    }

    private void validateMatchRelations(League league, Season season, Stadium stadium, Team visitor) {
        if (findLeagueOfSeason(season) != league) {
            throw new IllegalArgumentException("La temporada seleccionada no pertenece a esa liga.");
        }
        if (stadium.getLocal_Team() == null) {
            throw new IllegalArgumentException("El estadio no tiene un equipo local asignado.");
        }
        if (stadium.getLocal_Team() == visitor) {
            throw new IllegalArgumentException("El equipo visitante debe ser diferente del local.");
        }
        if (!containsTeam(league, stadium.getLocal_Team()) || !containsTeam(league, visitor)) {
            throw new IllegalArgumentException("Ambos equipos deben participar en la liga seleccionada.");
        }
    }

    private void validateGoalRelations(
            Match match,
            Team team,
            SoccerPlayer player,
            SoccerPlayer assist) {
        if (match == null) {
            throw new IllegalArgumentException("El gol debe pertenecer a un partido.");
        }
        if (team != match.getLocalTeam() && team != match.getVisitor_Team()) {
            throw new IllegalArgumentException("El equipo del gol no participa en ese partido.");
        }
        if (player == null || player.getTeam() != team) {
            throw new IllegalArgumentException("El goleador debe pertenecer al equipo seleccionado.");
        }
        if (assist != null && assist.getTeam() != team) {
            throw new IllegalArgumentException("El asistente debe pertenecer al mismo equipo.");
        }
        if (assist == player) {
            throw new IllegalArgumentException("El goleador y el asistente no pueden ser la misma persona.");
        }
    }

    private void validateExistingGoalsForTeams(Match match, Team localTeam, Team visitorTeam) {
        if (match.getGoals() != null) {
            for (Gol goal : match.getGoals().values()) {
                Team goalTeam = goal.getTeam();
                if (goalTeam != localTeam && goalTeam != visitorTeam) {
                    throw new IllegalStateException(
                            "El cambio dejaría inválido el gol " + goal.getId_gol()
                            + ". Modifica o elimina primero ese gol.");
                }
                if (goal.getPlayer() != null && goal.getPlayer().getTeam() != goalTeam) {
                    throw new IllegalStateException(
                            "El goleador de " + goal.getId_gol() + " ya no pertenece al equipo registrado.");
                }
                if (goal.getAssistPlayer() != null && goal.getAssistPlayer().getTeam() != goalTeam) {
                    throw new IllegalStateException(
                            "El asistente de " + goal.getId_gol() + " ya no pertenece al equipo registrado.");
                }
            }
        }
    }

    private void validateSeasonRange(LocalDate start, LocalDate end, Season season) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("La fecha final debe ser posterior a la inicial.");
        }
        for (Match match : safeMatches(season)) {
            if (match.getDate().isBefore(start) || match.getDate().isAfter(end)) {
                throw new IllegalArgumentException(
                        "El nuevo rango dejaría fuera al partido " + match.getId_match() + ".");
            }
        }
    }

    private void validateDateInSeason(LocalDate date, Season season) {
        if (date == null || date.isBefore(season.getStartDate()) || date.isAfter(season.getEndDate())) {
            throw new IllegalArgumentException("La fecha no está dentro del rango de la temporada.");
        }
    }

    private void validateStadiumCapacity(Stadium stadium, int capacity) {
        for (Match match : matchesAtStadium(stadium)) {
            if (match.getNumber_of_audience() > capacity) {
                throw new IllegalArgumentException(
                        "La capacidad sería menor que la audiencia del partido " + match.getId_match() + ".");
            }
        }
    }

    private void ensureTeamIsNotVisitorInStadiumMatches(Stadium stadium, Team localTeam) {
        for (Match match : matchesAtStadium(stadium)) {
            if (match.getVisitor_Team() == localTeam) {
                throw new IllegalArgumentException(
                        "Ese equipo aparece como visitante en el partido " + match.getId_match() + ".");
            }
        }
    }

    private void ensureTeamBelongsToStadiumMatchLeagues(Stadium stadium, Team localTeam) {
        for (Match match : matchesAtStadium(stadium)) {
            if (!containsTeam(match.getLeague(), localTeam)) {
                throw new IllegalArgumentException(
                        "El equipo local no participa en la liga del partido " + match.getId_match() + ".");
            }
        }
    }

    private void refreshMatchAndSeason(Match match) {
        if (match != null) {
            match.calculateResult();
            rebuildSeason(match.getSeason());
        }
    }

    private void rebuildSeason(Season season) {
        if (season != null) {
            ensureSeasonMatches(season);
            season.rebuildStandings();
        }
    }

    private League findLeagueOfSeason(Season season) {
        League result = null;
        for (League league : federation.getLeagues().values()) {
            if (league != null && league.getSeason() != null && league.getSeason().containsValue(season)) {
                result = league;
            }
        }
        return result;
    }

    private Match findMatchOfGoal(Gol goal) {
        Match result = null;
        for (Match match : findAllTyped(ManagedEntity.MATCH, Match.class)) {
            if (match.getGoals() != null && match.getGoals().containsValue(goal)) {
                result = match;
            }
        }
        return result;
    }

    private Season findSeasonById(String id) {
        Season result = null;
        for (Season season : findAllTyped(ManagedEntity.SEASON, Season.class)) {
            if (id.equalsIgnoreCase(season.getId_Season())) {
                result = season;
            }
        }
        return result;
    }

    private Stadium findStadiumById(String id) {
        Stadium result = null;
        for (Stadium stadium : findAllTyped(ManagedEntity.STADIUM, Stadium.class)) {
            if (id.equalsIgnoreCase(stadium.getId_stadium())) {
                result = stadium;
            }
        }
        return result;
    }

    private Trainer findTrainerById(String id) {
        Trainer result = null;
        for (Trainer trainer : findAllTyped(ManagedEntity.TRAINER, Trainer.class)) {
            if (id.equalsIgnoreCase(trainer.getId_Trainer())) {
                result = trainer;
            }
        }
        return result;
    }

    private SoccerPlayer findPlayerById(String id) {
        SoccerPlayer result = null;
        for (SoccerPlayer player : findAllTyped(ManagedEntity.PLAYER, SoccerPlayer.class)) {
            if (id.equalsIgnoreCase(player.getId_player())) {
                result = player;
            }
        }
        return result;
    }

    private Match findMatchById(String id) {
        Match result = null;
        for (Match match : findAllTyped(ManagedEntity.MATCH, Match.class)) {
            if (id.equalsIgnoreCase(match.getId_match())) {
                result = match;
            }
        }
        return result;
    }

    private Gol findGoalById(String id) {
        Gol result = null;
        for (Gol goal : findAllTyped(ManagedEntity.GOAL, Gol.class)) {
            if (id.equalsIgnoreCase(goal.getId_gol())) {
                result = goal;
            }
        }
        return result;
    }

    private List<Match> matchesAtStadium(Stadium stadium) {
        List<Match> matches = new ArrayList<>();
        for (Match match : findAllTyped(ManagedEntity.MATCH, Match.class)) {
            if (match.getStadium() == stadium) {
                matches.add(match);
            }
        }
        return matches;
    }

    private List<Match> findMatchesByTeam(Team team) {
        List<Match> matches = new ArrayList<>();
        for (Match match : findAllTyped(ManagedEntity.MATCH, Match.class)) {
            if (match.getLocalTeam() == team || match.getVisitor_Team() == team) {
                matches.add(match);
            }
        }
        return matches;
    }

    private List<Match> safeMatches(Season season) {
        List<Match> matches = new ArrayList<>();
        if (season != null && season.getMatch() != null) {
            matches.addAll(season.getMatch().values());
        }
        return matches;
    }

    private <T> List<T> findAllTyped(ManagedEntity entity, Class<T> type) {
        List<T> values = new ArrayList<>();
        for (Object value : findAll(entity)) {
            if (type.isInstance(value)) {
                values.add(type.cast(value));
            }
        }
        return values;
    }

    private void ensureProvinceCollections(Province province) {
        if (province != null && province.getStadiums() == null) {
            province.setStadiums(new HashMap<>());
        }
        if (province != null && province.getTeams() == null) {
            province.setTeams(new HashMap<>());
        }
    }

    private void ensureLeagueCollections(League league) {
        if (league != null && league.getTeams() == null) {
            league.setTeams(new HashMap<>());
        }
        if (league != null && league.getSeason() == null) {
            league.setSeason(new HashMap<>());
        }
    }

    private void ensureTeamCollections(Team team) {
        if (team != null && team.getPlayers() == null) {
            team.setPlayers(new HashMap<>());
        }
        if (team != null && team.getLeagues_participated() == null) {
            team.setLeagues_participated(new HashMap<>());
        }
        if (team != null && team.getLeagues_won() == null) {
            team.setLeagues_won(new HashMap<>());
        }
    }

    private void ensureSeasonMatches(Season season) {
        if (season != null && season.getMatch() == null) {
            season.setMatch(new HashMap<>());
        }
    }

    private void ensureMatchGoals(Match match) {
        if (match != null && match.getGoals() == null) {
            match.setGoals(new HashMap<>());
        }
    }

    private boolean containsTeam(League league, Team team) {
        return league != null && league.getTeams() != null && league.getTeams().containsValue(team);
    }

    private Kind_of_Goal parseGoalKind(String value) {
        Kind_of_Goal result = switch (value) {
            case "Gol" -> Kind_of_Goal.Goal;
            case "Penal" -> Kind_of_Goal.Penalty;
            case "Autogol" -> Kind_of_Goal.Own_Goal;
            default -> throw new IllegalArgumentException("Tipo de gol no válido.");
        };
        return result;
    }

    private String goalKindName(Kind_of_Goal kind) {
        String result = "Gol";
        if (kind == Kind_of_Goal.Penalty) {
            result = "Penal";
        } else if (kind == Kind_of_Goal.Own_Goal) {
            result = "Autogol";
        }
        return result;
    }

    private String text(Map<String, Object> values, String key) {
        Object value = values.get(key);
        String result = value == null ? "" : value.toString().trim();
        if (result.isBlank()) {
            throw new IllegalArgumentException("El campo " + key + " no puede estar vacío.");
        }
        return result;
    }

    private int nonNegativeInteger(Map<String, Object> values, String key) {
        Object value = values.get(key);
        if (!(value instanceof Integer number) || number < 0) {
            throw new IllegalArgumentException("El campo " + key + " debe ser un entero no negativo.");
        }
        return (Integer) value;
    }

    private int asNonNegativeInteger(Object value) {
        if (!(value instanceof Integer number) || number < 0) {
            throw new IllegalArgumentException("El valor debe ser un entero no negativo.");
        }
        return (Integer) value;
    }

    private String asText(Object value) {
        String result = value == null ? "" : value.toString().trim();
        if (result.isBlank()) {
            throw new IllegalArgumentException("El texto no puede estar vacío.");
        }
        return result;
    }

    private <T> T required(Map<String, Object> values, String key, Class<T> type) {
        T value = valueAs(values.get(key), type);
        if (value == null) {
            throw new IllegalArgumentException("Falta seleccionar el campo " + key + ".");
        }
        return value;
    }

    private <T> T cast(Object value, Class<T> type) {
        if (!type.isInstance(value)) {
            throw new IllegalArgumentException("El valor seleccionado no es válido.");
        }
        return type.cast(value);
    }

    private <T> T valueAs(Object value, Class<T> type) {
        T result = null;
        if (type.isInstance(value)) {
            result = type.cast(value);
        }
        return result;
    }

    private <T> void ensureUnique(Map<String, T> map, String id, String entityName) {
        if (map.containsKey(id)) {
            throw new IllegalArgumentException("Ya existe una " + entityName + " con ese ID.");
        }
    }

    private <T> void ensureUniqueExcept(Map<String, T> map, String id, T current, String entityName) {
        T existing = map.get(id);
        if (existing != null && existing != current) {
            throw new IllegalArgumentException("Ya existe un " + entityName + " con ese ID.");
        }
    }

    private <T> void remapKey(
            Map<String, T> map,
            String oldId,
            String newId,
            T value,
            String entityName) {
        ensureUniqueExcept(map, newId, value, entityName);
        map.remove(oldId);
        map.put(newId, value);
    }

    private IllegalArgumentException unknownField() {
        return new IllegalArgumentException("El campo seleccionado no puede modificarse.");
    }

    private String safe(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private String teamName(Team team) {
        return team == null ? "Sin equipo" : safe(team.getMascot(), "Equipo sin nombre");
    }

    private String leagueName(League league) {
        return league == null ? "Sin liga" : safe(league.getName(), "Liga sin nombre");
    }

    private int size(Map<?, ?> map) {
        return map == null ? 0 : map.size();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private <T> List<T> safeValues(Map<String, T> map) {
        return map == null ? List.of() : new ArrayList<>(map.values());
    }
}
