package project.bd.bot;

/** Datos compactos enviados por los botones inline. */
public final class Callbacks {

    private Callbacks() {
    }

    public static final String MAIN_REPORTS = "MAIN:REPORTS";
    public static final String MAIN_MANAGEMENT = "MAIN:DATA";

    public static final String SHOW_POSITION_TABLE = "REPORT:POSITION";
    public static final String SHOW_MATCHES_BY_TEAM = "REPORT:TEAMS";
    public static final String SHOW_MATCHES_BY_DATE = "REPORT:DATE";
    public static final String SHOW_BEST_TRAINERS = "REPORT:TRAINERS";
    public static final String SHOW_STADIUMS_AUDIENCE = "REPORT:STADIUMS";
    public static final String SHOW_TEAM_STATUS = "REPORT:TEAM_STATUS";
    public static final String SHOW_DREAM_TEAM = "REPORT:DREAM_TEAM";

    public static final String SELECT_LEAGUE_PREFIX = "LEAGUE:";
    public static final String SELECT_SEASON_PREFIX = "SEASON:";
    public static final String SELECT_TEAM_1_PREFIX = "TEAM1:";
    public static final String SELECT_TEAM_2_PREFIX = "TEAM2:";
    public static final String SELECT_STATUS_TEAM_PREFIX = "STATUS_TEAM:";
    public static final String SELECT_STADIUM_PREFIX = "STADIUM:";

    public static final String MANAGED_ENTITY_PREFIX = "ENTITY:";
    public static final String CRUD_ACTION_PREFIX = "CRUD:";
    public static final String RECORD_PREFIX = "REC:";
    public static final String FIELD_PREFIX = "FIELD:";
    public static final String RELATION_PREFIX = "REL:";
    public static final String OPTION_PREFIX = "OPT:";
    public static final String PAGE_PREFIX = "PAGE:";

    public static final String ALL_STADIUMS = "STADIUM:ALL";
    public static final String OPTIONAL_NONE = "VALUE:NONE";
    public static final String CONFIRM_DELETE = "DELETE:YES";
    public static final String CANCEL_DELETE = "DELETE:NO";

    public static final String BACK_MAIN = "BACK:MAIN";
    public static final String BACK_LEAGUES = "BACK:LEAGUES";
    public static final String BACK_SEASONS = "BACK:SEASONS";
    public static final String BACK_REPORTS = "BACK:REPORTS";
    public static final String BACK_MANAGEMENT = "BACK:MANAGEMENT";
    public static final String BACK_ENTITY_ACTIONS = "BACK:ENTITY_ACTIONS";
    public static final String CANCEL_FORM = "FORM:CANCEL";
}
